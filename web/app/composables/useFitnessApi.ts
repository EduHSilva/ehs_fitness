import { extractPlanLimit } from '~/features/plan/plan'
import type { PlanLimitDetails } from '~/features/plan/types'

export function useFitnessApi() {
  async function request<T>(path: string, options: Parameters<typeof $fetch>[1] = {}): Promise<T> {
    const token = readSessionToken()
    if (!token) {
      await navigateTo('/login')
      throw new Error('Sessao expirada.')
    }

    try {
      return await $fetch<T>(`/api${path}`, {
        ...options,
        headers: {
          ...options.headers,
          'Authorization': `Bearer ${token}`,
          'Accept-Language': 'pt_BR'
        }
      })
    } catch (error: unknown) {
      const status = (error as { statusCode?: number, response?: { status?: number } }).statusCode
        ?? (error as { response?: { status?: number } }).response?.status
      if (status === 401) {
        clearSession()
        await navigateTo('/login')
      }
      // 402 `PLAN_LIMIT_EXCEEDED` (corpo cru, sem envelope): abre o modal global com CTA
      // para `/plan`, mas relança o erro para a tela não achar que a ação deu certo.
      const details = extractPlanLimit(error)
      if (details) {
        const planLimit = useState<PlanLimitDetails | null>('plan-limit-modal', () => null)
        planLimit.value = details
      }
      throw error
    }
  }

  return { request }
}
