package com.ehs.fitness.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.fitness.core.network.userMessage
import com.ehs.fitness.data.repository.AuthRepository
import com.ehs.fitness.data.repository.StravaRepository
import com.ehs.fitness.domain.strava.StravaFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val pending: Boolean = false,
    val error: String? = null,
    val saved: Boolean = false,
)

data class GoogleUiState(
    val linking: Boolean = false,
    val unlinking: Boolean = false,
    val error: String? = null,
    val feedback: String? = null,
) {
    val busy: Boolean get() = linking || unlinking
}

data class StravaUiState(
    val loading: Boolean = true,
    val statusAvailable: Boolean = false,
    val configured: Boolean = false,
    val connected: Boolean = false,
    val athleteLabel: String = "",
    val connectedAt: String? = null,
    val lastSyncedAt: String? = null,
    val connecting: Boolean = false,
    val syncing: Boolean = false,
    val disconnecting: Boolean = false,
    val error: String? = null,
    val feedback: String? = null,
    val authorizeUrl: String? = null,
) {
    val busy: Boolean get() = connecting || syncing || disconnecting
}

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val stravaRepository: StravaRepository,
) : ViewModel() {
    val session = authRepository.session

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _google = MutableStateFlow(GoogleUiState())
    val google: StateFlow<GoogleUiState> = _google.asStateFlow()

    private val _strava = MutableStateFlow(StravaUiState())
    val strava: StateFlow<StravaUiState> = _strava.asStateFlow()

    private var stravaJob: Job? = null
    private var stravaLoaded = false
    private var lastConnected: Boolean? = null

    fun updateName(name: String) {
        if (name.isBlank()) {
            _state.update { it.copy(error = "Informe seu nome.", saved = false) }
            return
        }
        if (_state.value.pending) return
        viewModelScope.launch {
            _state.update { it.copy(pending = true, error = null, saved = false) }
            try {
                authRepository.updateName(name)
                _state.update { it.copy(saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.userMessage("Não foi possível salvar seu nome.")) }
            } finally {
                _state.update { it.copy(pending = false) }
            }
        }
    }

    fun clearFeedback() {
        _state.update { it.copy(error = null, saved = false) }
    }

    fun linkGoogle(idToken: String) {
        if (idToken.isBlank() || _google.value.busy) return
        _google.update { it.copy(linking = true, error = null, feedback = null) }
        viewModelScope.launch {
            try {
                val message = authRepository.linkGoogle(idToken)
                _google.update { it.copy(linking = false, feedback = message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _google.update {
                    it.copy(
                        linking = false,
                        error = e.userMessage("Não foi possível vincular sua conta Google."),
                    )
                }
            }
        }
    }

    fun unlinkGoogle() {
        if (_google.value.busy) return
        _google.update { it.copy(unlinking = true, error = null, feedback = null) }
        viewModelScope.launch {
            try {
                val message = authRepository.unlinkGoogle()
                _google.update { it.copy(unlinking = false, feedback = message) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _google.update {
                    it.copy(
                        unlinking = false,
                        error = e.userMessage("Não foi possível desvincular sua conta Google."),
                    )
                }
            }
        }
    }

    fun reportGoogleLinkFailure() {
        _google.update {
            it.copy(
                error = "Não foi possível conectar com o Google. Tente novamente.",
                feedback = null,
            )
        }
    }

    /** Recarrega o status do Strava; chamado ao entrar e ao voltar do navegador. */
    fun refreshStrava() {
        if (stravaJob?.isActive == true) return
        stravaJob = viewModelScope.launch {
            if (!stravaLoaded) _strava.update { it.copy(loading = true) }
            try {
                val status = stravaRepository.status()
                val wasConnected = lastConnected
                lastConnected = status.connected
                stravaLoaded = true
                _strava.update {
                    it.copy(
                        loading = false,
                        statusAvailable = true,
                        configured = status.configured,
                        connected = status.connected,
                        athleteLabel = StravaFormat.athleteLabel(status),
                        connectedAt = status.connectedAt,
                        lastSyncedAt = status.lastSyncedAt,
                        error = null,
                        feedback = if (wasConnected == false && status.connected) {
                            "Conta do Strava conectada. Toque em Sincronizar para importar suas atividades."
                        } else {
                            it.feedback
                        },
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stravaLoaded = true
                _strava.update {
                    it.copy(
                        loading = false,
                        error = e.userMessage("Não foi possível carregar o status do Strava."),
                    )
                }
            }
        }
    }

    fun connectStrava() {
        if (_strava.value.busy) return
        _strava.update { it.copy(connecting = true, error = null, feedback = null) }
        viewModelScope.launch {
            try {
                val connect = stravaRepository.connect()
                _strava.update { it.copy(connecting = false, authorizeUrl = connect.authorizeUrl) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _strava.update {
                    it.copy(
                        connecting = false,
                        error = e.userMessage("Não foi possível iniciar a conexão com o Strava."),
                    )
                }
            }
        }
    }

    fun onAuthorizeUrlOpened() {
        _strava.update { it.copy(authorizeUrl = null) }
    }

    fun syncStrava() {
        if (_strava.value.busy) return
        _strava.update { it.copy(syncing = true, error = null, feedback = null) }
        viewModelScope.launch {
            try {
                val result = stravaRepository.sync()
                _strava.update {
                    it.copy(syncing = false, feedback = StravaFormat.syncSummary(result))
                }
                refreshStrava()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _strava.update {
                    it.copy(
                        syncing = false,
                        error = e.userMessage("Não foi possível sincronizar com o Strava."),
                    )
                }
            }
        }
    }

    fun disconnectStrava() {
        if (_strava.value.busy) return
        _strava.update { it.copy(disconnecting = true, error = null, feedback = null) }
        viewModelScope.launch {
            try {
                stravaRepository.disconnect()
                lastConnected = false
                _strava.update {
                    it.copy(
                        disconnecting = false,
                        connected = false,
                        athleteLabel = "",
                        connectedAt = null,
                        lastSyncedAt = null,
                        feedback = "Strava desconectado. O cardio manual foi preservado.",
                    )
                }
                refreshStrava()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _strava.update {
                    it.copy(
                        disconnecting = false,
                        error = e.userMessage("Não foi possível desconectar o Strava."),
                    )
                }
            }
        }
    }
}
