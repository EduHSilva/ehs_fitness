<script setup lang="ts">
import {
  BILLING_CYCLES,
  cycleLabel,
  cycleSuffix,
  discountPercent,
  fitnessLimits,
  formatPlanDate,
  formatPrice,
  FREE_ACTIVE_STUDENTS_LIMIT,
  FREE_MEAL_TEMPLATES_LIMIT,
  FREE_WORKOUT_TEMPLATES_LIMIT,
  limitLabel,
  monthlyEquivalentCents,
  planCoversFitness,
  sortedPlans,
  subscriptionStatusLabel
} from '~/features/plan/plan'
import { usePlan } from '~/features/plan/usePlan'
import type { BillingCycle, SubscriptionPlan } from '~/features/plan/types'

const route = useRoute()
const router = useRouter()
const { isProfessional, user } = useSession()
const {
  me,
  plans,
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
} = usePlan()

const selectedCycles = ref<Record<string, BillingCycle>>({})
const actionError = ref('')
const feedback = ref('')

const userIsAdmin = computed(() => user.value?.roles?.includes('ADMIN') === true)
const canSeePlan = computed(() => isProfessional.value || userIsAdmin.value || isAdmin.value)
const fitnessPlans = computed(() => sortedPlans(plans.value.filter(planCoversFitness)))
const limits = computed(() => fitnessLimits(me.value))

function appBenefitLabel(app: string) {
  switch (app) {
    case 'FITNESS':
      return 'Fitness profissional completo'
    case 'FINANCES':
      return 'Finanças incluído'
    case 'BUDGETS':
      return 'Orçamentos incluído'
    case 'STUDY':
      return 'Estudos incluído'
    default:
      return app
  }
}

function cycleFor(plan: SubscriptionPlan): BillingCycle {
  return selectedCycles.value[plan.code] ?? 'MONTHLY'
}

function selectCycle(plan: SubscriptionPlan, cycle: BillingCycle) {
  selectedCycles.value = { ...selectedCycles.value, [plan.code]: cycle }
}

function checkoutButtonLabel(plan: SubscriptionPlan): string {
  if (checkoutBusy.value) return 'Redirecionando...'
  return `Assinar ${plan.name} (${cycleLabel(cycleFor(plan))})`
}

async function startCheckout(plan: SubscriptionPlan) {
  actionError.value = ''
  feedback.value = ''
  try {
    await checkout({ planCode: plan.code, cycle: cycleFor(plan) })
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : 'Não foi possível iniciar o checkout.'
  }
}

async function refresh() {
  await Promise.all([load(true), loadPlans(true)])
}

async function manageSubscription() {
  actionError.value = ''
  feedback.value = ''
  try {
    await openPortal()
  } catch (cause) {
    actionError.value = cause instanceof Error ? cause.message : 'Não foi possível abrir o gerenciamento da assinatura.'
  }
}

onMounted(async () => {
  const checkoutResult = typeof route.query.checkout === 'string' ? route.query.checkout : ''
  if (checkoutResult === 'success') {
    feedback.value = 'Checkout concluído. O status da assinatura pode levar alguns instantes para atualizar.'
  } else if (checkoutResult === 'cancel') {
    feedback.value = 'Checkout cancelado. Nenhuma cobrança foi realizada.'
  }
  await Promise.all([load(true), loadPlans()])
  if (checkoutResult) router.replace({ path: route.path })
})

useSeoMeta({ title: 'Plano e assinatura' })
</script>

