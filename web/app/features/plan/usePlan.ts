import { errorMessage } from '~/types/api'
import { createCheckoutSession, createPortalSession, fetchPlans, fetchSubscriptionMe } from './plan.api'
import { friendlyPaymentError, isFitnessPaid, isFitnessAdmin } from './plan'
import type { BillingCycle, CheckoutSession, PortalSession, SubscriptionMe, SubscriptionPlan } from './types'

export function usePlan() {
  const { request } = useFitnessApi()
  const { user } = useSession()
  const userKey = computed(() => user.value?.id || 'anonymous')
  const me = useState<SubscriptionMe | null>(`plan-me:${userKey.value}`, () => null)
  const plans = useState<SubscriptionPlan[]>('plan-plans', () => [])
  const loaded = useState<boolean>(`plan-loaded:${userKey.value}`, () => false)
  const plansLoaded = useState<boolean>('plan-plans-loaded', () => false)
  const loading = useState<boolean>('plan-loading', () => false)
  const plansLoading = useState<boolean>('plan-plans-loading', () => false)
  const loadError = useState<string>('plan-load-error', () => '')
  const plansError = useState<string>('plan-plans-error', () => '')
  const checkoutBusy = useState<boolean>('plan-checkout-busy', () => false)
  const portalBusy = useState<boolean>('plan-portal-busy', () => false)

  const isAdmin = computed(() => user.value?.roles?.includes('ADMIN') === true || isFitnessAdmin(me.value))
  const isPaid = computed(() => isFitnessPaid(me.value))
  const subscription = computed(() => me.value?.subscription ?? null)
  const hasSubscription = computed(() => Boolean(subscription.value))

  async function load(force = false) {
    if (loading.value) return
    if (loaded.value && !force) return
    loading.value = true
    loadError.value = ''
    try {
      me.value = await fetchSubscriptionMe(request)
      loaded.value = true
    } catch (cause) {
      loadError.value = errorMessage(cause, 'Não foi possível carregar o status da assinatura.')
    } finally {
      loading.value = false
    }
  }

  async function loadPlans(force = false) {
    if (plansLoading.value) return
    if (plansLoaded.value && !force) return
    plansLoading.value = true
    plansError.value = ''
    try {
      const response = await fetchPlans(request)
      plans.value = Array.isArray(response) ? response : []
      plansLoaded.value = true
    } catch (cause) {
      plansError.value = errorMessage(cause, 'Não foi possível carregar os planos disponíveis.')
    } finally {
      plansLoading.value = false
    }
  }

  async function checkout(input: { planCode: string, cycle: BillingCycle }): Promise<CheckoutSession> {
    checkoutBusy.value = true
    try {
      const session = await createCheckoutSession(request, input)
      if (!session?.url) throw new Error('Não foi possível iniciar o checkout.')
      if (import.meta.client) window.location.assign(session.url)
      return session
    } catch (cause) {
      throw new Error(friendlyPaymentError(cause, 'Não foi possível iniciar o checkout. Tente novamente.'), { cause })
    } finally {
      checkoutBusy.value = false
    }
  }

  async function openPortal(): Promise<PortalSession> {
    portalBusy.value = true
    try {
      const session = await createPortalSession(request)
      if (!session?.url) throw new Error('Não foi possível abrir o gerenciamento da assinatura.')
      if (import.meta.client) window.location.assign(session.url)
      return session
    } catch (cause) {
      throw new Error(friendlyPaymentError(cause, 'Não foi possível abrir o gerenciamento da assinatura. Tente novamente.'), { cause })
    } finally {
      portalBusy.value = false
    }
  }

  return {
    me,
    plans,
    loaded,
    plansLoaded,
    loading,
    plansLoading,
    loadError,
    plansError,
    checkoutBusy,
    portalBusy,
    isAdmin,
    isPaid,
    subscription,
    hasSubscription,
    load,
    loadPlans,
    checkout,
    openPortal
  }
}
