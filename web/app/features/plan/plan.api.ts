import type { ApiRequest } from '~/types/api'
import type {
  BillingCycle,
  CheckoutSession,
  PortalSession,
  SubscriptionMe,
  SubscriptionPlan
} from './types'

/** Catálogo do Payments responde JSON direto (sem envelope `{message,data}`). */
export function fetchPlans(request: ApiRequest) {
  return request<SubscriptionPlan[]>('/payments/plans')
}

export function fetchSubscriptionMe(request: ApiRequest) {
  return request<SubscriptionMe>('/payments/subscriptions/me')
}

export function createCheckoutSession(request: ApiRequest, input: { planCode: string, cycle: BillingCycle }) {
  return request<CheckoutSession>('/payments/subscriptions/checkout', {
    method: 'POST',
    body: { planCode: input.planCode, cycle: input.cycle }
  })
}

export function createPortalSession(request: ApiRequest) {
  return request<PortalSession>('/payments/subscriptions/portal', { method: 'POST' })
}
