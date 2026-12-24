import { errorMessage } from '~/types/api'
import type {
  BillingCycle,
  FitnessLimits,
  LimitFeature,
  PlanLimitDetails,
  PlanPrice,
  SubscriptionMe,
  SubscriptionPlan
} from './types'

export const BILLING_CYCLES: BillingCycle[] = ['MONTHLY', 'QUARTERLY', 'YEARLY']

export const CYCLE_MONTHS: Record<BillingCycle, number> = {
  MONTHLY: 1,
  QUARTERLY: 3,
  YEARLY: 12
}

export const FREE_ACTIVE_STUDENTS_LIMIT = 10
export const FREE_WORKOUT_TEMPLATES_LIMIT = 5
export const FREE_MEAL_TEMPLATES_LIMIT = 5

type FetchErrorLike = {
  statusCode?: number
  status?: number
  data?: unknown
  response?: { status?: number, _data?: unknown }
}

export function errorStatus(error: unknown): number | null {
  const candidate = error as FetchErrorLike | null
  if (!candidate || typeof candidate !== 'object') return null
  const status = candidate.statusCode ?? candidate.status ?? candidate.response?.status
  return typeof status === 'number' ? status : null
}

/** Lê o corpo JSON do erro tanto no formato do `$fetch` quanto em `response._data`. */
export function errorBody(error: unknown): Record<string, unknown> | null {
  const candidate = error as FetchErrorLike | null
  if (!candidate || typeof candidate !== 'object') return null
  let body = candidate.data ?? candidate.response?._data
  if (typeof body === 'string') {
    try {
      body = JSON.parse(body)
    } catch {
      return null
    }
  }
  return body && typeof body === 'object' ? body as Record<string, unknown> : null
}

function numberOrNull(value: unknown): number | null {
  if (typeof value === 'number' && Number.isFinite(value)) return value
  if (typeof value === 'string' && value.trim() !== '') {
    const parsed = Number(value)
    return Number.isFinite(parsed) ? parsed : null
  }
  return null
}

/**
 * O gate do plano gratuito responde 402 com corpo cru
 * `{ code: 'PLAN_LIMIT_EXCEEDED', feature, limit, current, message }` (sem envelope).
 */
export function extractPlanLimit(error: unknown): PlanLimitDetails | null {
  if (errorStatus(error) !== 402) return null
  const body = errorBody(error)
  if (!body || body.code !== 'PLAN_LIMIT_EXCEEDED') return null
  const limit = numberOrNull(body.limit)
  return {
    code: 'PLAN_LIMIT_EXCEEDED',
    feature: typeof body.feature === 'string' ? body.feature : undefined,
    limit: limit ?? undefined,
    current: numberOrNull(body.current),
    message: typeof body.message === 'string' ? body.message : undefined
  }
}

export function planLimitFeatureLabel(feature?: string | null): string {
  switch (feature) {
    case 'activeStudents':
      return 'Alunos ativos'
    case 'workoutTemplates':
      return 'Modelos de treino'
    case 'mealTemplates':
      return 'Modelos de refeição'
    default:
      return 'Limite do plano gratuito'
  }
}

export function planLimitMessage(details?: PlanLimitDetails | null): string {
  const message = details?.message?.trim()
  if (message) return message
  const feature = details?.feature
  if (feature === 'activeStudents') {
    return `Você atingiu o limite de ${details?.limit ?? FREE_ACTIVE_STUDENTS_LIMIT} alunos ativos do plano gratuito. Assine o plano pago para acompanhar alunos ilimitados.`
  }
  if (feature === 'workoutTemplates') {
    return `Você atingiu o limite de ${details?.limit ?? FREE_WORKOUT_TEMPLATES_LIMIT} modelos de treino do plano gratuito. Assine o plano pago para liberar modelos ilimitados.`
  }
  if (feature === 'mealTemplates') {
    return `Você atingiu o limite de ${details?.limit ?? FREE_MEAL_TEMPLATES_LIMIT} modelos de refeição do plano gratuito. Assine o plano pago para liberar modelos ilimitados.`
  }
  return 'Você atingiu um limite do plano gratuito. Assine o plano pago para liberar o uso ilimitado.'
}

