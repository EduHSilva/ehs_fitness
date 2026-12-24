import type { ExerciseTechnique } from '~/features/workouts/types'

export type WorkoutTemplateExercise = {
  id: number
  exercise_id?: number
  name: string
  body_part?: string
  target?: string
  instructions?: string
  load?: number
  series?: number
  rest_seconds?: number
  repetitions?: number
  duration_seconds?: number
  image_url?: string
  notes?: string
  position?: number
  custom?: boolean
  technique?: ExerciseTechnique | string
  technique_sets?: number
  drop_percent?: number
  rest_pause_seconds?: number
  rest_pause_reps?: number
  technique_group?: number
}

export type WorkoutTemplate = {
  id: number
  createAt?: string
  updateAt?: string
  name: string
  author_id?: string
  day_of_week?: number
  exercises: WorkoutTemplateExercise[]
}

export type MealTemplateFood = {
  tag_id?: number
  food_id?: number
  food_name?: string
  quantity?: number
  observation?: string
  calories?: number
  protein?: number
  carbs?: number
  fat?: number
  fiber?: number
  portion_label?: string
  portion_grams?: number
  position?: number
}

export type MealTemplate = {
  id: number
  createAt?: string
  updateAt?: string
  name: string
  hour: string
  author_id?: string
  foods: MealTemplateFood[]
}

export type LibraryDeleteTarget = {
  kind: 'workout' | 'meal'
  id: number
  name: string
}

export type LibraryApplyTarget = {
  kind: 'workout' | 'meal'
  id: number
  name: string
  dayOfWeek?: number
}
