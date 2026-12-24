package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.ApiException
import com.ehs.fitness.core.network.EmailConfirmationRequiredException
import com.ehs.fitness.core.network.Envelope
import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.core.session.AuthSession
import com.ehs.fitness.core.session.AuthUser
import com.ehs.fitness.core.session.SessionManager
import com.ehs.fitness.data.remote.AuthApi
import com.ehs.fitness.data.remote.GoogleLinkRequest
import com.ehs.fitness.data.remote.LoginDto
import com.ehs.fitness.data.remote.LoginRequest
import com.ehs.fitness.data.remote.RegisterRequest
import com.ehs.fitness.data.remote.UpdateUserRequest
import com.ehs.fitness.domain.auth.Cpf
import com.ehs.fitness.domain.auth.GoogleIdToken
import kotlinx.coroutines.CancellationException

private const val APP_SCOPE = "FITNESS"

class AuthRepository(
    private val api: AuthApi,
    private val sessionManager: SessionManager,
) {
    val session = sessionManager.session

    suspend fun login(email: String, password: String): AuthSession =
        sessionFrom(
            api.login(LoginRequest(email = email.trim(), password = password, app = APP_SCOPE)),
        )

    /** Mesmo endpoint; só entra em conta existente com Google vinculado (não cria conta). */
    suspend fun loginWithGoogle(idToken: String): AuthSession =
        sessionFrom(api.login(LoginRequest(tokenGmail = idToken, app = APP_SCOPE)))

    /** O cadastro responde 202: a conta só entra depois da confirmação por e-mail. */
    suspend fun register(
        email: String,
        username: String,
        password: String,
        cpf: String,
        role: String,
        googleToken: String? = null,
    ) {
        // O cadastro responde 202 sem `data`: o envelope só confirma o aceite.
        api.register(
            RegisterRequest(
                email = email.trim(),
                username = username.trim(),
                password = password,
                cpf = Cpf.digits(cpf),
                role = role,
                tokenGmail = googleToken?.takeIf { it.isNotBlank() },
            ),
        )
    }

    /** Vincula o Google à conta autenticada e atualiza a sessão com os dados de `/auth/me`. */
    suspend fun linkGoogle(idToken: String): String {
        val response = api.linkGoogle(GoogleLinkRequest(tokenGmail = idToken))
        sessionManager.session.value?.let { current ->
            val email = GoogleIdToken.email(idToken).takeIf { it.isNotBlank() }
            sessionManager.updateUser(
                current.user.copy(
                    googleLinked = true,
                    googleEmail = email ?: current.user.googleEmail,
                ),
            )
        }
        refreshSessionSafely()
        return response.message?.takeIf { it.isNotBlank() } ?: "Conta Google vinculada com sucesso"
    }

    /** Desvincula o Google e atualiza a sessão com os dados de `/auth/me`. */
    suspend fun unlinkGoogle(): String {
        val response = api.unlinkGoogle()
        sessionManager.session.value?.let { current ->
            sessionManager.updateUser(current.user.copy(googleLinked = false, googleEmail = null))
        }
        refreshSessionSafely()
        return response.message?.takeIf { it.isNotBlank() } ?: "Conta Google desvinculada com sucesso"
    }

    /**
     * Revalida a sessão salva ao abrir o app. `/users/auth/me` devolve um token renovado
     * (expiração deslizante); o id só é sobrescrito quando vier preenchido.
     */
    suspend fun initAuth() {
        val stored = sessionManager.session.value ?: return
        try {
            val fresh = api.me().unwrap()
            sessionManager.save(
                AuthSession(
                    token = fresh.token?.takeIf { it.isNotBlank() } ?: stored.token,
                    user = toUser(fresh).copy(
                        id = fresh.id.ifBlank { stored.user.id },
                        name = fresh.username.ifBlank { stored.user.name },
                    ),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Sessão inválida/expirada: o interceptor já pode ter limpado; garante o gate.
            sessionManager.expire()
        }
    }

    suspend fun updateName(name: String): AuthUser? {
        val current = sessionManager.session.value ?: return null
        val trimmed = name.trim()
        if (trimmed.isBlank()) throw ApiException("Informe seu nome.")
        api.updateUser(current.user.id, UpdateUserRequest(trimmed)).unwrap()
        val updated = current.user.copy(name = trimmed)
        sessionManager.updateUser(updated)
        return updated
    }

    fun logout() = sessionManager.expire()

    private suspend fun refreshSessionSafely() {
        try {
            refreshSession()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // O estado já foi atualizado com a resposta do vínculo; `/auth/me` será revalidado depois.
        }
    }

    private suspend fun refreshSession() {
        val stored = sessionManager.session.value ?: return
        val fresh = api.me().unwrap()
        sessionManager.save(
            AuthSession(
                token = fresh.token?.takeIf { it.isNotBlank() } ?: stored.token,
                user = toUser(fresh).copy(
                    id = fresh.id.ifBlank { stored.user.id },
                    name = fresh.username.ifBlank { stored.user.name },
                ),
            ),
        )
    }

    private fun sessionFrom(envelope: Envelope<LoginDto>): AuthSession {
        val dto = envelope.data
            ?: throw EmailConfirmationRequiredException(
                envelope.message ?: "Enviamos as instruções de acesso para o seu e-mail.",
            )
        return saveSession(dto)
    }

    private fun saveSession(dto: LoginDto): AuthSession {
        val token = dto.token ?: throw ApiException("Login sem token")
        val session = AuthSession(token = token, user = toUser(dto))
        sessionManager.save(session)
        return session
    }

    private fun toUser(dto: LoginDto): AuthUser = AuthUser(
        id = dto.id,
        name = dto.username,
        email = dto.email,
        roles = dto.roles,
        cpf = dto.cpf.orEmpty(),
        googleLinked = dto.googleLinked,
        googleEmail = dto.googleEmail?.takeIf { it.isNotBlank() },
    )
}
