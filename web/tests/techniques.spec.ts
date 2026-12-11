import { describe, expect, it } from 'vitest'
import { TECHNIQUE_DEFAULTS, normalizeTechniqueGroups, techniqueSummary, validateTechniques, withTechnique } from '~/features/workouts/techniques'
import type { WorkoutFormExercise } from '~/features/workouts/types'

function exercise(id: number, overrides: Partial<WorkoutFormExercise> = {}): WorkoutFormExercise {
  return {
    id,
    name: `Exercício ${id}`,
    series: 3,
    repetitions: 12,
    rest_seconds: 60,
    body_part: 'chest',
    technique: '',
    ...overrides
  }
}

describe('técnicas avançadas', () => {
  it('aplica os padrões de drop set e rest-pause', () => {
    const drop = withTechnique(exercise(1), 'drop_set')
    expect(drop.technique_sets).toBe(TECHNIQUE_DEFAULTS.drop_set.sets)
    expect(drop.drop_percent).toBe(TECHNIQUE_DEFAULTS.drop_set.percent)

    const restPause = withTechnique(exercise(2), 'rest_pause')
    expect(restPause.technique_sets).toBe(TECHNIQUE_DEFAULTS.rest_pause.sets)
    expect(restPause.rest_pause_seconds).toBe(TECHNIQUE_DEFAULTS.rest_pause.seconds)
    expect(restPause.rest_pause_reps).toBe(TECHNIQUE_DEFAULTS.rest_pause.reps)
  })

  it('limpa o pareamento ao trocar a técnica', () => {
    const paired = exercise(1, { technique: 'bi_set', technique_group: 2 })
    const changed = withTechnique(paired, 'drop_set')
    expect(changed.technique_group).toBe(0)
  })

  it('valida limites e cardio', () => {
    expect(validateTechniques([exercise(1, { technique: 'drop_set', technique_sets: 3, drop_percent: 20 })])).toBeNull()
    expect(validateTechniques([exercise(1, { technique: 'drop_set', technique_sets: 6, drop_percent: 20 })])).toContain('1 a 5')
    expect(validateTechniques([exercise(1, { technique: 'rest_pause', technique_sets: 2, rest_pause_seconds: 90, rest_pause_reps: 5 })])).toContain('5 e 60')
    expect(validateTechniques([exercise(1, { body_part: 'cardio', technique: 'drop_set' })])).toContain('Cardio')
  })

  it('exige exatamente dois exercícios por bi-set', () => {
    const single = exercise(1, { technique: 'bi_set', technique_group: 1 })
    expect(validateTechniques([single])).toContain('exatamente dois')

    const pair = [single, exercise(2, { technique: 'bi_set', technique_group: 1 })]
    expect(validateTechniques(pair)).toBeNull()
  })

  it('renumera os grupos em sequência', () => {
    const normalized = normalizeTechniqueGroups([
      exercise(1, { technique: 'bi_set', technique_group: 7 }),
      exercise(2, { technique: 'bi_set', technique_group: 7 }),
      exercise(3, { technique: 'drop_set', technique_sets: 3, drop_percent: 20 })
    ])
    expect(normalized[0]?.technique_group).toBe(1)
    expect(normalized[1]?.technique_group).toBe(1)
    expect(normalized[2]?.technique_group).toBe(0)
  })

  it('resume a prescrição na lista', () => {
    expect(techniqueSummary({ technique: 'drop_set', technique_sets: 2, drop_percent: 25 })).toContain('2 mini-séries')
    expect(techniqueSummary({ technique: 'rest_pause', technique_sets: 2, rest_pause_seconds: 15, rest_pause_reps: 4 })).toContain('+4 reps')
    expect(techniqueSummary({ technique: 'bi_set' })).toBe('Bi-set')
    expect(techniqueSummary({ technique: '' })).toBe('')
  })
})
