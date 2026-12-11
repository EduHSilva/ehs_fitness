import type { ApiRequest, ApiResponse } from '~/types/api'
import type { Plan, PlanPayload } from './types'

function studentQuery(studentId?: string) {
  return studentId ? `?student_id=${encodeURIComponent(studentId)}` : ''
}

export function fetchPlans(request: ApiRequest, studentId?: string) {
  return request<ApiResponse<Plan[]>>(`/fitness/plans${studentQuery(studentId)}`)
}

export function fetchPlan(request: ApiRequest, id: number, studentId?: string) {
  return request<ApiResponse<Plan>>(`/fitness/plans/${encodeURIComponent(id)}${studentQuery(studentId)}`)
}

export function createPlan(request: ApiRequest, payload: PlanPayload, studentId?: string) {
  return request<ApiResponse<Plan>>(`/fitness/plans${studentQuery(studentId)}`, {
    method: 'POST',
    body: payload
  })
}

export function updatePlan(request: ApiRequest, id: number, payload: PlanPayload, studentId?: string) {
  return request<ApiResponse<Plan>>(`/fitness/plans/${encodeURIComponent(id)}${studentQuery(studentId)}`, {
    method: 'PUT',
    body: payload
  })
}

export function deletePlan(request: ApiRequest, id: number, studentId?: string) {
  return request<ApiResponse<Plan>>(`/fitness/plans/${encodeURIComponent(id)}${studentQuery(studentId)}`, {
    method: 'DELETE'
  })
}

export function activatePlan(request: ApiRequest, id: number, studentId?: string) {
  return request<ApiResponse<Plan>>(`/fitness/plans/${encodeURIComponent(id)}/activate${studentQuery(studentId)}`, {
    method: 'POST'
  })
}
