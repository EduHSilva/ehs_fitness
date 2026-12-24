import { describe, expect, it } from 'vitest'
import { emptyFoodForm, foodFormFrom, parseFoodInput } from '~/features/diet/foods'

describe('formulário de alimentos próprios', () => {
  it('exige nome e normaliza espaços', () => {
    expect(parseFoodInput(emptyFoodForm())).toEqual({ error: 'Informe o nome do alimento.' })
    expect(parseFoodInput({ ...emptyFoodForm(), name: '   ' })).toEqual({ error: 'Informe o nome do alimento.' })
    expect(parseFoodInput({ ...emptyFoodForm(), name: 'a'.repeat(121) })).toEqual({
      error: 'O nome do alimento deve ter no máximo 120 caracteres.'
    })
  })

  it('preenche campos vazios com zero e aceita vírgula decimal', () => {
    expect(parseFoodInput({
      name: ' Panqueca proteica ',
      calories: '220,5',
      protein: '30',
      carbs: '',
      fat: '7,25',
      fiber: '2'
    })).toEqual({
      input: {
        name: 'Panqueca proteica',
        calories: 220.5,
        protein: 30,
        carbs: 0,
        fat: 7.25,
        fiber: 2
      }
    })
  })

  it('rejeita valores negativos, inválidos ou acima do limite', () => {
    const valid = { ...emptyFoodForm(), name: 'Teste', calories: '100' }
    for (const field of ['calories', 'protein', 'carbs', 'fat', 'fiber'] as const) {
      expect(parseFoodInput({ ...valid, [field]: '-1' }).error).toBe('Os valores nutricionais devem ser números entre 0 e 9999,99.')
      expect(parseFoodInput({ ...valid, [field]: 'abc' }).error).toBe('Os valores nutricionais devem ser números entre 0 e 9999,99.')
      expect(parseFoodInput({ ...valid, [field]: '10000' }).error).toBe('Os valores nutricionais devem ser números entre 0 e 9999,99.')
    }
  })

  it('arredonda para duas casas e converte o alimento para o formulário', () => {
    expect(parseFoodInput({ ...emptyFoodForm(), name: 'Teste', calories: '10.005', protein: '2.994' }).input).toMatchObject({
      calories: 10.01,
      protein: 2.99
    })
    expect(foodFormFrom({
      name: 'Arroz',
      calories: 128,
      protein: 2.5,
      carbs: 28.1,
      fat: 0.2,
      fiber: 1.6
    })).toEqual({
      name: 'Arroz',
      calories: '128',
      protein: '2.5',
      carbs: '28.1',
      fat: '0.2',
      fiber: '1.6'
    })
  })
})
