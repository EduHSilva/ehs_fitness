import type { MealFoodResponse } from '~/features/diet/types'
import { techniqueSummary } from '~/features/workouts/techniques'
import type { Exercise, Workout, WorkoutWeekDay } from '~/features/workouts/types'
import { WEEK_DAYS, dayLabel } from '~/features/workouts/week'

export type ExportWeekRow = {
  day: number
  label: string
  workoutName: string
}

export function isCardioExercise(exercise: Pick<Exercise, 'body_part' | 'duration_seconds'>) {
  return exercise.body_part?.trim().toLocaleLowerCase('pt-BR') === 'cardio' || (exercise.duration_seconds ?? 0) > 0
}

/** Resumo da prescrição exibido na exportação (uma linha por exercício). */
export function exerciseMetrics(exercise: Exercise): string[] {
  if (isCardioExercise(exercise)) {
    return [
      `${Math.round((exercise.duration_seconds ?? 0) / 60)} min`,
      exercise.rest_seconds ? `${exercise.rest_seconds}s de descanso` : ''
    ].filter(Boolean)
  }

  return [
    exercise.series ? `${exercise.series} séries` : '',
    exercise.repetitions ? `${exercise.repetitions} repetições` : '',
    exercise.load ? `${exercise.load} kg` : '',
    exercise.rest_seconds ? `${exercise.rest_seconds}s de descanso` : '',
    techniqueSummary(exercise)
  ].filter(Boolean)
}

export function mealFoodName(food: MealFoodResponse): string {
  return food.food_name || food.food?.name || food.name || 'Alimento'
}

export function weekPlanRows(week: WorkoutWeekDay[], workouts: Workout[]): ExportWeekRow[] {
  const byId = new Map(workouts.map(workout => [workout.id, workout]))
  return WEEK_DAYS.map(({ day, label }) => {
    const entry = week.find(item => item.dayOfWeek === day)
    const workoutId = entry?.workoutId ?? null
    const workout = workoutId ? byId.get(workoutId) : null
    return {
      day,
      label,
      workoutName: workout?.name || entry?.name || 'Descanso'
    }
  })
}

export function workoutScheduleLabel(workout: Pick<Workout, 'dayOfWeek'>): string {
  return workout.dayOfWeek && workout.dayOfWeek >= 1 && workout.dayOfWeek <= 7
    ? dayLabel(workout.dayOfWeek)
    : 'Sem dia fixo'
}
