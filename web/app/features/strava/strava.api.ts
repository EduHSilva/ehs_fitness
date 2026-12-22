import type { ApiRequest, ApiResponse } from '~/types/api'
import type { StravaConnect, StravaDisconnectResult, StravaStatus, StravaSyncResult } from './types'

export function fetchStravaStatus(request: ApiRequest) {
  return request<ApiResponse<StravaStatus>>('/fitness/strava/status')
}

export function connectStrava(request: ApiRequest) {
  return request<ApiResponse<StravaConnect>>('/fitness/strava/connect', { method: 'POST' })
}

export function syncStrava(request: ApiRequest) {
  return request<ApiResponse<StravaSyncResult>>('/fitness/strava/sync', { method: 'POST' })
}

export function disconnectStrava(request: ApiRequest) {
  return request<ApiResponse<StravaDisconnectResult>>('/fitness/strava/disconnect', { method: 'DELETE' })
}
