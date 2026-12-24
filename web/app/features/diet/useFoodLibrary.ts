import { errorMessage } from '~/types/api'
import { createFood, deleteFood, fetchOwnFoods, updateFood } from './diet.api'
import { emptyFoodForm, foodFormFrom, parseFoodInput, type FoodForm } from './foods'
import type { Food } from './types'

export function useFoodLibrary() {
  const { request } = useFitnessApi()
  const foods = ref<Food[]>([])
  const open = ref(false)
  const loading = ref(false)
  const saving = ref(false)
  const error = ref('')
  const formError = ref('')
  const feedback = ref('')
  const editingId = ref<number | null>(null)
  const form = reactive<FoodForm>(emptyFoodForm())
  const pendingDelete = ref<Food | null>(null)
  const deleting = ref(false)

  async function load() {
    loading.value = true
    error.value = ''
    try {
      foods.value = (await fetchOwnFoods(request)).data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível carregar seus alimentos.')
    } finally {
      loading.value = false
    }
  }

  async function openLibrary() {
    open.value = true
    feedback.value = ''
    formError.value = ''
    cancelEdit()
    await load()
  }

  function closeLibrary() {
    if (saving.value || deleting.value) return
    open.value = false
    cancelEdit()
    feedback.value = ''
    error.value = ''
  }

  function cancelEdit() {
    editingId.value = null
    Object.assign(form, emptyFoodForm())
    formError.value = ''
  }

  function startEdit(food: Food) {
    editingId.value = food.id
    Object.assign(form, foodFormFrom({
      name: food.name,
      calories: food.calories ?? 0,
      protein: food.protein ?? 0,
      carbs: food.carbs ?? 0,
      fat: food.fat ?? 0,
      fiber: food.fiber ?? 0
    }))
    formError.value = ''
    feedback.value = ''
  }

  async function save() {
    if (saving.value) return
    formError.value = ''
    feedback.value = ''
    const parsed = parseFoodInput(form)
    if (!parsed.input) {
      formError.value = parsed.error ?? 'Dados inválidos.'
      return
    }
    saving.value = true
    try {
      const currentId = editingId.value
      if (currentId !== null) await updateFood(request, currentId, parsed.input)
      else await createFood(request, parsed.input)
      await load()
      cancelEdit()
      feedback.value = currentId !== null ? 'Alimento atualizado.' : 'Alimento cadastrado.'
    } catch (cause) {
      formError.value = errorMessage(cause, 'Não foi possível salvar o alimento.')
    } finally {
      saving.value = false
    }
  }

  function requestDelete(food: Food) {
    if (deleting.value) return
    error.value = ''
    feedback.value = ''
    pendingDelete.value = food
  }

  function cancelDelete() {
    if (deleting.value) return
    pendingDelete.value = null
  }

  async function confirmDelete() {
    const food = pendingDelete.value
    if (!food || deleting.value) return
    deleting.value = true
    error.value = ''
    try {
      await deleteFood(request, food.id)
      pendingDelete.value = null
      if (editingId.value === food.id) cancelEdit()
      await load()
      feedback.value = 'Alimento excluído.'
    } catch (cause) {
      pendingDelete.value = null
      error.value = errorMessage(cause, 'Não foi possível excluir o alimento.')
    } finally {
      deleting.value = false
    }
  }

  return {
    foods,
    open,
    loading,
    saving,
    error,
    formError,
    feedback,
    editingId,
    form,
    pendingDelete,
    deleting,
    load,
    openLibrary,
    closeLibrary,
    cancelEdit,
    startEdit,
    save,
    requestDelete,
    cancelDelete,
    confirmDelete
  }
}