export function planLimitUsage(details?: PlanLimitDetails | null): string {
  if (!details) return ''
  const limit = details.limit
  const current = details.current
  if (typeof limit === 'number' && typeof current === 'number') return `${current} de ${limit}`
  if (typeof limit === 'number') return `Limite de ${limit}`
  return ''
}

export function cycleLabel(cycle?: string | null): string {
  switch ((cycle ?? '').toUpperCase()) {
    case 'MONTHLY':
      return 'Mensal'
    case 'QUARTERLY':
      return 'Trimestral'
    case 'YEARLY':
      return 'Anual'
    default:
      return cycle || '—'
  }
}

export function cycleSuffix(cycle: BillingCycle): string {
  switch (cycle) {
    case 'MONTHLY':
      return '/mês'
    case 'QUARTERLY':
      return '/trimestre'
    case 'YEARLY':
      return '/ano'
  }
}

export function subscriptionStatusLabel(status?: string | null): string {
  switch ((status ?? '').toUpperCase()) {
    case 'PENDING':
      return 'Pagamento pendente'
    case 'TRIALING':
      return 'Em teste grátis'
    case 'ACTIVE':
      return 'Ativa'
    case 'GRACE':
      return 'Em carência'
    case 'CANCELED':
      return 'Cancelada'
    default:
      return status || 'Sem assinatura'
  }
}

export function formatPlanDate(value?: string | null): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' }).format(date)
}

export function formatPrice(price?: PlanPrice | null): string {
  if (!price || typeof price.priceCents !== 'number') return '—'
  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: price.currency || 'BRL'
  }).format(price.priceCents / 100)
}

export function planPrice(plan: SubscriptionPlan, cycle: BillingCycle): PlanPrice | undefined {
  return plan.prices?.[cycle]
}

export function discountPercent(plan: SubscriptionPlan, cycle: BillingCycle): number {
  if (cycle === 'MONTHLY') return 0
  const monthly = plan.prices?.MONTHLY?.priceCents
  const current = plan.prices?.[cycle]?.priceCents
  if (!monthly || !current) return 0
  const full = monthly * CYCLE_MONTHS[cycle]
  if (full <= current) return 0
  return Math.round((1 - current / full) * 100)
}

export function monthlyEquivalentCents(plan: SubscriptionPlan, cycle: BillingCycle): number | null {
  const price = plan.prices?.[cycle]?.priceCents
  if (typeof price !== 'number') return null
  return Math.round(price / CYCLE_MONTHS[cycle])
}

export const PLAN_ORDER = ['FITNESS', 'ALL']

export function sortedPlans(plans: SubscriptionPlan[]): SubscriptionPlan[] {
  return [...plans].sort((a, b) => {
    const ai = PLAN_ORDER.indexOf(a.code)
    const bi = PLAN_ORDER.indexOf(b.code)
    if (ai === -1 && bi === -1) return a.name.localeCompare(b.name, 'pt-BR')
    if (ai === -1) return 1
    if (bi === -1) return -1
    return ai - bi
  })
}

export function planCoversFitness(plan: SubscriptionPlan): boolean {
  const apps = Array.isArray(plan.entitledApps) ? plan.entitledApps : []
  return apps.includes('FITNESS') || plan.code === 'FITNESS' || plan.code === 'ALL'
}

export function isFitnessAdmin(me?: SubscriptionMe | null): boolean {
  return me?.admin === true
}

export function fitnessAppEntitlement(me?: SubscriptionMe | null) {
  return me?.apps?.FITNESS ?? null
}

export function isFitnessPaid(me?: SubscriptionMe | null): boolean {
  if (!me) return false
  if (me.admin) return true
  const entitlement = fitnessAppEntitlement(me)
  return entitlement?.plan === 'PAY'
    || entitlement?.features?.unlimitedStudents === true
    || entitlement?.features?.unlimitedLibrary === true
}

