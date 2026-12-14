<script setup lang="ts">
import { foodMacros, macrosLabel, mealMacros } from '~/features/diet/macros'
import { exerciseMetrics, mealFoodName, workoutScheduleLabel } from '~/features/export/export'
import { usePlanExport } from '~/features/export/usePlanExport'
import { formatDateBr, loadAdjustmentLabel, phaseTypeLabel, statusLabel } from '~/features/plans/periodization'
import type { PlanPhase } from '~/features/plans/types'
import { useStudentContext } from '~/features/students/useStudentContext'

const { studentId, studentName, loadContext } = useStudentContext()
const {
  plans,
  workouts,
  meals,
  approvedPlans,
  weekRows,
  dayMacros,
  dayHasMacros,
  loading,
  error,
  timelineOf,
  load
} = usePlanExport(studentId)

const printedAt = new Intl.DateTimeFormat('pt-BR', {
  dateStyle: 'short',
  timeStyle: 'short'
}).format(new Date())
const dayMacrosLabel = computed(() => macrosLabel(dayMacros.value))
const documentTitle = computed(() => `Plano de ${studentName.value || 'treino e alimentação'}`)

function phaseWorkoutNames(phase: PlanPhase) {
  return phase.workouts.length
    ? phase.workouts.map(workout => workout.name).join(' · ')
    : 'Nenhum treino vinculado'
}

function printDocument() {
  window.print()
}

onMounted(async () => {
  await Promise.all([loadContext(), load()])
})
definePageMeta({ key: route => route.fullPath })
useHead({ title: documentTitle })
</script>

