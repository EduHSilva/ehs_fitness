import { hasPortion, portionAmountLabel } from '~/features/diet/portions'
import type { Meal, MealFoodResponse } from '~/features/diet/types'
import type { ShoppingItem, ShoppingPeriod } from './types'

export const SHOPPING_PERIODS: { value: ShoppingPeriod, label: string, hint: string, days: number }[] = [
  { value: 'week', label: 'Semanal', hint: '7 dias', days: 7 },
  { value: 'month', label: 'Mensal', hint: '30 dias', days: 30 }
]

export function shoppingPeriodDays(period: ShoppingPeriod) {
  return SHOPPING_PERIODS.find(option => option.value === period)?.days ?? 7
}

function foodId(food: MealFoodResponse) {
  return food.food_id ?? food.tag_id ?? 0
}

function foodName(food: MealFoodResponse) {
  return food.food_name || food.food?.name || food.name || 'Alimento'
}

type AccumulatedFood = {
  foodId: number
  name: string
  gramsPerDay: number
  portionLabel?: string
  portionGrams?: number
}

// A dieta é um plano diário: a lista multiplica as quantidades pelos dias do período.
export function buildShoppingList(meals: Meal[], days: number): ShoppingItem[] {
  const daily = new Map<string, AccumulatedFood>()

  for (const meal of meals) {
    for (const food of meal.foods ?? []) {
      const quantity = Number(food.quantity) || 0
      if (quantity <= 0) continue

      const id = foodId(food)
      const name = foodName(food)
      const key = id ? `food:${id}` : `name:${name.toLocaleLowerCase('pt-BR')}`
      const current = daily.get(key) ?? {
        foodId: id,
        name,
        gramsPerDay: 0,
        portionLabel: hasPortion(food) ? food.portion_label : undefined,
        portionGrams: hasPortion(food) ? food.portion_grams : undefined
      }
      current.gramsPerDay += quantity
      daily.set(key, current)
    }
  }

  return [...daily.entries()]
    .map(([key, food]) => {
      const grams = Math.round(food.gramsPerDay * days * 10) / 10
      const portions = food.portionGrams && food.portionGrams > 0
        ? Math.ceil(grams / food.portionGrams)
        : undefined
      return {
        key,
        foodId: food.foodId,
        name: food.name,
        grams,
        portions,
        portionLabel: food.portionLabel,
        portionText: portions && food.portionLabel
          ? portionAmountLabel(portions, food.portionLabel)
          : ''
      }
    })
    .sort((a, b) => a.name.localeCompare(b.name, 'pt-BR', { sensitivity: 'base' }))
}

export function formatWeight(grams: number) {
  if (grams >= 1000) {
    return `${(grams / 1000).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} kg`
  }
  return `${Math.round(grams).toLocaleString('pt-BR')} g`
}
