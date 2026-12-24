import type { PlanLimitDetails } from './types'

/** Estado global do modal de limite do plano gratuito (alimentado pelo 402 em `useFitnessApi`). */
export function usePlanLimit() {
  const planLimit = useState<PlanLimitDetails | null>('plan-limit-modal', () => null)

  function show(details: PlanLimitDetails) {
    planLimit.value = details
  }

  function close() {
    planLimit.value = null
  }

  return { planLimit, show, close }
}