<template>
  <div class="app-shell">
    <AppSidebar active="plan" />
    <main class="app-main module-page">
      <header class="app-topbar">
        <div>
          <p>ÁREA PROFISSIONAL</p>
          <h1>Plano e assinatura</h1>
        </div>
        <div class="topbar-actions">
          <button
            class="round-button"
            aria-label="Atualizar assinatura"
            :disabled="loading"
            @click="refresh"
          >
            <UIcon name="i-lucide-refresh-cw" />
          </button>
        </div>
      </header>

      <section
        v-if="!canSeePlan"
        class="page-state"
      >
        <UIcon name="i-lucide-lock" />
        <h2>Área para contas profissionais</h2>
        <p>O plano profissional do Fitness vale para personal trainers e nutricionistas. Alunos não possuem limites.</p>
      </section>

      <template v-else>
        <p
          v-if="feedback"
          class="notice-banner"
          role="status"
        >
          <UIcon name="i-lucide-circle-check" /> {{ feedback }}
        </p>
        <p
          v-if="actionError"
          class="form-error form-error-left"
          role="alert"
        >
          {{ actionError }}
        </p>

        <div
          v-if="loading && !me"
          class="page-state"
        >
          <UIcon
            name="i-lucide-loader-circle"
            class="spin"
          />
          <p>Carregando status da assinatura...</p>
        </div>
        <div
          v-else-if="loadError && !me"
          class="page-state error-state"
        >
          <UIcon name="i-lucide-circle-alert" />
          <p>{{ loadError }}</p>
          <button
            class="primary-button"
            @click="load(true)"
          >
            Tentar novamente
          </button>
        </div>

        <template v-else>
          <section class="subscription-card plan-status-card">
            <div class="subscription-icon">
              <UIcon :name="isPaid ? 'i-lucide-sparkles' : 'i-lucide-credit-card'" />
            </div>
            <div class="subscription-copy">
              <p class="eyebrow">
                <span /> status atual
              </p>
              <h2 v-if="isAdmin">
                Acesso ADMIN ilimitado
              </h2>
              <h2 v-else-if="isPaid">
                Plano profissional ativo
              </h2>
              <h2 v-else>
                Plano gratuito
              </h2>
              <p v-if="isAdmin">
                Contas ADMIN têm todos os recursos liberados, sem assinatura. A biblioteca ainda exige a role do domínio (personal para treinos, nutricionista para refeições).
              </p>
              <template v-else-if="isPaid">
                <p>
                  <template v-if="subscription">
                    {{ subscription.planName }} · {{ subscriptionStatusLabel(subscription.status) }}
                    <template v-if="subscription.currentPeriodEnd">
                      · renova/expira em {{ formatPlanDate(subscription.currentPeriodEnd) }}
                    </template>
                    <template v-if="subscription.cancelAtPeriodEnd">
                      · cancelamento agendado para o fim do período
                    </template>
                  </template>
                  <template v-else>
                    Seu plano profissional está ativo.
                  </template>
                </p>
                <div
                  v-if="hasSubscription"
                  class="form-actions"
                >
                  <button
                    type="button"
                    class="secondary-button"
                    :disabled="portalBusy"
                    @click="manageSubscription"
                  >
                    <UIcon name="i-lucide-settings-2" /> {{ portalBusy ? 'Abrindo...' : 'Gerenciar assinatura' }}
                  </button>
                </div>
              </template>
              <template v-else>
                <p>
                  No plano gratuito você acompanha até
                  <b>{{ limits.activeStudents ?? FREE_ACTIVE_STUDENTS_LIMIT }} alunos ativos</b>
                  e salva até
                  <b>{{ limits.workoutTemplates ?? FREE_WORKOUT_TEMPLATES_LIMIT }} modelos de treino</b>
                  e
                  <b>{{ limits.mealTemplates ?? FREE_MEAL_TEMPLATES_LIMIT }} modelos de refeição</b>.
                </p>
                <p
                  v-if="subscription && subscription.status === 'CANCELED'"
                  class="skills-hint"
                >
                  Última assinatura: {{ subscription.planName }} · {{ subscriptionStatusLabel(subscription.status) }}
                </p>
              </template>
            </div>
          </section>

          <section class="plan-comparison registration-card">
            <p class="eyebrow">
              <span /> comparativo
            </p>
            <h2>Gratuito x Profissional</h2>
            <div class="plan-comparison-grid">
              <div>
                <h3>Gratuito</h3>
                <ul>
                  <li>{{ limitLabel(limits.activeStudents ?? FREE_ACTIVE_STUDENTS_LIMIT, 'aluno ativo', 'alunos ativos') }}</li>
                  <li>{{ limitLabel(limits.workoutTemplates ?? FREE_WORKOUT_TEMPLATES_LIMIT, 'modelo de treino', 'modelos de treino') }}</li>
                  <li>{{ limitLabel(limits.mealTemplates ?? FREE_MEAL_TEMPLATES_LIMIT, 'modelo de refeição', 'modelos de refeição') }}</li>
                </ul>
              </div>
              <div class="plan-comparison-paid">
                <h3>Profissional</h3>
                <ul>
                  <li>Alunos ativos ilimitados</li>
                  <li>Modelos de treino ilimitados</li>
                  <li>Modelos de refeição ilimitados</li>
                </ul>
              </div>
            </div>
            <p class="skills-hint">
              Nos dois planos, os alunos com vínculo ativo continuam com acesso aos dados. Ao voltar para o gratuito, só é bloqueada a criação acima do limite.
            </p>
          </section>

          <section
            v-if="!isAdmin && !isPaid"
            class="plan-options"
          >
            <div class="section-heading">
              <div>
                <p>ESCOLHA SEU PLANO</p>
                <h2>Assinar o Fitness</h2>
              </div>
            </div>
            <p
              v-if="plansLoading && !fitnessPlans.length"
              class="skills-hint"
            >
              Carregando planos...
            </p>
            <p
              v-else-if="plansError && !fitnessPlans.length"
              class="form-error form-error-left"
              role="alert"
            >
              {{ plansError }}
            </p>
            <div
              v-else
              class="plan-card-grid"
            >
              <article
                v-for="plan in fitnessPlans"
                :key="plan.code"
                class="plan-card"
              >
                <div class="plan-card-heading">
                  <h3>{{ plan.name }}</h3>
                  <span
                    v-if="plan.trialDays > 0"
                    class="plan-trial-badge"
                  >{{ plan.trialDays }} dias grátis</span>
                </div>
                <p class="plan-description">
                  {{ plan.description }}
                </p>
                <div
                  class="plan-cycles"
                  role="group"
                  :aria-label="`Ciclo do plano ${plan.name}`"
                >
                  <button
                    v-for="cycle in BILLING_CYCLES"
                    :key="cycle"
                    type="button"
                    :class="{ active: cycleFor(plan) === cycle }"
                    :disabled="!plan.prices?.[cycle]"
                    @click="selectCycle(plan, cycle)"
                  >
                    <span>{{ cycleLabel(cycle) }}</span>
                    <small v-if="discountPercent(plan, cycle) > 0">-{{ discountPercent(plan, cycle) }}%</small>
                  </button>
                </div>
                <div class="plan-price">
                  <strong>{{ formatPrice(plan.prices?.[cycleFor(plan)]) }}</strong>
                  <span>{{ cycleSuffix(cycleFor(plan)) }}</span>
                </div>
                <p
                  v-if="monthlyEquivalentCents(plan, cycleFor(plan)) !== null && cycleFor(plan) !== 'MONTHLY'"
                  class="skills-hint"
                >
                  Equivale a {{ formatPrice({ priceCents: monthlyEquivalentCents(plan, cycleFor(plan)) ?? 0, currency: 'BRL' }) }}/mês
                </p>
                <p
                  v-else-if="plan.code !== 'FITNESS'"
                  class="skills-hint"
                >
                  Inclui Fitness completo e os demais apps do combo.
                </p>
                <ul class="plan-benefits">
                  <li
                    v-for="app in plan.entitledApps"
                    :key="app"
                  >
                    {{ appBenefitLabel(app) }}
                  </li>
                </ul>
                <button
                  type="button"
                  class="primary-button"
                  :disabled="checkoutBusy"
                  @click="startCheckout(plan)"
                >
                  <UIcon name="i-lucide-external-link" /> {{ checkoutButtonLabel(plan) }}
                </button>
              </article>
            </div>
            <p class="skills-hint">
              O pagamento é feito no ambiente seguro do Stripe (Checkout). Você pode cancelar ou trocar o cartão pelo Billing Portal a qualquer momento. A contratação também está disponível no site.
            </p>
          </section>
        </template>
      </template>
    </main>
  </div>
