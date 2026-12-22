export type StravaStatus = {
  configured: boolean
  connected: boolean
  athleteId?: number | null
  athleteName?: string | null
  scope?: string | null
  connectedAt?: string | null
  lastSyncedAt?: string | null
}

export type StravaConnect = {
  authorizeUrl: string
  expiresAt?: string | null
}

export type StravaSyncResult = {
  imported: number
  updated: number
  totalSynced: number
  datesAffected: string[]
  totalStravaCardio: number
}

export type StravaDisconnectResult = {
  disconnected: boolean
}

export type StravaReturnOutcome = 'connected' | 'error'
