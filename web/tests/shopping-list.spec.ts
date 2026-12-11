import { describe, expect, it } from 'vitest'
import type { Meal } from '~/features/diet/types'
import { buildShoppingList, formatWeight, shoppingPeriodDays } from '~/features/shopping/shopping'

function meal(foods: Meal['foods']): Meal {
  return { id: 1, name: 'Almoço', foods }
}

describe('buildShoppingList', () => {
  it('agrega alimentos repetidos e multiplica pelos dias do período', () => {
    const list = buildShoppingList([
      meal([
        { food_id: 1, food_name: 'Arroz', quantity: 100, portion_label: 'colher', portion_grams: 25 },
        { food_id: 2, food_name: 'Feijão', quantity: 80 }
      ]),
      meal([{ food_id: 1, food_name: 'Arroz', quantity: 50 }])
    ], 7)

    expect(list).toHaveLength(2)

    const rice = list.find(item => item.foodId === 1)
    expect(rice?.grams).toBe(1050)
    expect(rice?.portions).toBe(42)
    expect(rice?.portionText).toBe('42 colheres')

    const beans = list.find(item => item.foodId === 2)
    expect(beans?.grams).toBe(560)
    expect(beans?.portionText).toBe('')
  })

  it('ignora quantidades inválidas e ordena por nome', () => {
    const list = buildShoppingList([
      meal([
        { food_id: 3, food_name: 'Zucchini', quantity: 100 },
        { food_id: 4, food_name: 'Abacate', quantity: 0 },
        { food_id: 5, food_name: 'Banana', quantity: 120 }
      ])
    ], 30)

    expect(list.map(item => item.name)).toEqual(['Banana', 'Zucchini'])
  })

  it('usa tag_id quando food_id não vem na resposta', () => {
    const list = buildShoppingList([
      meal([{ tag_id: 9, name: 'Aveia', quantity: 40 }])
    ], 7)

    expect(list).toHaveLength(1)
    expect(list[0]?.foodId).toBe(9)
    expect(list[0]?.name).toBe('Aveia')
    expect(list[0]?.grams).toBe(280)
  })
})

describe('shoppingPeriodDays', () => {
  it('define 7 dias para o período semanal e 30 para o mensal', () => {
    expect(shoppingPeriodDays('week')).toBe(7)
    expect(shoppingPeriodDays('month')).toBe(30)
  })
})

describe('formatWeight', () => {
  it('usa gramas abaixo de 1 kg e quilos a partir de 1 kg', () => {
    expect(formatWeight(350)).toBe('350 g')
    expect(formatWeight(2500)).toBe('2,5 kg')
  })
})
