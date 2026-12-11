import { errorMessage } from '~/types/api'
import { fetchMeals } from '~/features/diet/diet.api'
import type { Meal } from '~/features/diet/types'
import { buildShoppingList, shoppingPeriodDays } from './shopping'
import type { ShoppingPeriod } from './types'

export function useShoppingList(studentId: Ref<string>) {
  const { request } = useFitnessApi()
  const meals = ref<Meal[]>([])
  const loading = ref(true)
  const error = ref('')
  const period = ref<ShoppingPeriod>('week')
  const checked = ref<string[]>([])

  const days = computed(() => shoppingPeriodDays(period.value))
  const items = computed(() => buildShoppingList(meals.value, days.value))
  const totalGrams = computed(() => items.value.reduce((sum, item) => sum + item.grams, 0))
  const checkedCount = computed(() => items.value.filter(item => checked.value.includes(item.key)).length)

  async function load() {
    loading.value = true
    error.value = ''
    try {
      meals.value = (await fetchMeals(request, studentId.value || undefined)).data ?? []
      checked.value = []
    } catch (cause) {
      error.value = errorMessage(cause, 'Nao foi possivel carregar a lista de compras.')
    } finally {
      loading.value = false
    }
  }

  function isChecked(key: string) {
    return checked.value.includes(key)
  }

  function toggle(key: string) {
    checked.value = isChecked(key)
      ? checked.value.filter(item => item !== key)
      : [...checked.value, key]
  }

  watch(period, () => {
    checked.value = []
  })

  return {
    meals,
    loading,
    error,
    period,
    days,
    items,
    totalGrams,
    checkedCount,
    load,
    isChecked,
    toggle
  }
}
