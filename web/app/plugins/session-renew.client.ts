import { readSessionToken, readSessionUser, saveSession, sessionUserFromAuth } from '~/composables/useSession'
import type { AuthPayload } from '~/composables/useSession'

/**
 * Renova o token ao abrir o site (expiração deslizante) e atualiza os dados da
 * conta (CPF e vínculo Google). Falha de rede ou 401 não fazem nada aqui: a
 * próxima chamada da API trata a sessão.
 */
export default defineNuxtPlugin(() => {
  const token = readSessionToken()
  if (!token) return

  void (async () => {
    try {
      const response = await $fetch<{ data?: AuthPayload }>('/api/users/auth/me', {
        headers: { Authorization: `Bearer ${token}` }
      })
      const fresh = response.data?.token
      if (!fresh) return
      const keepConnected = sessionStorage.getItem('session_only') !== 'true'
      saveSession(fresh, sessionUserFromAuth(response.data, readSessionUser()), keepConnected)
    } catch {
      /* mantém a sessão salva até a API responder 401 */
    }
  })()
})
