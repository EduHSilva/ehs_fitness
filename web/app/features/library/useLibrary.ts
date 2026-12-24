import { errorMessage } from '~/types/api'
import { searchFoods } from '~/features/diet/diet.api'
import { foodMacros, hasMacros, mealMacros } from '~/features/diet/macros'
import { portionHint, portionShortcuts } from '~/features/diet/portions'
import type { Food, MealFood } from '~/features/diet/types'
import { fetchStudents } from '~/features/students/student.api'
import type { StudentCard } from '~/features/students/types'
import { bodyPartLabel } from '~/features/workouts/bodyParts'
import {
  appliedTechnique,
  biSetCandidatesIn,
  findBiSetPartnerId,
  isCardioExercise,
  movedExercise,
  pairedBiSet,
  toFormExercise,
  toPayloadExercise,
  withoutExercise,
  withAddedExercise
} from '~/features/workouts/form'
import { isTechnique, normalizeTechniqueGroups, validateTechniques } from '~/features/workouts/techniques'
import { fetchExerciseCatalog } from '~/features/workouts/workout.api'
import type { Exercise, ExerciseTechnique, WorkoutFormExercise } from '~/features/workouts/types'
import {
  applyMealTemplate,
  applyWorkoutTemplate,
  createMealTemplate,
  createWorkoutTemplate,
  deleteMealTemplate,
  deleteWorkoutTemplate,
  fetchMealTemplates,
  fetchWorkoutTemplates,
  updateMealTemplate,
  updateWorkoutTemplate
} from './library.api'
import { libraryErrorMessage, templateExerciseToExercise, templateFoodsToMealFoods } from './library'
import type {
  LibraryApplyTarget,
  LibraryDeleteTarget,
  MealTemplate,
  WorkoutTemplate
} from './types'

