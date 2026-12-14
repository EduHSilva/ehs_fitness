import { dayTotal } from '~/features/diet/macros'
import { fetchMeals } from '~/features/diet/diet.api'
import { fetchPlans } from '~/features/plans/plans.api'
import { phaseTimeline } from '~/features/plans/periodization'
import type { Plan } from '~/features/plans/types'
import { fetchWorkouts, fetchWorkoutWeek } from '~/features/workouts/workout.api'
import type { Workout, WorkoutWeekDay } from '~/features/workouts/types'
import { errorMessage } from '~/types/api'
import type { Meal } from '~/features/diet/types'
import { weekPlanRows } from './export'

/** Dados completos do aluno para a página de exportação/impressão. */
export function usePlanExport(studentId: Ref<string>) {
  const { request } = useFitnessApi()
  const plans = ref<Plan[]>([])
  const workouts = ref<Workout[]>([])
  const meals = ref<Meal[]>([])
  const week = ref<WorkoutWeekDay[]>([])
  const loading = ref(true)
  const error = ref('')

  const approvedPlans = computed(() => [...plans.value].sort((a, b) => {
    const statusOrder: Record<string, number> = { ACTIVE: 0, DRAFT: 1, ENDED: 2 }
    const status = (statusOrder[a.status] ?? 3) - (statusOrder[b.status] ?? 3)
    if (status !== 0) return status
    return b.start_date.localeCompare(a.start_date)
  }))

  const activePlan = computed(() => approvedPlans.value.find(plan => plan.status === 'ACTIVE') ?? null)
  const weekRows = computed(() => weekPlanRows(week.value, workouts.value))
  const dayMacros = computed(() => dayTotal(meals.value))
  const dayHasMacros = computed(() => meals.value.some(meal =>
    (meal.foods ?? []).some(food => [food.calories, food.protein, food.carbs, food.fat]
      .some(value => typeof value === 'number' && value > 0))
  ))

  function timelineOf(plan: Plan) {
    return phaseTimeline(plan.start_date, plan.phases ?? [])
  }

  async function load() {
    loading.value = true
    error.value = ''
    try {
      const target = studentId.value || undefined
      const [plansResponse, workoutsResponse, mealsResponse, weekResponse] = await Promise.all([
        fetchPlans(request, target),
        fetchWorkouts(request, target),
        fetchMeals(request, target),
        fetchWorkoutWeek(request, target)
      ])
      plans.value = plansResponse.data ?? []
      workouts.value = workoutsResponse.data ?? []
      meals.value = mealsResponse.data ?? []
      week.value = weekResponse.data ?? []
    } catch (cause) {
      error.value = errorMessage(cause, 'Não foi possível carregar os dados para exportação.')
    } finally {
      loading.value = false
    }
  }

  return {
    plans,
    workouts,
    meals,
    week,
    activePlan,
    approvedPlans,
    weekRows,
    dayMacros,
    dayHasMacros,
    loading,
    error,
    timelineOf,
    load
  }
}
