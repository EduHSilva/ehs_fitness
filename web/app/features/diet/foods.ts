import type { FoodInput } from './types'

export type FoodForm = {
  name: string
  calories: string
  protein: string
  carbs: string
  fat: string
  fiber: string
}

export function emptyFoodForm(): FoodForm {
  return { name: '', calories: '', protein: '', carbs: '', fat: '', fiber: '' }
}

export function foodFormFrom(food: FoodInput): FoodForm {
  return {
    name: food.name,
    calories: String(food.calories),
    protein: String(food.protein),
    carbs: String(food.carbs),
    fat: String(food.fat),
    fiber: String(food.fiber)
  }
}

function parseMacro(raw: string) {
  const normalized = raw.trim().replace(',', '.')
  if (!normalized) return 0
  const value = Number(normalized)
  if (!Number.isFinite(value) || value < 0 || value > 9999.99) return null
  return Math.round(value * 100) / 100
}

export function parseFoodInput(form: FoodForm): { input?: FoodInput, error?: string } {
  const name = form.name.trim()
  if (!name) return { error: 'Informe o nome do alimento.' }
  if (name.length > 120) return { error: 'O nome do alimento deve ter no máximo 120 caracteres.' }

  const calories = parseMacro(form.calories)
  const protein = parseMacro(form.protein)
  const carbs = parseMacro(form.carbs)
  const fat = parseMacro(form.fat)
  const fiber = parseMacro(form.fiber)
  if (calories === null || protein === null || carbs === null || fat === null || fiber === null) {
    return { error: 'Os valores nutricionais devem ser números entre 0 e 9999,99.' }
  }
  return { input: { name, calories, protein, carbs, fat, fiber } }
}
