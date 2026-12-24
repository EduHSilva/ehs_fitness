export type BillingCycle = 'MONTHLY' | 'QUARTERLY' | 'YEARLY'

export type SubscriptionStatus = 'PENDING' | 'TRIALING' | 'ACTIVE' | 'GRACE' | 'CANCELED'

export type AppPlanCode = 'FREE' | 'PAY'

export type PlanPrice = {
  priceCents: number
  currency: string
}

export type SubscriptionPlan = {
  code: string
  name: string
  description: string
  trialDays: number
  entitledApps: string[]
  prices: Partial<Record<BillingCycle, PlanPrice>>
}

export type SubscriptionSummary = {
  planCode: string
  planName: string
  cycle: BillingCycle | string
  status: SubscriptionStatus | string
  currentPeriodStart?: string | null
  currentPeriodEnd?: string | null
  graceUntil?: string | null
  cancelAtPeriodEnd: boolean
  trialEnd?: string | null
}

export type AppEntitlementFeatures = {
  unlimitedStudents?: boolean
  unlimitedLibrary?: boolean
}

export type AppEntitlementLimits = {
  activeStudents?: number | null
  workoutTemplates?: number | null
  mealTemplates?: number | null
}

export type AppEntitlement = {
  plan: AppPlanCode | string
  features: AppEntitlementFeatures
  limits: AppEntitlementLimits
}

export type SubscriptionMe = {
  userId: string
  admin: boolean
  subscription: SubscriptionSummary | null
  apps: Record<string, AppEntitlement>
}

export type CheckoutSession = {
  sessionId: string
  url: string
}

export type PortalSession = {
  url: string
}

export type PlanLimitDetails = {
  code: 'PLAN_LIMIT_EXCEEDED'
  feature?: string
  limit?: number
  current?: number | null
  message?: string
}

export type FitnessLimits = {
  activeStudents: number | null
  workoutTemplates: number | null
  mealTemplates: number | null
}

export type LimitFeature = 'activeStudents' | 'workoutTemplates' | 'mealTemplates'
