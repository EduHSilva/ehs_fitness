import { errorMessage } from '~/types/api'
import { bodyPartLabel } from './bodyParts'
import {
  appliedTechnique,
  biSetCandidatesIn,
  exerciseSummary,
  findBiSetPartnerId,
  isCardioExercise,
  movedExercise,
  pairedBiSet,
  techniqueFields,
  toFormExercise,
  toPayloadExercise,
  withoutExercise,
  withAddedExercise
} from './form'
import { isTechnique, normalizeTechniqueGroups, validateTechniques } from './techniques'
import { createExercise, createWorkout, deleteWorkout, fetchExerciseCatalog, fetchWorkouts, updateExercise, updateWorkout } from './workout.api'
import type { Exercise, ExerciseTechnique, Workout, WorkoutFormExercise } from './types'

export function useWorkouts(studentId: Ref<string>, canManage: Ref<boolean>) {
  const { request } = useFitnessApi()
  const workouts = ref<Workout[]>([])
  const catalog = ref<Exercise[]>([])
  const loading = ref(true)
  const saving = ref(false)
  const error = ref('')
  const actionError = ref('')
  const formError = ref('')
  const showForm = ref(false)
  const editingId = ref<number | null>(null)
  const expandedWorkoutId = ref<number | null>(null)
  const workoutName = ref('')
  const selectedExercises = ref<WorkoutFormExercise[]>([])
  const exerciseSearch = ref('')
  const selectedBodyPart = ref('')
  const pendingDelete = ref<Workout | null>(null)
  const deleting = ref(false)
  const showExerciseForm = ref(false)
  const editingExerciseId = ref<number | null>(null)
  const exerciseName = ref('')
  const exerciseBodyPart = ref('')
  const savingExercise = ref(false)
  const exerciseFormError = ref('')

  const readOnly = computed(() => !canManage.value)
  const bodyParts = computed(() => [...new Set(catalog.value.map(item => item.body_part?.trim()).filter((part): part is string => Boolean(part)))].sort((a, b) => bodyPartLabel(a).localeCompare(bodyPartLabel(b), 'pt-BR')))
  const filteredCatalog = computed(() => {
    const search = exerciseSearch.value.trim().toLocaleLowerCase('pt-BR')
    return catalog.value.filter(exercise => (!selectedBodyPart.value || exercise.body_part === selectedBodyPart.value) && `${exercise.name} ${bodyPartLabel(exercise.body_part)}`.toLocaleLowerCase('pt-BR').includes(search))
  })

  async function load() {
    loading.value = true
    error.value = ''
    try {
      workouts.value = (await fetchWorkouts(request, studentId.value || undefined)).data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Nao foi possivel carregar os treinos.')
    } finally {
      loading.value = false
    }
  }

  async function ensureCatalog() {
    if (catalog.value.length) return
    try {
      catalog.value = (await fetchExerciseCatalog(request)).data ?? []
    } catch {
      formError.value = 'Nao foi possivel carregar os exercicios.'
    }
  }

  async function openForm(workout?: Workout) {
    if (readOnly.value) return
    showForm.value = true
    editingId.value = workout?.id ?? null
    workoutName.value = workout?.name ?? ''
    selectedExercises.value = (workout?.exercises ?? []).map(toFormExercise)
    formError.value = ''
    exerciseSearch.value = ''
    selectedBodyPart.value = ''
    cancelExerciseForm()
    await ensureCatalog()
  }

  function openExerciseForm(exercise?: Exercise) {
    if (readOnly.value) return
    if (exercise && !exercise.custom) return
    showExerciseForm.value = true
    editingExerciseId.value = exercise?.id ?? null
    exerciseName.value = exercise?.name ?? ''
    exerciseBodyPart.value = exercise?.body_part ?? ''
    exerciseFormError.value = ''
  }

  function cancelExerciseForm() {
    showExerciseForm.value = false
    editingExerciseId.value = null
    exerciseName.value = ''
    exerciseBodyPart.value = ''
    exerciseFormError.value = ''
  }

  async function saveCustomExercise() {
    if (readOnly.value) return
    exerciseFormError.value = ''
    const name = exerciseName.value.trim()
    if (!name) return void (exerciseFormError.value = 'Informe o nome do exercício.')
    if (!exerciseBodyPart.value) return void (exerciseFormError.value = 'Selecione a parte do corpo.')
    savingExercise.value = true
    try {
      const input = { name, bodyPart: exerciseBodyPart.value }
      const saved = editingExerciseId.value
        ? (await updateExercise(request, editingExerciseId.value, input)).data
        : (await createExercise(request, input)).data
      if (!saved) throw new Error('Exercício não retornado pela API.')
      if (editingExerciseId.value) applyExerciseUpdate(saved)
      else {
        catalog.value = [...catalog.value, saved].sort((a, b) => a.name.localeCompare(b.name, 'pt-BR'))
        addExercise(saved)
      }
      selectedBodyPart.value = ''
      exerciseSearch.value = ''
      cancelExerciseForm()
    } catch (cause) {
      exerciseFormError.value = errorMessage(cause, editingExerciseId.value
        ? 'Não foi possível salvar o exercício.'
        : 'Não foi possível criar o exercício.')
    } finally {
      savingExercise.value = false
    }
  }

  function applyExerciseUpdate(exercise: Exercise) {
    catalog.value = catalog.value
      .map(item => item.id === exercise.id ? { ...item, ...exercise } : item)
      .sort((a, b) => a.name.localeCompare(b.name, 'pt-BR'))
    selectedExercises.value = selectedExercises.value.map((item) => {
      if (item.id !== exercise.id) return item
      const base = { ...item, name: exercise.name, body_part: exercise.body_part }
      if (isCardioExercise(exercise)) {
        return {
          ...base,
          ...techniqueFields({ ...exercise, technique: '' }),
          series: 1,
          repetitions: 0,
          load: undefined,
          duration_minutes: item.duration_minutes ?? 10
        }
      }
      if (isCardioExercise(item)) {
        return {
          ...base,
          series: 3,
          repetitions: 12,
          load: undefined,
          duration_minutes: undefined
        }
      }
      return base
    })
  }

  function addExercise(exercise: Exercise) {
    selectedExercises.value = withAddedExercise(selectedExercises.value, exercise)
  }

  function removeExercise(id: number) {
    selectedExercises.value = withoutExercise(selectedExercises.value, id)
  }

  function moveExercise(index: number, offset: number) {
    selectedExercises.value = movedExercise(selectedExercises.value, index, offset)
  }

  /** Aplica a técnica escolhida e desfaz o pareamento quando ela deixa de ser bi-set. */
  function applyTechnique(exerciseId: number, technique: ExerciseTechnique) {
    if (readOnly.value) return
    const next = isTechnique(technique) ? technique : ''
    selectedExercises.value = appliedTechnique(selectedExercises.value, exerciseId, next)
  }

  function applyTechniqueFromEvent(exerciseId: number, event: Event) {
    const value = (event.target as HTMLSelectElement | null)?.value ?? ''
    applyTechnique(exerciseId, isTechnique(value) ? value : '')
  }

  function biSetPartnerId(exerciseId: number): number | null {
    return findBiSetPartnerId(selectedExercises.value, exerciseId)
  }

  function biSetCandidates(exerciseId: number): WorkoutFormExercise[] {
    return biSetCandidatesIn(selectedExercises.value, exerciseId)
  }

  /** Pareia dois exercícios non-cardio do treino; o grupo é renumerado no salvamento. */
  function pairBiSet(exerciseId: number, partnerId: number) {
    if (readOnly.value || exerciseId === partnerId) return
    selectedExercises.value = pairedBiSet(selectedExercises.value, exerciseId, partnerId)
  }

  function pairBiSetFromEvent(exerciseId: number, event: Event) {
    const value = Number((event.target as HTMLSelectElement | null)?.value ?? 0)
    if (value > 0) pairBiSet(exerciseId, value)
    else applyTechnique(exerciseId, '')
  }

  function cancelForm() {
    showForm.value = false
    editingId.value = null
    workoutName.value = ''
    selectedExercises.value = []
    exerciseSearch.value = ''
    selectedBodyPart.value = ''
    formError.value = ''
    cancelExerciseForm()
  }

  async function save() {
    if (readOnly.value) return
    formError.value = ''
    if (!workoutName.value.trim()) return void (formError.value = 'Informe o nome do treino.')
    if (!selectedExercises.value.length) return void (formError.value = 'Adicione pelo menos um exercicio.')
    if (selectedExercises.value.some(item => isCardioExercise(item) && !(Number(item.duration_minutes) > 0))) {
      return void (formError.value = 'Informe a duracao dos exercicios de cardio.')
    }
    const techniqueError = validateTechniques(selectedExercises.value)
    if (techniqueError) return void (formError.value = techniqueError)
    saving.value = true
    try {
      const input = {
        name: workoutName.value.trim(),
        exercises: normalizeTechniqueGroups(selectedExercises.value).map(toPayloadExercise),
        studentId: studentId.value || undefined
      }
      if (editingId.value) await updateWorkout(request, editingId.value, input)
      else await createWorkout(request, input)
      cancelForm()
      await load()
    } catch (cause) {
      formError.value = errorMessage(cause, 'Nao foi possivel salvar o treino.')
    } finally {
      saving.value = false
    }
  }

  function requestDelete(workout: Workout) {
    if (readOnly.value) return
    actionError.value = ''
    pendingDelete.value = workout
  }

  function cancelDelete() {
    pendingDelete.value = null
  }

  async function confirmDelete() {
    const workout = pendingDelete.value
    if (!workout || deleting.value || readOnly.value) return
    deleting.value = true
    actionError.value = ''
    try {
      await deleteWorkout(request, workout.id, studentId.value || undefined)
      pendingDelete.value = null
      await load()
    } catch (cause) {
      actionError.value = errorMessage(cause, 'Nao foi possivel excluir o treino.')
    } finally {
      deleting.value = false
    }
  }

  function exerciseDetail(exercise: Exercise) {
    return exerciseSummary(exercise)
  }

  return {
    workouts,
    catalog,
    loading,
    saving,
    error,
    actionError,
    formError,
    showForm,
    editingId,
    expandedWorkoutId,
    workoutName,
    selectedExercises,
    exerciseSearch,
    selectedBodyPart,
    pendingDelete,
    deleting,
    showExerciseForm,
    editingExerciseId,
    exerciseName,
    exerciseBodyPart,
    savingExercise,
    exerciseFormError,
    readOnly,
    bodyParts,
    filteredCatalog,
    load,
    openForm,
    openExerciseForm,
    cancelExerciseForm,
    saveCustomExercise,
    addExercise,
    removeExercise,
    moveExercise,
    applyTechnique,
    applyTechniqueFromEvent,
    biSetPartnerId,
    biSetCandidates,
    pairBiSet,
    pairBiSetFromEvent,
    cancelForm,
    save,
    requestDelete,
    cancelDelete,
    confirmDelete,
    exerciseDetail,
    isCardioExercise
  }
}