</template>

<style scoped>
.subscription-card {
  margin: 0 0 22px;
  padding: 24px;
  border: 1px solid var(--color-border);
  border-radius: 16px;
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.plan-status-card {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.subscription-icon {
  display: grid;
  flex: 0 0 auto;
  place-items: center;
  width: 46px;
  height: 46px;
  border-radius: 12px;
  color: var(--color-primary-strong);
  background: var(--color-primary-soft);
}

.subscription-icon svg {
  width: 22px;
}

.subscription-copy {
  display: grid;
  gap: 6px;
  min-width: 0;
}

.subscription-copy .eyebrow {
  margin-bottom: 2px;
}

.subscription-copy h2 {
  margin: 0;
  font-size: 21px;
  letter-spacing: -.02em;
}

.subscription-copy p {
  margin: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.5;
}

.subscription-copy .form-actions {
  margin-top: 10px;
}

.plan-comparison h2 {
  margin: 0 0 14px;
  font-size: 20px;
  letter-spacing: -.02em;
}

.plan-comparison-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 14px;
}

.plan-comparison-grid > div {
  padding: 14px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-bg);
}

.plan-comparison-grid .plan-comparison-paid {
  border-color: color-mix(in srgb, var(--color-primary) 38%, var(--color-border));
  background: color-mix(in srgb, var(--color-primary-soft) 70%, var(--color-surface));
}

