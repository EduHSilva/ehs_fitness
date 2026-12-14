<script setup lang="ts">
import { usePlans } from '~/features/plans/usePlans'
import {
  PHASE_TYPE_OPTIONS,
  formatDateBr,
  loadAdjustmentLabel,
  phaseTypeHint,
  phaseTypeLabel,
  statusLabel
} from '~/features/plans/periodization'
import type { PlanPhaseType } from '~/features/plans/types'
import { useStudentContext } from '~/features/students/useStudentContext'

const { studentId, studentName, canManageWorkouts, managerName, loadContext } = useStudentContext()
const {
  plans,
  workouts,
  loading,
  saving,
  error: loadError,
  actionError,
  formError,
  showForm,
  editingId,
  name,
  startDate,
  durationWeeks,
  phases,
  pendingDelete,
  pendingActivate,
  deleting,
  activating,
  readOnly,
  phaseWeeks,
  draftDays,
  durationMismatch,
  currentTimeline,
  timelineOf,
  endDateOf,
  totalDaysOf,
  load,
  openForm,
  cancelForm,
  addPhase,
  removePhase,
  movePhase,
  changePhaseType,
  togglePhaseWorkout,
  hasPhaseWorkout,
  syncDuration,
  save,
  requestDelete,
  cancelDelete,
  confirmDelete,
  requestActivate,
  cancelActivate,
  confirmActivate
} = usePlans(studentId, canManageWorkouts)

const deleteOpen = computed({
  get: () => Boolean(pendingDelete.value),
  set: (open: boolean) => { if (!open) cancelDelete() }
})
const deleteDescription = computed(() => pendingDelete.value
  ? `Deseja excluir "${pendingDelete.value.name}"? As fases e os vínculos com treinos são removidos.`
  : '')

const activateOpen = computed({
  get: () => Boolean(pendingActivate.value),
  set: (open: boolean) => { if (!open) cancelActivate() }
})
const activateDescription = computed(() => pendingActivate.value
  ? `"${pendingActivate.value.name}" passa a ser o plano ativo. O plano ativo atual é encerrado.`
  : '')

const statusClass = (status: string) => {
  if (status === 'ACTIVE') return 'is-active'
  if (status === 'DRAFT') return 'is-draft'
  return 'is-ended'
}

function onPhaseTypeChange(index: number, event: Event) {
  changePhaseType(index, (event.target as HTMLSelectElement).value as PlanPhaseType)
}

onMounted(async () => {
  await Promise.all([loadContext(), load()])
})
definePageMeta({ key: route => route.fullPath })
useSeoMeta({ title: 'Planos de treino' })
</script>