export function useLibrary() {
  const { request } = useFitnessApi()
  const workoutTemplates = ref<WorkoutTemplate[]>([])
  const mealTemplates = ref<MealTemplate[]>([])
  const loadingWorkouts = ref(false)
  const loadingMeals = ref(false)
  const saving = ref(false)
  const deleting = ref(false)
  const applying = ref(false)
  const error = ref('')
  const actionError = ref('')
  const formError = ref('')
  const feedback = ref('')

  // --- Modelos de treino ---------------------------------------------------
  const catalog = ref<Exercise[]>([])
  const showWorkoutForm = ref(false)
  const editingWorkoutId = ref<number | null>(null)
  const workoutTemplateName = ref('')
  const workoutTemplateDay = ref<number | ''>('')
  const selectedExercises = ref<WorkoutFormExercise[]>([])
  const exerciseSearch = ref('')
  const selectedBodyPart = ref('')

  const bodyParts = computed(() => [...new Set(catalog.value.map(item => item.body_part?.trim()).filter((part): part is string => Boolean(part)))].sort((a, b) => bodyPartLabel(a).localeCompare(bodyPartLabel(b), 'pt-BR')))
  const filteredCatalog = computed(() => {
    const search = exerciseSearch.value.trim().toLocaleLowerCase('pt-BR')
    return catalog.value.filter(exercise => (!selectedBodyPart.value || exercise.body_part === selectedBodyPart.value) && `${exercise.name} ${bodyPartLabel(exercise.body_part)}`.toLocaleLowerCase('pt-BR').includes(search))
  })

  // --- Modelos de refeição -------------------------------------------------
  const showMealForm = ref(false)
  const editingMealId = ref<number | null>(null)
  const mealTemplateName = ref('')
  const mealTemplateHour = ref('')
  const foodQuery = ref('')
  const foods = ref<Food[]>([])
  const searching = ref(false)
  const selectedFoods = ref<MealFood[]>([])

  const selectedMealMacros = computed(() => mealMacros({
    id: 0,
    name: mealTemplateName.value,
    hour: mealTemplateHour.value,
    foods: selectedFoods.value
  }))

  // --- Exclusão ------------------------------------------------------------
  const pendingDelete = ref<LibraryDeleteTarget | null>(null)

  // --- Aplicar em aluno ----------------------------------------------------
  const pendingApply = ref<LibraryApplyTarget | null>(null)
  const applyStudents = ref<StudentCard[]>([])
  const applyStudentsLoading = ref(false)
  const applyStudentId = ref('')
  const applyName = ref('')
  const applyDay = ref<number | ''>('')
  const applyError = ref('')
  const applyStudentsAvailable = computed(() => applyStudents.value.filter(student => Boolean(student.student_id)))

  async function loadWorkoutTemplates() {
    loadingWorkouts.value = true
    error.value = ''
    try {
      workoutTemplates.value = (await fetchWorkoutTemplates(request)).data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível carregar seus modelos de treino.')
    } finally {
      loadingWorkouts.value = false
    }
  }

  async function loadMealTemplates() {
    loadingMeals.value = true
    error.value = ''
    try {
      mealTemplates.value = (await fetchMealTemplates(request)).data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível carregar seus modelos de refeição.')
    } finally {
      loadingMeals.value = false
    }
  }

  async function ensureCatalog() {
    if (catalog.value.length) return
    try {
      catalog.value = (await fetchExerciseCatalog(request)).data ?? []
    } catch (cause) {
      formError.value = errorMessage(cause, 'Não foi possível carregar os exercícios.')
    }
  }

  async function openWorkoutForm(template?: WorkoutTemplate) {
    actionError.value = ''
    feedback.value = ''
    formError.value = ''
    showWorkoutForm.value = true
    editingWorkoutId.value = template?.id ?? null
    workoutTemplateName.value = template?.name ?? ''
    workoutTemplateDay.value = template?.day_of_week ? template.day_of_week : ''
    selectedExercises.value = (template?.exercises ?? [])
      .map(templateExerciseToExercise)
      .map(toFormExercise)
    exerciseSearch.value = ''
    selectedBodyPart.value = ''
    await ensureCatalog()
  }

  function cancelWorkoutForm() {
    showWorkoutForm.value = false
    editingWorkoutId.value = null
    workoutTemplateName.value = ''
    workoutTemplateDay.value = ''
    selectedExercises.value = []
    exerciseSearch.value = ''
    selectedBodyPart.value = ''
    formError.value = ''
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

  function applyTechnique(exerciseId: number, technique: ExerciseTechnique) {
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

  function pairBiSet(exerciseId: number, partnerId: number) {
    if (exerciseId === partnerId) return
    selectedExercises.value = pairedBiSet(selectedExercises.value, exerciseId, partnerId)
  }

  function pairBiSetFromEvent(exerciseId: number, event: Event) {
    const value = Number((event.target as HTMLSelectElement | null)?.value ?? 0)
    if (value > 0) pairBiSet(exerciseId, value)
    else applyTechnique(exerciseId, '')
  }

  async function saveWorkoutTemplate() {
    if (saving.value) return
    formError.value = ''
    actionError.value = ''
    feedback.value = ''
    const name = workoutTemplateName.value.trim()
    if (!name) return void (formError.value = 'Informe o nome do modelo de treino.')
    if (!selectedExercises.value.length) return void (formError.value = 'Adicione pelo menos um exercício.')
    if (selectedExercises.value.some(item => isCardioExercise(item) && !(Number(item.duration_minutes) > 0))) {
      return void (formError.value = 'Informe a duração dos exercícios de cardio.')
    }
    const techniqueError = validateTechniques(selectedExercises.value)
    if (techniqueError) return void (formError.value = techniqueError)
    saving.value = true
    try {
      const input = {
        name,
        dayOfWeek: Number(workoutTemplateDay.value) || 0,
        exercises: normalizeTechniqueGroups(selectedExercises.value).map(toPayloadExercise)
      }
      if (editingWorkoutId.value) await updateWorkoutTemplate(request, editingWorkoutId.value, input)
      else await createWorkoutTemplate(request, input)
      const wasEditing = Boolean(editingWorkoutId.value)
      cancelWorkoutForm()
      await loadWorkoutTemplates()
      feedback.value = wasEditing ? 'Modelo de treino atualizado.' : 'Modelo de treino criado.'
    } catch (cause) {
      formError.value = libraryErrorMessage(cause, 'Não foi possível salvar o modelo de treino.', 'workout')
    } finally {
      saving.value = false
    }
  }

  async function findFoods(query: string) {
    searching.value = true
    try {
      foods.value = (await searchFoods(request, query)).data ?? []
    } catch {
      foods.value = []
    } finally {
      searching.value = false
    }
  }

  let searchTimer: ReturnType<typeof setTimeout>
  watch(foodQuery, (query) => {
    clearTimeout(searchTimer)
    if (query.trim().length < 2) {
      foods.value = []
      return
    }
    searchTimer = setTimeout(() => findFoods(query), 300)
  })

  function addFood(food: Food) {
    if (selectedFoods.value.some(item => item.food_id === food.id)) return
    selectedFoods.value.push({
      food_id: food.id,
      name: food.name,
      quantity: 100,
      observation: '',
      calories: food.calories,
      protein: food.protein,
      carbs: food.carbs,
      fat: food.fat,
      fiber: food.fiber,
      portion_label: food.portion_label,
      portion_grams: food.portion_grams
    })
    foodQuery.value = ''
    foods.value = []
  }

  function removeFood(id: number) {
    selectedFoods.value = selectedFoods.value.filter(item => item.food_id !== id)
  }

  function openMealForm(template?: MealTemplate) {
    actionError.value = ''
    feedback.value = ''
    formError.value = ''
    showMealForm.value = true
    editingMealId.value = template?.id ?? null
    mealTemplateName.value = template?.name ?? ''
    mealTemplateHour.value = template?.hour ?? ''
    selectedFoods.value = template ? templateFoodsToMealFoods(template) : []
    foodQuery.value = ''
    foods.value = []
  }

  function cancelMealForm() {
    showMealForm.value = false
    editingMealId.value = null
    mealTemplateName.value = ''
    mealTemplateHour.value = ''
    selectedFoods.value = []
    foodQuery.value = ''
    foods.value = []
    formError.value = ''
  }

  async function saveMealTemplate() {
    if (saving.value) return
    formError.value = ''
    actionError.value = ''
    feedback.value = ''
    const name = mealTemplateName.value.trim()
    if (!name) return void (formError.value = 'Informe o nome do modelo de refeição.')
    if (!mealTemplateHour.value) return void (formError.value = 'Informe o horário da refeição.')
    if (!selectedFoods.value.length) return void (formError.value = 'Adicione pelo menos um alimento.')
    if (selectedFoods.value.some(food => !(Number(food.quantity) > 0))) {
      return void (formError.value = 'Informe a quantidade de todos os alimentos.')
    }
    saving.value = true
    try {
      const input = { name, hour: mealTemplateHour.value, foods: selectedFoods.value }
      const wasEditing = Boolean(editingMealId.value)
      if (editingMealId.value) await updateMealTemplate(request, editingMealId.value, input)
      else await createMealTemplate(request, input)
      cancelMealForm()
      await loadMealTemplates()
      feedback.value = wasEditing ? 'Modelo de refeição atualizado.' : 'Modelo de refeição criado.'
    } catch (cause) {
      formError.value = libraryErrorMessage(cause, 'Não foi possível salvar o modelo de refeição.', 'meal')
    } finally {
      saving.value = false
    }
  }

  function requestDeleteWorkout(template: WorkoutTemplate) {
    actionError.value = ''
    pendingDelete.value = { kind: 'workout', id: template.id, name: template.name }
  }

  function requestDeleteMeal(template: MealTemplate) {
    actionError.value = ''
    pendingDelete.value = { kind: 'meal', id: template.id, name: template.name }
  }

  function cancelDelete() {
    pendingDelete.value = null
  }

  async function confirmDelete() {
    const target = pendingDelete.value
    if (!target || deleting.value) return
    deleting.value = true
    actionError.value = ''
    feedback.value = ''
    try {
      if (target.kind === 'workout') {
        await deleteWorkoutTemplate(request, target.id)
        pendingDelete.value = null
        await loadWorkoutTemplates()
        feedback.value = 'Modelo de treino excluído.'
      } else {
        await deleteMealTemplate(request, target.id)
        pendingDelete.value = null
        await loadMealTemplates()
        feedback.value = 'Modelo de refeição excluído.'
      }
    } catch (cause) {
      actionError.value = libraryErrorMessage(cause, 'Não foi possível excluir o modelo.', target.kind)
    } finally {
      deleting.value = false
    }
  }

  async function loadApplyStudents(kind: 'workout' | 'meal') {
    applyStudentsLoading.value = true
    applyError.value = ''
    try {
      const domain = kind === 'workout' ? 'PERSONAL' : 'NUTRITIONIST'
      const response = (await fetchStudents(request, domain)).data
      applyStudents.value = response?.students ?? []
    } catch (cause) {
      applyStudents.value = []
      applyError.value = errorMessage(cause, 'Não foi possível carregar seus alunos.')
    } finally {
      applyStudentsLoading.value = false
    }
  }

  async function openApply(kind: 'workout' | 'meal', template: WorkoutTemplate | MealTemplate) {
    actionError.value = ''
    feedback.value = ''
    applyError.value = ''
    pendingApply.value = {
      kind,
      id: template.id,
      name: template.name,
      dayOfWeek: 'day_of_week' in template ? template.day_of_week : undefined
    }
    applyStudentId.value = ''
    applyName.value = ''
    applyDay.value = ''
    applyStudents.value = []
    await loadApplyStudents(kind)
  }

  function cancelApply() {
    pendingApply.value = null
    applyError.value = ''
    applyStudents.value = []
    applyStudentId.value = ''
    applyName.value = ''
    applyDay.value = ''
  }

  async function confirmApply() {
    const target = pendingApply.value
    if (!target || applying.value) return
    applyError.value = ''
    const student = applyStudentsAvailable.value.find(item => item.student_id === applyStudentId.value)
    if (!student?.student_id) {
      applyError.value = 'Selecione o aluno que receberá o modelo.'
      return
    }
    applying.value = true
    try {
      if (target.kind === 'workout') {
        await applyWorkoutTemplate(request, target.id, {
          studentId: student.student_id,
          name: applyName.value.trim() || undefined,
          dayOfWeek: applyDay.value === '' ? undefined : Number(applyDay.value)
        })
      } else {
        await applyMealTemplate(request, target.id, { studentId: student.student_id })
      }
      const kindLabel = target.kind === 'workout' ? 'treino' : 'refeição'
      feedback.value = `Modelo "${target.name}" aplicado em ${student.name}. Um novo ${kindLabel} foi criado como cópia independente do modelo.`
      cancelApply()
    } catch (cause) {
      applyError.value = libraryErrorMessage(
        cause,
        'Não foi possível aplicar o modelo.',
        target.kind === 'workout' ? 'apply-workout' : 'apply-meal'
      )
    } finally {
      applying.value = false
    }
  }

  return {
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
    applyStudents,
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
  }
}