.plan-comparison-grid h3 {
  margin: 0;
  font-size: 15px;
}

.plan-comparison-grid ul {
  display: grid;
  gap: 5px;
  margin: 9px 0 0;
  padding-left: 18px;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.45;
}

.plan-comparison .skills-hint {
  margin-bottom: 0;
}

.plan-options {
  margin-top: 4px;
}

.plan-options > .skills-hint:last-child {
  margin: 14px 0 0;
}

.plan-card-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
  gap: 14px;
}

.plan-card-grid .plan-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
}

.plan-card-heading {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.plan-card-heading h3 {
  margin: 0;
  font-size: 18px;
}

.plan-trial-badge {
  padding: 3px 9px;
  border-radius: 999px;
  color: var(--color-success);
  background: var(--color-success-soft);
  font-size: 11px;
  font-weight: 700;
}

.plan-description {
  margin: 0;
  color: var(--color-muted);
  font-size: 13px;
  line-height: 1.5;
}

.plan-cycles {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 6px;
}

.plan-cycles button {
  display: grid;
  justify-items: center;
  gap: 2px;
  padding: 8px 6px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  color: var(--color-muted);
  background: var(--color-bg);
  font: 600 12px var(--font-body);
  cursor: pointer;
}

.plan-cycles button small {
  color: var(--color-success);
  font-size: 10.5px;
  font-weight: 700;
}

.plan-cycles button.active {
  border-color: var(--color-primary);
  color: var(--color-primary-strong);
  background: var(--color-primary-soft);
}

.plan-cycles button:disabled {
  opacity: .45;
  cursor: not-allowed;
}

.plan-price {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.plan-price strong {
  font: 600 26px var(--font-heading);
  letter-spacing: -.02em;
}

.plan-price span {
  color: var(--color-muted);
  font-size: 12.5px;
}

.plan-card-grid .skills-hint {
  margin: 0;
}

.plan-benefits {
  display: grid;
  gap: 5px;
  margin: 0 0 4px;
  padding: 0;
  list-style: none;
  color: var(--color-muted);
  font-size: 13px;
}

.plan-benefits li {
  display: flex;
  align-items: center;
  gap: 6px;
}

.plan-benefits li::before {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 999px;
  background: var(--color-primary);
}

.plan-card-grid .primary-button {
  margin-top: auto;
}

@media (max-width: 640px) {
  .plan-status-card {
    flex-direction: column;
  }

  .plan-comparison-grid {
    grid-template-columns: 1fr;
  }
}
</style>
