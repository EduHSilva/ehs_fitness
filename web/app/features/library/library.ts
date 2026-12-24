import { errorMessage } from '~/types/api'
import { isTechnique } from '~/features/workouts/techniques'
import type { Exercise } from '~/features/workouts/types'
import type { MealFood } from '~/features/diet/types'
import type { MealTemplate, MealTemplateFood, WorkoutTemplateExercise } from './types'

export type LibraryErrorContext = 'workout' | 'meal' | 'apply-workout' | 'apply-meal' | 'from-workout'

function errorStatus(error: unknown): number | null {
  const candidate = error as { statusCode?: number, status?: number, response?: { status?: number } } | null
  if (!candidate || typeof candidate !== 'object') return null
  const status = candidate.statusCode ?? candidate.status ?? candidate.response?.status
  return typeof status === 'number' ? status : null
}

function errorBodyMessage(error: unknown): string {
  const candidate = error as { data?: { message?: string }, response?: { _data?: { message?: string } } } | null
  const message = candidate?.data?.message ?? candidate?.response?._data?.message
  return typeof message === 'string' ? message.trim() : ''
}

/** Traduz os conflitos e erros específicos da biblioteca em mensagens amigáveis em pt-BR. */
export function libraryErrorMessage(error: unknown, fallback: string, context: LibraryErrorContext = 'workout'): string {
  const message = errorBodyMessage(error)
  const normalized = message.toLocaleLowerCase('pt-BR')
  const status = errorStatus(error)

  if (normalized === 'alreadyexists') {
    if (context === 'apply-workout') {
      return 'Este aluno já possui um treino com esse nome. Escolha outro nome para aplicar o modelo.'
    }
    if (context === 'apply-meal') {
      return 'Este aluno já possui uma refeição com esse nome. Renomeie ou exclua a refeição existente antes de aplicar o modelo.'
    }
    return 'Já existe um registro com esse nome.'
  }
  if (normalized.includes('dayofweek already has a workout')) {
    return 'Este aluno já possui um treino nesse dia da semana. Escolha outro dia ou aplique sem dia.'
  }
  if (normalized.includes('invalidexercise')) {
    return 'Um dos exercícios do modelo não está mais disponível no catálogo. Edite o modelo e ajuste os exercícios.'
  }
  if (normalized.includes('invalidfood')) {
    return 'Um dos alimentos do modelo não está mais disponível. Edite o modelo e escolha outro alimento.'
  }
  if (status === 404) {
    return 'Modelo não encontrado. Atualize a biblioteca e tente novamente.'
  }
  if (status === 402) {
    return message || fallback
  }
  return message || errorMessage(error, fallback)
}

/** Converte o exercício do modelo para o formato de catálogo usado no formulário de treino. */
export function templateExerciseToExercise(exercise: WorkoutTemplateExercise): Exercise {
  const id = exercise.exercise_id || exercise.id
  const technique = isTechnique(exercise.technique ?? '') ? exercise.technique as Exercise['technique'] : ''
  return {
    id,
    name: exercise.name || `Exercício ${id}`,
    body_part: exercise.body_part ?? '',
    load: exercise.load,
    series: exercise.series,
    repetitions: exercise.repetitions,
    rest_seconds: exercise.rest_seconds,
    duration_seconds: exercise.duration_seconds,
    notes: exercise.notes ?? '',
    custom: exercise.custom,
    technique,
    technique_sets: exercise.technique_sets ?? 0,
    drop_percent: exercise.drop_percent ?? 0,
    rest_pause_seconds: exercise.rest_pause_seconds ?? 0,
    rest_pause_reps: exercise.rest_pause_reps ?? 0,
    technique_group: exercise.technique_group ?? 0
  }
}

function foodId(food: MealTemplateFood): number {
  return food.food_id ?? food.tag_id ?? 0
}

export function templateFoodToMealFood(food: MealTemplateFood): MealFood | null {
  const id = foodId(food)
  if (!id) return null
  return {
    food_id: id,
    name: food.food_name || `Alimento ${id}`,
    quantity: Number(food.quantity) || 0,
    observation: food.observation ?? '',
    calories: food.calories,
    protein: food.protein,
    carbs: food.carbs,
    fat: food.fat,
    fiber: food.fiber,
    portion_label: food.portion_label,
    portion_grams: food.portion_grams
  }
}

export function templateFoodsToMealFoods(template: MealTemplate): MealFood[] {
  return (template.foods ?? [])
    .slice()
    .sort((a, b) => (a.position ?? 0) - (b.position ?? 0))
    .map(templateFoodToMealFood)
    .filter((food): food is MealFood => food !== null)
}
