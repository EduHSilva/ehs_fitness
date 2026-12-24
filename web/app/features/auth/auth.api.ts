import type { ApiRequest, ApiResponse } from '~/types/api'

export type AccountRole = 'HEALTH_USER' | 'HEALTH_PERSONAL' | 'HEALTH_NUTRITIONIST'
export type RegisterInput = {
  username: string
  email: string
  password: string
  cpf: string
  role: AccountRole
  tokenGmail?: string
}

export type AuthResponse = {
  id?: string
  username?: string
  email?: string
  token?: string
  roles?: string[]
  apps?: string[]
  cpf?: string | null
  googleLinked?: boolean
  googleEmail?: string | null
}

export function registerAccount(input: RegisterInput) {
  return $fetch<ApiResponse<unknown>>('/api/users/auth/register', {
    method: 'POST',
    body: input
  })
}

export function fetchAuthMe(request: ApiRequest) {
  return request<ApiResponse<AuthResponse>>('/users/auth/me')
}

export function linkGoogleAccount(request: ApiRequest, tokenGmail: string) {
  return request<ApiResponse<void>>('/users/auth/google/link', {
    method: 'POST',
    body: { tokenGmail }
  })
}

export function unlinkGoogleAccount(request: ApiRequest) {
  return request<ApiResponse<void>>('/users/auth/google/unlink', {
    method: 'DELETE'
  })
}
