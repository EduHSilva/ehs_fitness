import { errorMessage } from '~/types/api'
import { connectStrava, disconnectStrava, fetchStravaStatus, syncStrava } from './strava.api'
import { formatStravaDateTime, formatStravaSync, stravaAthleteLabel } from './strava'
import type { StravaStatus } from './types'

function toOutcome(value: unknown) {
  if (Array.isArray(value)) return toOutcome(value[0])
  return value === 'connected' || value === 'error' ? value : undefined
}

export function useStrava() {
  const { request } = useFitnessApi()
  const status = ref<StravaStatus | null>(null)
  const loading = ref(true)
  const connecting = ref(false)
  const syncing = ref(false)
  const disconnecting = ref(false)
  const error = ref('')
  const feedback = ref('')
  const pendingDisconnect = ref(false)

  const configured = computed(() => status.value?.configured === true)
  const connected = computed(() => status.value?.connected === true)
  const athleteName = computed(() => stravaAthleteLabel(status.value))
  const connectedAtLabel = computed(() => formatStravaDateTime(status.value?.connectedAt))
  const lastSyncedLabel = computed(() => formatStravaDateTime(status.value?.lastSyncedAt))
  const busy = computed(() => connecting.value || syncing.value || disconnecting.value)

  async function load() {
    loading.value = true
    error.value = ''
    try {
      const current = (await fetchStravaStatus(request)).data
      status.value = current ?? null
    } catch (cause) {
      status.value = null
      error.value = errorMessage(cause, 'Não foi possível carregar o status do Strava.')
    } finally {
      loading.value = false
    }
  }

  async function refreshStatus() {
    try {
      const current = (await fetchStravaStatus(request)).data
      if (current) status.value = current
    } catch {
      // Mantém o último status conhecido; a ação principal já foi concluída.
    }
  }

  async function handleReturn(outcome: unknown) {
    await load()
    const resolved = toOutcome(outcome)
    if (resolved === 'connected') {
      feedback.value = 'Strava conectado com sucesso.'
    } else if (resolved === 'error') {
      error.value = 'Não foi possível conectar com o Strava. Tente novamente.'
    }
  }

  async function connect() {
    if (busy.value) return
    connecting.value = true
    error.value = ''
    feedback.value = ''
    try {
      const payload = (await connectStrava(request)).data
      if (!payload?.authorizeUrl) throw new Error('URL de autorização do Strava não retornada pela API.')
      window.location.assign(payload.authorizeUrl)
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível iniciar a conexão com o Strava.')
    } finally {
      connecting.value = false
    }
  }

  async function sync() {
    if (busy.value) return
    syncing.value = true
    error.value = ''
    feedback.value = ''
    try {
      const result = (await syncStrava(request)).data
      if (!result) throw new Error('Resposta de sincronização inválida.')
      feedback.value = formatStravaSync(result)
      await refreshStatus()
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível sincronizar com o Strava.')
    } finally {
      syncing.value = false
    }
  }

  function requestDisconnect() {
    if (busy.value) return
    pendingDisconnect.value = true
  }

  function cancelDisconnect() {
    if (disconnecting.value) return
    pendingDisconnect.value = false
  }

  async function confirmDisconnect() {
    if (busy.value) return
    disconnecting.value = true
    error.value = ''
    feedback.value = ''
    try {
      const result = (await disconnectStrava(request)).data
      if (!result?.disconnected) throw new Error('A API não confirmou a desconexão do Strava.')
      pendingDisconnect.value = false
      feedback.value = 'Strava desconectado. O cardio manual foi preservado.'
      await refreshStatus()
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível desconectar o Strava.')
    } finally {
      disconnecting.value = false
    }
  }

  return {
    status,
    loading,
    connecting,
    syncing,
    disconnecting,
    error,
    feedback,
    pendingDisconnect,
    configured,
    connected,
    athleteName,
    connectedAtLabel,
    lastSyncedLabel,
    busy,
    load,
    handleReturn,
    connect,
    sync,
    requestDisconnect,
    cancelDisconnect,
    confirmDisconnect
  }
}