<template>
  <div class="app-shell">
    <UModal
      v-model:open="deleteOpen"
      title="Excluir plano"
      :description="deleteDescription"
      :dismissible="!deleting"
    >
      <template #footer>
        <div class="form-actions">
          <button
            class="secondary-button"
            :disabled="deleting"
            @click="cancelDelete"
          >
            Cancelar
          </button>
          <button
            class="primary-button"
            :disabled="deleting"
            @click="confirmDelete"
          >
            {{ deleting ? 'Excluindo...' : 'Excluir' }}
          </button>
        </div>
      </template>
    </UModal>
    <UModal
      v-model:open="activateOpen"
      title="Ativar plano"
      :description="activateDescription"
      :dismissible="!activating"
    >
      <template #footer>
        <div class="form-actions">
          <button
            class="secondary-button"
            :disabled="activating"
            @click="cancelActivate"
          >
            Cancelar
          </button>
          <button
            class="primary-button"
            :disabled="activating"
            @click="confirmActivate"
          >
            {{ activating ? 'Ativando...' : 'Ativar' }}
          </button>
        </div>
      </template>
    </UModal>
    <AppSidebar active="plans" />
    <main class="app-main module-page">
      <header class="app-topbar">
        <div><p>SUA PROGRAMAÇÃO</p><h1>Planos de treino</h1></div>
        <div class="topbar-actions">
          <button
            v-if="!readOnly"
            class="secondary-button"
            @click="openForm()"
          >
            <UIcon name="i-lucide-plus" /> Novo plano
          </button>
          <NuxtLink
            :to="{ path: '/workouts', query: $route.query }"
            class="secondary-button"
          >
            <UIcon name="i-lucide-dumbbell" /> Treinos
          </NuxtLink>
          <NuxtLink
            :to="{ path: '/export', query: $route.query }"
            class="secondary-button"
          >
            <UIcon name="i-lucide-file-down" /> Exportar
          </NuxtLink>
          <button
            class="round-button"
            aria-label="Atualizar planos"
            :disabled="loading"
            @click="load"
          >
            <UIcon name="i-lucide-refresh-cw" />
          </button>
        </div>
      </header>
      <StudentSwitcher />
      <p
        v-if="studentName"
        class="student-context"
      >
        <UIcon name="i-lucide-user-round" />
        <template v-if="readOnly">
          Você está consultando os planos de <b>{{ studentName }}</b>. Apenas o personal trainer do vínculo pode editar.
        </template>
        <template v-else>
          Você está gerenciando os planos de <b>{{ studentName }}</b>.
        </template>
        <NuxtLink to="/plans">Voltar para meus planos</NuxtLink>
      </p>
      <p
        v-if="!studentName && readOnly && managerName('PERSONAL')"
        class="notice-banner"
      >
        <UIcon name="i-lucide-lock" /> Seus planos e treinos são gerenciados por <b>{{ managerName('PERSONAL') }}</b>.
      </p>
      <section class="module-intro">
        <div>
          <p class="eyebrow">
            <span /> periodização
          </p><h2>Treine por fases</h2><p>Defina a duração do plano e encadeie adaptação, progressão de carga e deload. Cada fase reaproveita os treinos cadastrados.</p>
        </div><UIcon name="i-lucide-layers" />
      </section>
      <p
        v-if="actionError"
        class="form-error form-error-left"
        role="alert"
      >
        {{ actionError }}
      </p>
      <section
        v-if="showForm && !readOnly"
        class="registration-card"
      >
        <div class="registration-heading">
          <div>
            <p class="eyebrow">
              <span /> {{ editingId ? 'editando' : 'novo planejamento' }}
            </p><h2>{{ editingId ? 'Editar plano' : 'Cadastrar plano' }}</h2>
          </div><button
            class="icon-text-button"
            @click="cancelForm"
          >
            <UIcon name="i-lucide-x" /> Cancelar
          </button>
        </div>
        <div class="form-two-columns">
          <label>Nome do plano<input
            v-model="name"
            placeholder="Ex.: Hipertrofia 90 dias"
            maxlength="120"
          ></label>
          <label>Início<input
            v-model="startDate"
            type="date"
          ></label>
        </div>
        <div class="plan-duration-row">
          <label>Duração (semanas)<input
            v-model.number="durationWeeks"
            type="number"
            min="1"
            max="104"
          ></label>
          <small>{{ draftDays }} dias · fases somam {{ phaseWeeks }} semanas</small>
          <button
            v-if="durationMismatch"
            type="button"
            class="icon-text-button"
            @click="syncDuration"
          >
            <UIcon name="i-lucide-wand-2" /> Usar soma das fases
          </button>
        </div>
        <div class="plan-form-phases">
          <article
            v-for="(phase, index) in phases"
            :key="`${phase.type}-${index}`"
            class="plan-form-phase"
          >
            <div class="plan-phase-head">
              <b>{{ index + 1 }}ª fase</b>
              <div class="plan-actions">
                <button
                  type="button"
                  aria-label="Mover fase para cima"
                  :disabled="index === 0"
                  @click="movePhase(index, -1)"
                >
                  <UIcon name="i-lucide-arrow-up" />
                </button>
                <button
                  type="button"
                  aria-label="Mover fase para baixo"
                  :disabled="index === phases.length - 1"
                  @click="movePhase(index, 1)"
                >
                  <UIcon name="i-lucide-arrow-down" />
                </button>
                <button
                  type="button"
                  aria-label="Remover fase"
                  :disabled="phases.length === 1"
                  @click="removePhase(index)"
                >
                  <UIcon name="i-lucide-trash-2" />
                </button>
              </div>
            </div>
            <div class="plan-phase-fields">
              <label>Tipo<select
                :value="phase.type"
                @change="onPhaseTypeChange(index, $event)"
              >
                <option
                  v-for="option in PHASE_TYPE_OPTIONS"
                  :key="option.value"
                  :value="option.value"
                >
                  {{ option.label }}
                </option>
              </select></label>
              <label>Semanas<input
                v-model.number="phase.duration_weeks"
                type="number"
                min="1"
                max="52"
              ></label>
              <label>Ajuste de carga (%)<input
                v-model.number="phase.load_adjustment_percent"
                type="number"
                :min="-60"
                :max="50"
                step="5"
              ></label>
            </div>
            <p class="phase-hint">
              {{ phaseTypeHint(phase.type) }} {{ loadAdjustmentLabel(phase.load_adjustment_percent) }} em todos os treinos da fase.
            </p>
            <label>Observação da fase<input
              v-model="phase.notes"
              maxlength="255"
              placeholder="Ex.: foco em técnica e amplitude"
            ></label>
            <div class="plan-workout-options">
              <button
                v-for="workout in workouts"
                :key="workout.id"
                type="button"
                :class="{ active: hasPhaseWorkout(index, workout.id) }"
                @click="togglePhaseWorkout(index, workout)"
              >
                <UIcon :name="hasPhaseWorkout(index, workout.id) ? 'i-lucide-check' : 'i-lucide-plus'" />
                {{ workout.name }}
              </button>
              <small v-if="!workouts.length">
                Cadastre treinos para vinculá-los às fases.
              </small>
            </div>
          </article>
        </div>
        <div class="form-actions plan-add-phase">
          <button
            v-for="option in PHASE_TYPE_OPTIONS"
            :key="option.value"
            type="button"
            class="secondary-button"
            :disabled="phases.length >= 12"
            @click="addPhase(option.value)"
          >
            <UIcon name="i-lucide-plus" /> {{ option.label }}
          </button>
        </div>
        <div
          v-if="currentTimeline.length"
          class="plan-preview"
        >
          <h3>Linha do tempo</h3>
          <ul class="plan-timeline">
            <li
              v-for="item in currentTimeline"
              :key="`preview-${item.position}`"
            >
              <span class="plan-dot" />
              <div>
                <div class="plan-phase-head">
                  <b>{{ item.position }}. {{ phaseTypeLabel(item.phase.type) }}</b>
                  <small>{{ formatDateBr(item.startDate) }} → {{ formatDateBr(item.endDate) }} · {{ item.phase.duration_weeks }} sem</small>
                </div>
                <div class="plan-phase-workouts">
                  <span v-if="!item.phase.workouts.length">Nenhum treino vinculado</span>
                  <span
                    v-for="workout in item.phase.workouts"
                    :key="workout.id"
                  >{{ workout.name }}</span>
                </div>
              </div>
            </li>
          </ul>
        </div>
        <p
          v-if="formError"
          class="form-error form-error-left"
        >
          {{ formError }}
        </p>
        <div class="form-actions">
          <button
            class="secondary-button"
            @click="cancelForm"
          >
            Cancelar
          </button>
          <button
            class="primary-button"
            :disabled="saving"
            @click="save"
          >
            {{ saving ? 'Salvando...' : (editingId ? 'Salvar alterações' : 'Salvar plano') }}
          </button>
        </div>
      </section>
      <div
        v-if="loading"
        class="page-state"
      >
        <UIcon
          name="i-lucide-loader-circle"
          class="spin"
        /><p>Carregando planos...</p>
      </div>
      <div
        v-else-if="loadError"
        class="page-state error-state"
      >
        <UIcon name="i-lucide-circle-alert" /><p>{{ loadError }}</p><button
          class="primary-button"
          @click="load"
        >
          Tentar novamente
        </button>
      </div>
      <div
        v-else-if="!plans.length"
        class="page-state"
      >
        <UIcon name="i-lucide-layers" /><h2>Nenhum plano cadastrado</h2><p v-if="readOnly">
          O profissional responsável ainda não cadastrou um plano de periodização.
        </p><p v-else>
          Crie o primeiro plano, defina a duração e encadeie as fases.
        </p><button
          v-if="!readOnly"
          class="primary-button"
          @click="openForm()"
        >
          Cadastrar plano
        </button>
      </div>
      <section
        v-else
        class="workout-list"
      >
        <article
          v-for="plan in plans"
          :key="plan.id"
          class="plan-card"
        >
          <div class="plan-head">
            <div>
              <h2>{{ plan.name }}</h2>
              <div class="plan-meta">
                <span :class="['plan-status', statusClass(plan.status)]">{{ statusLabel(plan.status) }}</span>
                <span v-if="plan.status === 'ACTIVE' && plan.current_week">
                  Semana {{ plan.current_week }} de {{ plan.duration_weeks }}
                </span>
                <span>{{ formatDateBr(plan.start_date) }} → {{ formatDateBr(endDateOf(plan)) }} · {{ plan.duration_weeks }} semanas ({{ totalDaysOf(plan) }} dias)</span>
              </div>
            </div>
            <div
              v-if="!readOnly"
              class="plan-actions"
            >
              <button
                v-if="plan.status !== 'ACTIVE'"
                type="button"
                class="activate-button"
                :disabled="activating"
                @click="requestActivate(plan)"
              >
                <UIcon name="i-lucide-play" /> Ativar
              </button>
              <button
                type="button"
                aria-label="Editar plano"
                @click="openForm(plan)"
              >
                <UIcon name="i-lucide-pencil" />
              </button>
              <button
                type="button"
                aria-label="Excluir plano"
                @click="requestDelete(plan)"
              >
                <UIcon name="i-lucide-trash-2" />
              </button>
            </div>
          </div>
          <ul class="plan-timeline">
            <li
              v-for="item in timelineOf(plan)"
              :key="`${plan.id}-${item.position}`"
            >
              <span class="plan-dot" />
              <div>
                <div class="plan-phase-head">
                  <b>{{ item.position }}. {{ phaseTypeLabel(item.phase.type) }}</b>
                  <small>{{ formatDateBr(item.startDate) }} → {{ formatDateBr(item.endDate) }} · {{ item.phase.duration_weeks }} sem · {{ loadAdjustmentLabel(item.phase.load_adjustment_percent) }}</small>
                </div>
                <p
                  v-if="item.phase.notes"
                  class="phase-hint"
                >
                  {{ item.phase.notes }}
                </p>
                <div class="plan-phase-workouts">
                  <span v-if="!item.phase.workouts.length">Nenhum treino vinculado</span>
                  <span
                    v-for="workout in item.phase.workouts"
                    :key="workout.id"
                  >{{ workout.name }}</span>
                </div>
              </div>
            </li>
          </ul>
        </article>
      </section>
    </main>
  </div>
</template>