function limitOrFallback(value: number | null | undefined, fallback: number): number | null {
  if (value === null) return null
  if (typeof value === 'number' && Number.isFinite(value) && value >= 0) return value
  return fallback
}

/** Limites efetivos do Fitness (`null` = ilimitado), já considerando ADMIN e o plano pago. */
export function fitnessLimits(me?: SubscriptionMe | null): FitnessLimits {
  const entitlement = fitnessAppEntitlement(me)
  const unlimitedAll = isFitnessPaid(me)
  if (unlimitedAll) {
    return { activeStudents: null, workoutTemplates: null, mealTemplates: null }
  }
  const limits = entitlement?.limits
  const unlimitedLibrary = entitlement?.features?.unlimitedLibrary === true
  return {
    activeStudents: limitOrFallback(limits?.activeStudents, FREE_ACTIVE_STUDENTS_LIMIT),
    workoutTemplates: unlimitedLibrary ? null : limitOrFallback(limits?.workoutTemplates, FREE_WORKOUT_TEMPLATES_LIMIT),
    mealTemplates: unlimitedLibrary ? null : limitOrFallback(limits?.mealTemplates, FREE_MEAL_TEMPLATES_LIMIT)
  }
}

export function studentIdentity(student: { student_id?: string, link_id?: number }): string {
  const studentId = (student.student_id ?? '').trim()
  if (studentId) return studentId
  return `link:${student.link_id ?? ''}`
}

/** Alunos ativos distintos (o mesmo aluno em dois domínios conta uma vez, como no backend). */
export function activeStudentsCount(students: Array<{ student_id?: string, link_id?: number }>): number {
  const seen = new Set<string>()
  for (const student of students) seen.add(studentIdentity(student))
  return seen.size
}

export function limitLabel(limit: number | null, singular: string, plural: string): string {
  return limit === null ? `Ilimitado` : `${limit} ${limit === 1 ? singular : plural}`
}

export function templateUsageLabel(me: SubscriptionMe | null | undefined, feature: 'workoutTemplates' | 'mealTemplates', current: number): string {
  const limits = fitnessLimits(me)
  const limit = limits[feature]
  const noun = feature === 'workoutTemplates' ? 'modelos de treino' : 'modelos de refeição'
  if (limit === null) return `Modelos ilimitados (${current} ${current === 1 ? 'modelo' : 'modelos'} salvos)`
  return `${current} de ${limit} ${noun}`
}

export function activeStudentsUsageLabel(me: SubscriptionMe | null | undefined, current: number): string {
  const limits = fitnessLimits(me)
  if (limits.activeStudents === null) return `Alunos ativos ilimitados (${current} ${current === 1 ? 'aluno' : 'alunos'})`
  return `${current} de ${limits.activeStudents} alunos ativos`
}

export function limitReached(limit: number | null, current: number): boolean {
  return limit !== null && current >= limit
}

export function friendlyPaymentError(error: unknown, fallback: string): string {
  const status = errorStatus(error)
  const body = errorBody(error)
  const backendMessage = typeof body?.message === 'string' ? body.message.trim() : ''
  if (status === 409) {
    return backendMessage || 'Você já possui uma assinatura ativa ou um checkout pendente. Gerencie sua assinatura para alterar o plano.'
  }
  if (status === 404) {
    return backendMessage || 'Você ainda não possui uma assinatura para gerenciar.'
  }
  if (status === 503) {
    return 'O pagamento está indisponível no momento. Tente novamente em instantes.'
  }
  if (status === 502) {
    return 'Não foi possível conectar ao provedor de pagamento. Tente novamente em instantes.'
  }
  return errorMessage(error, fallback)
}

export function limitFeatureNoun(feature: LimitFeature): string {
  switch (feature) {
    case 'activeStudents':
      return 'alunos ativos'
    case 'workoutTemplates':
      return 'modelos de treino'
    case 'mealTemplates':
      return 'modelos de refeição'
  }
}