<template>
  <div class="app-shell export-app">
    <AppSidebar active="export" />
    <main class="app-main export-main">
      <header class="app-topbar no-print">
        <div>
          <p>DOCUMENTO DO ALUNO</p>
          <h1>Exportar plano</h1>
        </div>
        <div class="topbar-actions">
          <NuxtLink
            :to="{ path: '/home', query: $route.query }"
            class="secondary-button"
          >
            Voltar
          </NuxtLink>
          <button
            class="primary-button"
            :disabled="loading || Boolean(error)"
            @click="printDocument"
          >
            <UIcon name="i-lucide-printer" /> Imprimir / Salvar PDF
          </button>
        </div>
      </header>
      <StudentSwitcher class="no-print" />
      <div
        v-if="loading"
        class="page-state no-print"
      >
        <UIcon
          name="i-lucide-loader-circle"
          class="spin"
        />
        <p>Preparando a exportação...</p>
      </div>
      <div
        v-else-if="error"
        class="page-state error-state no-print"
      >
        <UIcon name="i-lucide-circle-alert" />
        <p>{{ error }}</p>
        <button
          class="primary-button"
          @click="load"
        >
          Tentar novamente
        </button>
      </div>
      <article
        v-else
        class="export-document"
      >
        <header class="export-cover">
          <div class="export-brand">
            <span class="brand-mark"><UIcon name="i-lucide-activity" /></span>
            <div>
              <b>Fitness</b>
              <small>Desenvolvido por EHS Solutions</small>
            </div>
          </div>
          <div class="export-cover-meta">
            <p>PLANO DE TREINO E ALIMENTAÇÃO</p>
            <h1>{{ studentName || 'Meu plano' }}</h1>
            <span>Gerado em {{ printedAt }}</span>
          </div>
        </header>

        <p class="export-intro">
          Documento com a periodização, todos os treinos da biblioteca, a agenda semanal e as
          refeições cadastradas. Use o botão Imprimir / Salvar PDF para gerar o arquivo.
        </p>

        <section class="export-section">
          <h2>Planos de periodização</h2>
          <p
            v-if="!plans.length"
            class="export-empty"
          >
            Nenhum plano de periodização cadastrado.
          </p>
          <article
            v-for="plan in approvedPlans"
            :key="plan.id"
            class="export-card export-plan"
          >
            <div class="export-card-head">
              <div>
                <h3>{{ plan.name }}</h3>
                <p>
                  {{ statusLabel(plan.status) }} · {{ formatDateBr(plan.start_date) }} a
                  {{ formatDateBr(plan.end_date) }} · {{ plan.duration_weeks }} semanas
                </p>
              </div>
              <span
                v-if="plan.status === 'ACTIVE' && plan.current_week"
                class="export-badge"
              >
                Semana {{ plan.current_week }}
              </span>
            </div>
            <ol class="export-timeline">
              <li
                v-for="item in timelineOf(plan)"
                :key="`${plan.id}-${item.position}`"
              >
                <div class="export-phase-head">
                  <b>{{ item.position }}. {{ phaseTypeLabel(item.phase.type) }}</b>
                  <span>
                    {{ formatDateBr(item.startDate) }} a {{ formatDateBr(item.endDate) }} ·
                    {{ item.phase.duration_weeks }} sem · {{ loadAdjustmentLabel(item.phase.load_adjustment_percent) }}
                  </span>
                </div>
                <p
                  v-if="item.phase.notes"
                  class="export-note"
                >
                  {{ item.phase.notes }}
                </p>
                <p class="export-muted">
                  {{ phaseWorkoutNames(item.phase) }}
                </p>
              </li>
            </ol>
          </article>
        </section>

        <section class="export-section">
          <h2>Agenda semanal</h2>
          <div class="export-week">
            <div
              v-for="row in weekRows"
              :key="row.day"
              class="export-week-day"
            >
              <b>{{ row.label }}</b>
              <span>{{ row.workoutName }}</span>
            </div>
          </div>
        </section>

        <section class="export-section">
          <h2>Treinos ({{ workouts.length }})</h2>
          <p
            v-if="!workouts.length"
            class="export-empty"
          >
            Nenhum treino cadastrado.
          </p>
          <article
            v-for="workout in workouts"
            :key="workout.id"
            class="export-card export-workout"
          >
            <div class="export-card-head">
              <div>
                <h3>{{ workout.name }}</h3>
                <p>{{ workoutScheduleLabel(workout) }} · {{ workout.exercises?.length ?? 0 }} exercícios</p>
              </div>
            </div>
            <table
              v-if="workout.exercises?.length"
              class="export-table"
            >
              <thead>
                <tr>
                  <th>Exercício</th>
                  <th>Prescrição</th>
                  <th>Observação</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="exercise in workout.exercises"
                  :key="exercise.id"
                >
                  <td><b>{{ exercise.name }}</b></td>
                  <td>{{ exerciseMetrics(exercise).join(' · ') || '—' }}</td>
                  <td>{{ exercise.notes || '—' }}</td>
                </tr>
              </tbody>
            </table>
            <p
              v-else
              class="export-empty"
            >
              Treino sem exercícios.
            </p>
          </article>
        </section>

        <section class="export-section">
          <h2>Refeições ({{ meals.length }})</h2>
          <p
            v-if="!meals.length"
            class="export-empty"
          >
            Nenhuma refeição cadastrada.
          </p>
          <article
            v-for="meal in meals"
            :key="meal.id"
            class="export-card export-meal"
          >
            <div class="export-card-head">
              <h3>{{ meal.name }}</h3>
              <span class="export-badge">{{ meal.hour || 'Sem horário' }}</span>
            </div>
            <table
              v-if="meal.foods?.length"
              class="export-table"
            >
              <thead>
                <tr>
                  <th>Alimento</th>
                  <th>Quantidade</th>
                  <th>Macros</th>
                </tr>
              </thead>
              <tbody>
                <tr
                  v-for="(food, index) in meal.foods"
                  :key="index"
                >
                  <td>
                    <b>{{ mealFoodName(food) }}</b>
                    <small
                      v-if="food.observation"
                      class="export-food-observation"
                    > · {{ food.observation }}</small>
                  </td>
                  <td>{{ food.quantity ? `${food.quantity} g` : '—' }}</td>
                  <td>{{ foodMacros(food, Number(food.quantity) || 0) || '—' }}</td>
                </tr>
              </tbody>
            </table>
            <p
              v-else
              class="export-empty"
            >
              Refeição sem alimentos.
            </p>
            <p
              v-if="mealMacros(meal)"
              class="export-total"
            >
              Total da refeição: {{ mealMacros(meal) }}
            </p>
          </article>
          <div
            v-if="dayHasMacros"
            class="export-day-total"
          >
            Total diário: {{ dayMacrosLabel }}
          </div>
        </section>

        <footer class="export-footer">
          <span>Fitness · EHS Solutions</span>
          <span>Documento gerado em {{ printedAt }}</span>
        </footer>
      </article>
    </main>
  </div>
</template>
