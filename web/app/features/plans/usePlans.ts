import { errorMessage } from '~/types/api'
import { fetchWorkouts } from '~/features/workouts/workout.api'
import type { Workout } from '~/features/workouts/types'
import { activatePlan, createPlan, deletePlan, fetchPlans, updatePlan } from './plans.api'
import {
  defaultPhase,
  phaseTimeline,
  planDays,
  planEndDate,
  sumPhaseWeeks,
  todayIso,
  validatePlanDraft
} from './periodization'
import type { Plan, PlanDraft, PlanPhase, PlanPhaseDraft, PlanPhaseType, PlanPayload } from './types'

function toPhaseDraft(phase: PlanPhase): PlanPhaseDraft {
  return {
    type: phase.type,
    duration_weeks: phase.duration_weeks,
    load_adjustment_percent: phase.load_adjustment_percent,
    notes: phase.notes ?? '',
    workouts: [...(phase.workouts ?? [])]
  }
}

/** Estado, validação e casos de uso da tela de planos de treino. */
export function usePlans(studentId: Ref<string>, canManage: Ref<boolean>) {
  const { request } = useFitnessApi()
  const plans = ref<Plan[]>([])
  const workouts = ref<Workout[]>([])
  const loading = ref(true)
  const saving = ref(false)
  const error = ref('')
  const actionError = ref('')
  const formError = ref('')
  const showForm = ref(false)
  const editingId = ref<number | null>(null)
  const name = ref('')
  const startDate = ref(todayIso())
  const durationWeeks = ref(13)
  const phases = ref<PlanPhaseDraft[]>([])
  const pendingDelete = ref<Plan | null>(null)
  const pendingActivate = ref<Plan | null>(null)
  const deleting = ref(false)
  const activating = ref(false)

  const readOnly = computed(() => !canManage.value)
  const phaseWeeks = computed(() => sumPhaseWeeks(phases.value))
  const draftDays = computed(() => planDays(Number(durationWeeks.value)))
  const durationMismatch = computed(() => showForm.value && phaseWeeks.value !== Number(durationWeeks.value))
  const currentTimeline = computed(() => phaseTimeline(startDate.value, phases.value))
  const draft = computed<PlanDraft>(() => ({
    name: name.value,
    start_date: startDate.value,
    duration_weeks: Number(durationWeeks.value),
    phases: phases.value
  }))

  /** Fases com as datas derivadas, para a linha do tempo da lista. */
  function timelineOf(plan: Plan) {
    return phaseTimeline(plan.start_date, plan.phases ?? [])
  }

  function endDateOf(plan: Plan) {
    return plan.end_date || planEndDate(plan.start_date, plan.duration_weeks)
  }

  function totalDaysOf(plan: Plan) {
    return planDays(plan.duration_weeks)
  }

  async function load() {
    loading.value = true
    error.value = ''
    try {
      plans.value = (await fetchPlans(request, studentId.value || undefined)).data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível carregar os planos de treino.')
    } finally {
      loading.value = false
    }
  }

  async function ensureWorkouts() {
    if (workouts.value.length) return
    try {
      workouts.value = (await fetchWorkouts(request, studentId.value || undefined)).data ?? []
    } catch {
      formError.value = 'Não foi possível carregar os treinos para vincular às fases.'
    }
  }

  async function openForm(plan?: Plan) {
    if (readOnly.value) return
    showForm.value = true
    editingId.value = plan?.id ?? null
    name.value = plan?.name ?? ''
    startDate.value = plan?.start_date ?? todayIso()
    durationWeeks.value = plan?.duration_weeks ?? 13
    phases.value = (plan?.phases ?? []).map(toPhaseDraft)
    if (!plan) {
      phases.value = [defaultPhase('ADAPTATION'), defaultPhase('PROGRESSION'), defaultPhase('DELOAD')]
      durationWeeks.value = sumPhaseWeeks(phases.value)
    }
    formError.value = ''
    await ensureWorkouts()
  }

  function cancelForm() {
    showForm.value = false
    editingId.value = null
    name.value = ''
    startDate.value = todayIso()
    durationWeeks.value = 13
    phases.value = []
    formError.value = ''
  }

  function addPhase(type: PlanPhaseType = 'ADAPTATION') {
    if (readOnly.value || phases.value.length >= 12) return
    phases.value = [...phases.value, defaultPhase(type)]
  }

  function removePhase(index: number) {
    phases.value = phases.value.filter((_, position) => position !== index)
  }

  function movePhase(index: number, offset: number) {
    const target = index + offset
    if (index < 0 || target < 0 || target >= phases.value.length) return
    const next = [...phases.value]
    const moved = next[index]
    const displaced = next[target]
    if (!moved || !displaced) return
    next[index] = displaced
    next[target] = moved
    phases.value = next
  }

  /** Troca o tipo da fase e aplica o ajuste de carga típico do tipo. */
  function changePhaseType(index: number, type: PlanPhaseType) {
    phases.value = phases.value.map((phase, position) => {
      if (position !== index) return phase
      const template = defaultPhase(type)
      return { ...phase, type, load_adjustment_percent: template.load_adjustment_percent }
    })
  }

  function togglePhaseWorkout(index: number, workout: Workout) {
    phases.value = phases.value.map((phase, position) => {
      if (position !== index) return phase
      const linked = phase.workouts.some(item => item.id === workout.id)
      const next = linked
        ? phase.workouts.filter(item => item.id !== workout.id)
        : [...phase.workouts, { id: workout.id, name: workout.name, dayOfWeek: workout.dayOfWeek }]
      return { ...phase, workouts: next }
    })
  }

  function hasPhaseWorkout(index: number, workoutId: number) {
    return Boolean(phases.value[index]?.workouts.some(item => item.id === workoutId))
  }

  function syncDuration() {
    durationWeeks.value = phaseWeeks.value
  }

  function toPayload(): PlanPayload {
    return {
      name: name.value.trim(),
      start_date: startDate.value,
      duration_weeks: Number(durationWeeks.value),
      phases: phases.value.map(phase => ({
        type: phase.type,
        duration_weeks: Number(phase.duration_weeks),
        load_adjustment_percent: Number(phase.load_adjustment_percent),
        notes: phase.notes.trim(),
        workout_ids: phase.workouts.map(item => item.id)
      }))
    }
  }

  async function save() {
    if (readOnly.value) return
    formError.value = ''
    const validation = validatePlanDraft(draft.value)
    if (validation) return void (formError.value = validation)

    saving.value = true
    try {
      const payload = toPayload()
      const target = studentId.value || undefined
      if (editingId.value) await updatePlan(request, editingId.value, payload, target)
      else await createPlan(request, payload, target)
      cancelForm()
      await load()
    } catch (cause) {
      formError.value = errorMessage(cause, 'Não foi possível salvar o plano.')
    } finally {
      saving.value = false
    }
  }

  function requestDelete(plan: Plan) {
    if (readOnly.value) return
    actionError.value = ''
    pendingDelete.value = plan
  }

  function cancelDelete() {
    pendingDelete.value = null
  }

  async function confirmDelete() {
    const plan = pendingDelete.value
    if (!plan || deleting.value || readOnly.value) return
    deleting.value = true
    actionError.value = ''
    try {
      await deletePlan(request, plan.id, studentId.value || undefined)
      pendingDelete.value = null
      await load()
    } catch (cause) {
      actionError.value = errorMessage(cause, 'Não foi possível excluir o plano.')
    } finally {
      deleting.value = false
    }
  }

  function requestActivate(plan: Plan) {
    if (readOnly.value || plan.status === 'ACTIVE') return
    actionError.value = ''
    pendingActivate.value = plan
  }

  function cancelActivate() {
    pendingActivate.value = null
  }

  async function confirmActivate() {
    const plan = pendingActivate.value
    if (!plan || activating.value || readOnly.value) return
    activating.value = true
    actionError.value = ''
    try {
      await activatePlan(request, plan.id, studentId.value || undefined)
      pendingActivate.value = null
      await load()
    } catch (cause) {
      actionError.value = errorMessage(cause, 'Não foi possível ativar o plano.')
    } finally {
      activating.value = false
    }
  }

  return {
    plans,
    workouts,
    loading,
    saving,
    error,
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
  }
}
