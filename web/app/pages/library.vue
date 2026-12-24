<script setup lang="ts">
import { hasRole } from '~/composables/useSession'
import { bodyPartLabel } from '~/features/workouts/bodyParts'
import { TECHNIQUE_OPTIONS } from '~/features/workouts/techniques'
import { dayLabel } from '~/features/workouts/week'
import { useLibrary } from '~/features/library/useLibrary'
import {
  fitnessLimits,
  limitReached,
  templateUsageLabel
} from '~/features/plan/plan'
import { usePlan } from '~/features/plan/usePlan'

const { user } = useSession()
const { me, isPaid, load: loadPlan } = usePlan()

const canWorkoutTemplates = computed(() => hasRole(user.value, 'HEALTH_PERSONAL'))
const canMealTemplates = computed(() => hasRole(user.value, 'HEALTH_NUTRITIONIST'))
const canUseLibrary = computed(() => canWorkoutTemplates.value || canMealTemplates.value)

const activeTab = ref<'workout' | 'meal'>('workout')
watchEffect(() => {
  if (!canWorkoutTemplates.value && canMealTemplates.value) activeTab.value = 'meal'
  else if (canWorkoutTemplates.value && !canMealTemplates.value) activeTab.value = 'workout'
})

const {
  workoutTemplates,
  mealTemplates,
  loadingWorkouts,
  loadingMeals,
  saving,
  deleting,
  applying,
  error,
  actionError,
  formError,
  feedback,
  catalog,
  showWorkoutForm,
  editingWorkoutId,
  workoutTemplateName,
  workoutTemplateDay,
  selectedExercises,
  exerciseSearch,
  selectedBodyPart,
  bodyParts,
  filteredCatalog,
  showMealForm,
  editingMealId,
  mealTemplateName,
  mealTemplateHour,
  foodQuery,
  foods,
  searching,
  selectedFoods,
  selectedMealMacros,
  pendingDelete,
  pendingApply,
  applyStudentsLoading,
  applyStudentId,
  applyName,
  applyDay,
  applyError,
  applyStudentsAvailable,
  loadWorkoutTemplates,
  loadMealTemplates,
  openWorkoutForm,
  cancelWorkoutForm,
  addExercise,
  removeExercise,
  moveExercise,
  applyTechniqueFromEvent,
  biSetPartnerId,
  biSetCandidates,
  pairBiSetFromEvent,
  saveWorkoutTemplate,
  openMealForm,
  cancelMealForm,
  addFood,
  removeFood,
  saveMealTemplate,
  requestDeleteWorkout,
  requestDeleteMeal,
  cancelDelete,
  confirmDelete,
  openApply,
  cancelApply,
  confirmApply,
  isCardioExercise,
  hasMacros,
  foodMacros,
  portionHint,
  portionShortcuts
} = useLibrary()

const deleteOpen = computed({
  get: () => Boolean(pendingDelete.value),
  set: (open: boolean) => { if (!open) cancelDelete() }
})
const deleteDescription = computed(() => pendingDelete.value
  ? `Deseja excluir o modelo "${pendingDelete.value.name}"? Os treinos/refeições já aplicados nos alunos não são alterados.`
  : '')

const applyOpen = computed({
  get: () => Boolean(pendingApply.value),
  set: (open: boolean) => { if (!open && !applying.value) cancelApply() }
})
const applyTitle = computed(() => pendingApply.value?.kind === 'meal'
  ? 'Aplicar modelo de refeição'
  : 'Aplicar modelo de treino')
const applyDescription = computed(() => pendingApply.value
  ? `O modelo "${pendingApply.value.name}" será copiado para o aluno escolhido como um registro independente (edições futuras no modelo não alteram a cópia).`
  : '')

const activeUsage = computed(() => activeTab.value === 'workout'
  ? templateUsageLabel(me.value, 'workoutTemplates', workoutTemplates.value.length)
  : templateUsageLabel(me.value, 'mealTemplates', mealTemplates.value.length))
const activeLimit = computed(() => activeTab.value === 'workout'
  ? fitnessLimits(me.value).workoutTemplates
  : fitnessLimits(me.value).mealTemplates)
const activeCount = computed(() => activeTab.value === 'workout'
  ? workoutTemplates.value.length
  : mealTemplates.value.length)
const activeLimitReached = computed(() => limitReached(activeLimit.value, activeCount.value))
const activeLoading = computed(() => activeTab.value === 'workout' ? loadingWorkouts.value : loadingMeals.value)

