export type ExerciseTechnique = '' | 'drop_set' | 'rest_pause' | 'bi_set'

export type Exercise = {
  id: number
  name: string
  series?: number
  repetitions?: number
  load?: number
  rest_seconds?: number
  duration_seconds?: number
  notes?: string
  body_part?: string
  custom?: boolean
  /** Técnica avançada prescrita neste exercício do treino (vazio = séries normais). */
  technique?: ExerciseTechnique
  technique_sets?: number
  drop_percent?: number
  rest_pause_seconds?: number
  rest_pause_reps?: number
  technique_group?: number
}

export type Workout = {
  id: number
  name: string
  dayOfWeek?: number
  createAt?: string
  exercises?: Exercise[]
}

export type WorkoutExercise = Exercise & { series: number, repetitions: number, rest_seconds: number }

/** Exercício no formulário: cardio usa `duration_minutes` em vez de séries/repetições. */
export type WorkoutFormExercise = WorkoutExercise & { duration_minutes?: number }

export type WorkoutWeekDay = {
  dayOfWeek: number
  workoutId: number | null
  name?: string
}