async function refreshActive() {
  if (activeTab.value === 'workout') await loadWorkoutTemplates()
  else await loadMealTemplates()
}

async function openWorkoutTemplateForm(template?: Parameters<typeof openWorkoutForm>[0]) {
  await openWorkoutForm(template)
}

onMounted(async () => {
  await Promise.all([
    loadPlan(true),
    canWorkoutTemplates.value ? loadWorkoutTemplates() : Promise.resolve(),
    canMealTemplates.value ? loadMealTemplates() : Promise.resolve()
  ])
})

useSeoMeta({ title: 'Biblioteca de modelos' })
</script>

<template>
  <div class="app-shell">
    <UModal
      v-model:open="deleteOpen"
      title="Excluir modelo"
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
      v-model:open="applyOpen"
      :title="applyTitle"
      :description="applyDescription"
      :dismissible="!applying"
    >
      <div class="library-apply">
        <p
          v-if="applyStudentsLoading"
          class="skills-hint"
        >
          Carregando alunos...
        </p>
        <p
          v-else-if="applyError && !applyStudentsAvailable.length"
          class="form-error form-error-left"
          role="alert"
        >
          {{ applyError }}
        </p>
        <p
          v-else-if="!applyStudentsAvailable.length"
          class="notice-banner"
        >
          <UIcon name="i-lucide-users" />
          <span>
            Você ainda não tem alunos com vínculo ativo
            {{ pendingApply?.kind === 'meal' ? 'no acompanhamento nutricional' : 'no acompanhamento de treinos' }}.
            Envie um convite na página Alunos primeiro.
          </span>
        </p>
        <form
          v-else
          class="student-form"
          @submit.prevent="confirmApply"
        >
          <label>Aluno
            <select
              v-model="applyStudentId"
              :disabled="applying"
            >
              <option
                value=""
                disabled
              >
                Selecione o aluno
              </option>
              <option
                v-for="student in applyStudentsAvailable"
                :key="student.student_id"
                :value="student.student_id"
              >
                {{ student.name }}
              </option>
            </select>
          </label>
          <template v-if="pendingApply?.kind === 'workout'">
            <label>Nome do treino no aluno (opcional)
              <input
                v-model="applyName"
                maxlength="120"
                :placeholder="pendingApply?.name || 'Usar o nome do modelo'"
                :disabled="applying"
              >
            </label>
            <label>Dia da semana no aluno
              <select
                v-model="applyDay"
                :disabled="applying"
              >
                <option value="">
                  Manter o dia do modelo
                </option>
                <option :value="0">
                  Sem dia na agenda
                </option>
                <option
                  v-for="day in 7"
                  :key="day"
                  :value="day"
                >
                  {{ dayLabel(day) }}
                </option>
              </select>
            </label>
          </template>
          <p
            v-if="applyError"
            class="form-error form-error-left"
            role="alert"
          >
            {{ applyError }}
          </p>
          <div class="form-actions">
            <button
              type="button"
              class="secondary-button"
              :disabled="applying"
              @click="cancelApply"
            >
              Cancelar
            </button>
            <button
              type="submit"
              class="primary-button"
              :disabled="applying || !applyStudentId"
            >
              {{ applying ? 'Aplicando...' : 'Aplicar no aluno' }}
            </button>
          </div>
        </form>
      </div>
    </UModal>

    <AppSidebar active="library" />
    <main class="app-main module-page">
      <header class="app-topbar">
        <div>
          <p>ÁREA PROFISSIONAL</p>
          <h1>Biblioteca de modelos</h1>
        </div>
        <div class="topbar-actions">
          <NuxtLink
            to="/plan"
            class="secondary-button"
          >
            <UIcon name="i-lucide-credit-card" /> {{ isPaid ? 'Assinatura' : 'Plano' }}
          </NuxtLink>
          <button
            class="round-button"
            aria-label="Atualizar biblioteca"
            :disabled="activeLoading"
            @click="refreshActive"
          >
            <UIcon name="i-lucide-refresh-cw" />
          </button>
        </div>
      </header>

      <section
        v-if="!canUseLibrary"
        class="page-state"
      >
        <UIcon name="i-lucide-lock" />
        <h2>Área para contas profissionais</h2>
        <p>A biblioteca de modelos é exclusiva de personal trainers (modelos de treino) e nutricionistas (modelos de refeição).</p>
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
        <p
          v-if="error"
          class="form-error form-error-left"
          role="alert"
        >
          {{ error }}
        </p>

        <div
          v-if="canWorkoutTemplates && canMealTemplates"
          class="library-tabs"
          role="tablist"
          aria-label="Tipos de modelo"
        >
          <button
            type="button"
            role="tab"
            :aria-selected="activeTab === 'workout'"
            :class="{ active: activeTab === 'workout' }"
            @click="activeTab = 'workout'"
          >
            <UIcon name="i-lucide-dumbbell" /> Modelos de treino
          </button>
          <button
            type="button"
            role="tab"
            :aria-selected="activeTab === 'meal'"
            :class="{ active: activeTab === 'meal' }"
            @click="activeTab = 'meal'"
          >
            <UIcon name="i-lucide-utensils" /> Modelos de refeição
          </button>
        </div>

        <section class="library-usage">
          <div>
            <p class="eyebrow">
              <span /> seu limite
            </p>
            <p class="library-usage-count">
              {{ activeUsage }}
            </p>
            <p class="skills-hint">
              <template v-if="isPaid">
                Plano profissional ativo: alunos e biblioteca ilimitados.
              </template>
              <template v-else>
                No plano gratuito você salva até 5 modelos de treino e 5 de refeição. Aplicar um modelo em um aluno não consome o limite.
              </template>
            </p>
          </div>
          <NuxtLink
            v-if="!isPaid"
            to="/plan"
            class="secondary-button"
          >
            <UIcon name="i-lucide-sparkles" /> Ver plano
          </NuxtLink>
        </section>
        <p
          v-if="activeLimitReached && !isPaid"
          class="notice-banner library-limit-banner"
        >
          <UIcon name="i-lucide-lock" />
          <span>
            Limite de {{ activeTab === 'workout' ? 'modelos de treino' : 'modelos de refeição' }} do plano gratuito atingido.
            <NuxtLink to="/plan">Assine o plano profissional</NuxtLink> para criar modelos ilimitados.
          </span>
        </p>

        <template v-if="activeTab === 'workout' && canWorkoutTemplates">
          <section
            v-if="showWorkoutForm"
            class="registration-card"
          >
            <div class="registration-heading">
              <div>
                <p class="eyebrow">
                  <span /> {{ editingWorkoutId ? 'editando' : 'novo modelo' }}
                </p>
                <h2>{{ editingWorkoutId ? 'Editar modelo de treino' : 'Novo modelo de treino' }}</h2>
              </div>
              <button
                class="icon-text-button"
                @click="cancelWorkoutForm"
              >
                <UIcon name="i-lucide-x" /> Cancelar
              </button>
            </div>
            <label>Nome do modelo
              <input
                v-model="workoutTemplateName"
                placeholder="Ex.: Treino A - Full body"
                maxlength="120"
              >
            </label>
            <label>Dia da semana sugerido na agenda (opcional)
              <select v-model="workoutTemplateDay">
                <option value="">
                  Sem dia definido
                </option>
                <option
                  v-for="day in 7"
                  :key="day"
                  :value="day"
                >
                  {{ dayLabel(day) }}
                </option>
              </select>
            </label>
            <div class="catalog-grid">
              <div>
                <div class="catalog-heading">
                  <h3>Exercícios disponíveis</h3>
                  <div class="catalog-heading-meta">
                    <small>{{ filteredCatalog.length }} de {{ catalog.length }}</small>
                  </div>
                </div>
                <div class="exercise-filters">
                  <label>Pesquisar exercício
                    <div class="search-input">
                      <UIcon name="i-lucide-search" />
                      <input
                        v-model="exerciseSearch"
                        type="search"
                        placeholder="Nome ou parte do corpo"
                      >
                    </div>
                  </label>
                  <label>Parte do corpo
                    <select v-model="selectedBodyPart">
                      <option value="">
                        Todas as partes do corpo
                      </option>
                      <option
                        v-for="bodyPart in bodyParts"
                        :key="bodyPart"
                        :value="bodyPart"
                      >
                        {{ bodyPartLabel(bodyPart) }}
                      </option>
                    </select>
                  </label>
                </div>
                <div class="selection-list">
                  <div
                    v-for="exercise in filteredCatalog"
                    :key="exercise.id"
                    class="selection-item"
                  >
                    <button
                      type="button"
                      class="selection-add"
                      :disabled="selectedExercises.some(item => item.id === exercise.id)"
                      @click="addExercise(exercise)"
                    >
                      <span>
                        <b>{{ exercise.name }}</b>
                        <small>{{ bodyPartLabel(exercise.body_part) || 'Exercício' }}</small>
                      </span>
                      <UIcon name="i-lucide-plus" />
                    </button>
                  </div>
                  <p v-if="!catalog.length">
                    Carregando exercícios...
                  </p>
                  <p v-else-if="!filteredCatalog.length">
                    Nenhum exercício encontrado para os filtros selecionados.
                  </p>
                </div>
              </div>
              <div>
                <h3>Exercícios do modelo <small>({{ selectedExercises.length }})</small></h3>
                <div class="selected-list">
                  <p v-if="!selectedExercises.length">
                    Selecione os exercícios ao lado.
                  </p>
                  <article
                    v-for="(exercise, index) in selectedExercises"
                    :key="exercise.id"
                  >
                    <div class="selected-exercise-head">
                      <b>{{ exercise.name }}</b>
                      <div class="selected-exercise-actions">
                        <button
                          type="button"
                          class="move-exercise"
                          aria-label="Mover exercício para cima"
                          :disabled="index === 0"
                          @click="moveExercise(index, -1)"
                        >
                          <UIcon name="i-lucide-arrow-up" />
                        </button>
                        <button
                          type="button"
                          class="move-exercise"
                          aria-label="Mover exercício para baixo"
                          :disabled="index === selectedExercises.length - 1"
                          @click="moveExercise(index, 1)"
                        >
                          <UIcon name="i-lucide-arrow-down" />
                        </button>
                        <button
                          type="button"
                          class="remove-exercise"
                          aria-label="Remover exercício"
                          @click="removeExercise(exercise.id)"
                        >
                          <UIcon name="i-lucide-trash-2" />
                        </button>
                      </div>
                    </div>
                    <div
                      v-if="isCardioExercise(exercise)"
                      class="exercise-fields exercise-fields-cardio"
                    >
                      <label>Duração (min)
                        <input
                          v-model.number="exercise.duration_minutes"
                          type="number"
                          min="1"
                          max="600"
                        >
                      </label>
                      <label>Descanso (s)
                        <input
                          v-model.number="exercise.rest_seconds"
                          type="number"
                          min="0"
                          max="600"
                          step="5"
                        >
                      </label>
                    </div>
                    <div
                      v-else
                      class="exercise-fields"
                    >
                      <label>Séries
                        <input
                          v-model.number="exercise.series"
                          type="number"
                          min="1"
                          max="99"
                        >
                      </label>
                      <label>Repetições
                        <input
                          v-model.number="exercise.repetitions"
                          type="number"
                          min="1"
                          max="999"
                        >
                      </label>
                      <label>Carga (kg)
                        <input
                          v-model.number="exercise.load"
                          type="number"
                          min="0"
                          step="0.5"
                        >
                      </label>
                      <label>Descanso (s)
                        <input
                          v-model.number="exercise.rest_seconds"
                          type="number"
                          min="0"
                          max="600"
                          step="5"
                        >
                      </label>
                    </div>
                    <div
                      v-if="!isCardioExercise(exercise)"
                      class="exercise-fields exercise-fields-technique"
                    >
                      <label>Técnica avançada
                        <select
                          :value="exercise.technique ?? ''"
                          @change="applyTechniqueFromEvent(exercise.id, $event)"
                        >
                          <option
                            v-for="option in TECHNIQUE_OPTIONS"
                            :key="option.value"
                            :value="option.value"
                          >
                            {{ option.label }}
                          </option>
                        </select>
                      </label>
                      <template v-if="exercise.technique === 'bi_set'">
                        <label>Par do bi-set
                          <select
                            :value="biSetPartnerId(exercise.id) ?? ''"
                            @change="pairBiSetFromEvent(exercise.id, $event)"
                          >
                            <option value="">
                              Selecione o par
                            </option>
                            <option
                              v-for="partner in biSetCandidates(exercise.id)"
                              :key="partner.id"
                              :value="partner.id"
                            >
                              {{ partner.name }}
                            </option>
                          </select>
                        </label>
                      </template>
                      <label v-if="exercise.technique === 'drop_set'">Redução (%)
                        <input
                          v-model.number="exercise.drop_percent"
                          type="number"
                          min="1"
                          max="100"
                        >
                      </label>
                      <template v-if="exercise.technique === 'rest_pause'">
                        <label>Descanso (s)
                          <input
                            v-model.number="exercise.rest_pause_seconds"
                            type="number"
                            min="1"
                            max="600"
                          >
                        </label>
                        <label>Repetições extras
                          <input
                            v-model.number="exercise.rest_pause_reps"
                            type="number"
                            min="1"
                            max="999"
                          >
                        </label>
                      </template>
                      <label v-if="exercise.technique && exercise.technique !== 'bi_set'">Séries com técnica
                        <input
                          v-model.number="exercise.technique_sets"
                          type="number"
                          min="1"
                          max="99"
                        >
                      </label>
                    </div>
                    <small
                      v-if="exercise.technique && TECHNIQUE_OPTIONS.find(option => option.value === exercise.technique)?.description"
                      class="technique-hint"
                    >
                      {{ TECHNIQUE_OPTIONS.find(option => option.value === exercise.technique)?.description }}
                    </small>
                    <div class="exercise-notes-field">
                      <label>Observação do exercício
                        <input
                          v-model="exercise.notes"
                          maxlength="500"
                          placeholder="Ex.: controlar a descida e subir explosivo"
                        >
                      </label>
                    </div>
                  </article>
                </div>
              </div>
            </div>
            <p
              v-if="formError"
              class="form-error form-error-left"
              role="alert"
            >
              {{ formError }}
            </p>
            <div class="form-actions">
              <button
                type="button"
                class="secondary-button"
                :disabled="saving"
                @click="cancelWorkoutForm"
              >
                Cancelar
              </button>
              <button
                type="button"
                class="primary-button"
                :disabled="saving"
                @click="saveWorkoutTemplate"
              >
                {{ saving ? 'Salvando...' : (editingWorkoutId ? 'Salvar alterações' : 'Salvar modelo') }}
              </button>
            </div>
          </section>

          <div class="library-toolbar">
            <p class="skills-hint">
              Modelos ficam salvos na sua biblioteca e podem ser aplicados em qualquer aluno vinculado como uma cópia independente.
            </p>
            <button
              type="button"
              class="primary-button"
              :disabled="showWorkoutForm"
              @click="openWorkoutTemplateForm()"
            >
              <UIcon name="i-lucide-plus" /> Novo modelo de treino
            </button>
          </div>

          <div
            v-if="loadingWorkouts"
            class="page-state"
          >
            <UIcon
              name="i-lucide-loader-circle"
              class="spin"
            />
            <p>Carregando modelos de treino...</p>
          </div>
          <div
            v-else-if="!workoutTemplates.length"
            class="page-state"
          >
            <UIcon name="i-lucide-dumbbell" />
            <h2>Nenhum modelo de treino salvo</h2>
            <p>Crie um modelo na biblioteca ou salve um treino existente de um aluno como modelo na página Treinos.</p>
            <button
              type="button"
              class="primary-button"
              @click="openWorkoutTemplateForm()"
            >
              Criar modelo
            </button>
          </div>
          <section
            v-else
            class="workout-list"
          >
            <article
              v-for="template in workoutTemplates"
              :key="template.id"
              class="workout-list-card"
            >
              <div class="workout-card-head">
                <div class="workout-summary library-card-summary">
                  <span class="workout-list-icon"><UIcon name="i-lucide-dumbbell" /></span>
                  <span>
                    <h2>{{ template.name }}</h2>
                    <p>
                      {{ template.day_of_week && template.day_of_week >= 1 && template.day_of_week <= 7 ? dayLabel(template.day_of_week) : 'Sem dia na agenda' }}
                      · {{ template.exercises?.length ?? 0 }} exercício(s)
                    </p>
                  </span>
                </div>
                <div class="workout-card-actions">
                  <button
                    type="button"
                    aria-label="Aplicar em aluno"
                    title="Aplicar em aluno"
                    @click="openApply('workout', template)"
                  >
                    <UIcon name="i-lucide-user-check" />
                  </button>
                  <button
                    type="button"
                    aria-label="Editar modelo"
                    title="Editar modelo"
                    @click="openWorkoutTemplateForm(template)"
                  >
                    <UIcon name="i-lucide-pencil" />
                  </button>
                  <button
                    type="button"
                    aria-label="Excluir modelo"
                    title="Excluir modelo"
                    @click="requestDeleteWorkout(template)"
                  >
                    <UIcon name="i-lucide-trash-2" />
                  </button>
                </div>
              </div>
              <ul
                v-if="template.exercises?.length"
                class="exercise-list"
              >
                <li
                  v-for="exercise in template.exercises"
                  :key="`${template.id}-${exercise.position ?? exercise.id}`"
                >
                  <span class="exercise-name">{{ exercise.name }}</span>
                </li>
              </ul>
            </article>
          </section>
        </template>

        <template v-if="activeTab === 'meal' && canMealTemplates">
          <section
            v-if="showMealForm"
            class="registration-card"
          >
            <div class="registration-heading">
              <div>
                <p class="eyebrow">
                  <span /> {{ editingMealId ? 'editando' : 'novo modelo' }}
                </p>
                <h2>{{ editingMealId ? 'Editar modelo de refeição' : 'Novo modelo de refeição' }}</h2>
              </div>
              <button
                class="icon-text-button"
                @click="cancelMealForm"
              >
                <UIcon name="i-lucide-x" /> Cancelar
              </button>
            </div>
            <div class="form-two-columns">
              <label>Nome da refeição
                <input
                  v-model="mealTemplateName"
                  placeholder="Ex.: Café da manhã"
                  maxlength="120"
                >
              </label>
              <label>Horário
                <input
                  v-model="mealTemplateHour"
                  type="time"
                >
              </label>
            </div>
            <label>Buscar alimento
              <div class="search-input">
                <UIcon name="i-lucide-search" />
                <input
                  v-model="foodQuery"
                  placeholder="Digite ao menos 2 letras"
                >
              </div>
            </label>
            <div
              v-if="foodQuery.length >= 2"
              class="food-results"
            >
              <p v-if="searching">
                Buscando alimentos...
              </p>
              <button
                v-for="food in foods"
                :key="food.id"
                type="button"
                @click="addFood(food)"
              >
                <span>
                  <b>{{ food.name }}</b>
                  <small v-if="hasMacros(food)">{{ foodMacros(food, 100) }} (por 100 g)</small>
                  <small
                    v-if="portionHint(food)"
                    class="food-portion"
                  >{{ portionHint(food) }}</small>
                  <small
                    v-if="food.custom"
                    class="food-custom-badge"
                  >Meu alimento</small>
                </span>
                <UIcon name="i-lucide-plus" />
              </button>
              <p v-if="!searching && !foods.length">
                Nenhum alimento encontrado.
              </p>
            </div>
            <div class="selected-list food-list">
              <h3>Alimentos do modelo <small>({{ selectedFoods.length }})</small></h3>
              <p v-if="!selectedFoods.length">
                Busque e adicione os alimentos do modelo.
              </p>
              <article
                v-for="food in selectedFoods"
                :key="food.food_id"
              >
                <div>
                  <b>{{ food.name }}</b>
                  <button
                    type="button"
                    aria-label="Remover alimento"
                    @click="removeFood(food.food_id)"
                  >
                    <UIcon name="i-lucide-trash-2" />
                  </button>
                </div>
                <div class="food-fields">
                  <label>Quantidade (g)
                    <input
                      v-model.number="food.quantity"
                      type="number"
                      min="1"
                    >
                  </label>
                  <label>Observação
                    <input
                      v-model="food.observation"
                      placeholder="Ex.: cozido"
                    >
                  </label>
                </div>
                <div
                  v-if="portionShortcuts(food).length"
                  class="portion-shortcuts"
                >
                  <span>Porção:</span>
                  <button
                    v-for="shortcut in portionShortcuts(food)"
                    :key="shortcut.count"
                    type="button"
                    :class="{ active: food.quantity === shortcut.grams }"
                    @click="food.quantity = shortcut.grams"
                  >
                    {{ shortcut.label }}<small>{{ shortcut.grams }} g</small>
                  </button>
                </div>
                <p
                  v-if="hasMacros(food)"
                  class="nutrition-note"
                >
                  {{ foodMacros(food, food.quantity) }}
                </p>
              </article>
            </div>
            <p
              v-if="selectedMealMacros"
              class="meal-totals"
            >
              Total do modelo: {{ selectedMealMacros }}
            </p>
            <p
              v-if="formError"
              class="form-error form-error-left"
              role="alert"
            >
              {{ formError }}
            </p>
            <div class="form-actions">
              <button
                type="button"
                class="secondary-button"
                :disabled="saving"
                @click="cancelMealForm"
              >
                Cancelar
              </button>
              <button
                type="button"
                class="primary-button"
                :disabled="saving"
                @click="saveMealTemplate"
              >
                {{ saving ? 'Salvando...' : (editingMealId ? 'Salvar alterações' : 'Salvar modelo') }}
              </button>
            </div>
          </section>

          <div class="library-toolbar">
            <p class="skills-hint">
              Modelos ficam salvos na sua biblioteca e podem ser aplicados em qualquer aluno vinculado como uma cópia independente.
            </p>
            <button
              type="button"
              class="primary-button"
              :disabled="showMealForm"
              @click="openMealForm()"
            >
              <UIcon name="i-lucide-plus" /> Novo modelo de refeição
            </button>
          </div>

          <div
            v-if="loadingMeals"
            class="page-state"
          >
            <UIcon
              name="i-lucide-loader-circle"
              class="spin"
            />
            <p>Carregando modelos de refeição...</p>
          </div>
          <div
            v-else-if="!mealTemplates.length"
            class="page-state"
          >
            <UIcon name="i-lucide-utensils" />
            <h2>Nenhum modelo de refeição salvo</h2>
            <p>Crie um modelo de refeição na biblioteca e aplique nos seus alunos vinculados.</p>
            <button
              type="button"
              class="primary-button"
              @click="openMealForm()"
            >
              Criar modelo
            </button>
          </div>
          <section
            v-else
            class="meal-grid"
          >
            <article
              v-for="template in mealTemplates"
              :key="template.id"
              class="meal-card"
            >
              <div class="meal-card-icon">
                <UIcon name="i-lucide-salad" />
              </div>
              <div class="meal-card-heading">
                <span>{{ template.hour || 'Sem horário' }}</span>
                <h2>{{ template.name }}</h2>
                <p>{{ template.foods?.length ?? 0 }} item(ns)</p>
                <div class="record-actions library-meal-actions">
                  <button
                    type="button"
                    :aria-label="`Aplicar ${template.name} em aluno`"
                    title="Aplicar em aluno"
                    @click="openApply('meal', template)"
                  >
                    <UIcon name="i-lucide-user-check" />
                  </button>
                  <button
                    type="button"
                    :aria-label="`Editar ${template.name}`"
                    title="Editar modelo"
                    @click="openMealForm(template)"
                  >
                    <UIcon name="i-lucide-pencil" />
                  </button>
                  <button
                    type="button"
                    class="meal-card-delete"
                    :aria-label="`Excluir ${template.name}`"
                    title="Excluir modelo"
                    @click="requestDeleteMeal(template)"
                  >
                    <UIcon name="i-lucide-trash-2" />
                  </button>
                </div>
              </div>
              <ul v-if="template.foods?.length">
                <li
                  v-for="(food, index) in template.foods"
                  :key="`${template.id}-${food.food_id ?? index}`"
                >
                  <span>{{ food.food_name || 'Alimento' }}</span>
                  <small>{{ food.quantity ? `${food.quantity} g` : '' }} {{ food.observation || '' }}</small>
                </li>
              </ul>
            </article>
          </section>
        </template>
      </template>
    </main>
  </div>
</template>

<style scoped>
.library-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.library-tabs button {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 14px;
  border: 1px solid var(--color-border);
  border-radius: 999px;
  color: var(--color-muted);
  background: var(--color-surface);
  font-weight: 600;
  cursor: pointer;
}

.library-tabs button.active {
  border-color: var(--color-primary);
  color: var(--color-primary-strong);
  background: var(--color-primary-soft);
}

.library-tabs svg {
  width: 16px;
}

.library-usage {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 18px;
  margin-bottom: 16px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  background: var(--color-surface);
  box-shadow: var(--shadow-card);
}

.library-usage .eyebrow {
  margin-bottom: 5px;
}

.library-usage-count {
  margin: 0 0 4px;
  color: var(--color-text);
  font: 600 17px var(--font-heading);
}

.library-limit-banner a {
  color: var(--color-primary-strong);
  font-weight: 600;
  text-decoration: underline;
}

.library-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-bottom: 16px;
}

.library-toolbar .skills-hint {
  margin: 0;
}

.library-card-summary {
  cursor: default;
}

.library-apply {
  display: grid;
  gap: 12px;
}

.library-meal-actions {
  display: inline-flex;
  gap: 4px;
}

@media (max-width: 720px) {
  .library-usage,
  .library-toolbar {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
