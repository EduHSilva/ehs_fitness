import { describe, expect, it } from 'vitest'
import {
  addDays,
  currentPhaseIndex,
  defaultPhase,
  formatDateBr,
  loadAdjustmentLabel,
  phaseTimeline,
  phaseTypeLabel,
  planEndDate,
  sumPhaseWeeks,
  todayIso,
  validatePlanDraft
} from '~/features/plans/periodization'
import type { PlanDraft, PlanPhaseDraft } from '~/features/plans/types'

function phase(overrides: Partial<PlanPhaseDraft> = {}): PlanPhaseDraft {
  return { ...defaultPhase('ADAPTATION'), ...overrides }
}

function draft(overrides: Partial<PlanDraft> = {}): PlanDraft {
  return {
    name: 'Hipertrofia 90 dias',
    start_date: '2026-12-15',
    duration_weeks: 13,
    phases: [
      phase({ type: 'ADAPTATION', duration_weeks: 4, load_adjustment_percent: 0 }),
      phase({ type: 'PROGRESSION', duration_weeks: 8, load_adjustment_percent: 10 }),
      phase({ type: 'DELOAD', duration_weeks: 1, load_adjustment_percent: -30 })
    ],
    ...overrides
  }
}

describe('periodização', () => {
  it('encadeia as fases a partir da data de início', () => {
    const timeline = phaseTimeline('2026-12-15', draft().phases)
    expect(timeline.map(item => [item.startDate, item.endDate])).toEqual([
      ['2026-12-15', '2027-01-11'],
      ['2027-01-12', '2027-03-08'],
      ['2027-03-09', '2027-03-15']
    ])
    expect(timeline.map(item => item.position)).toEqual([1, 2, 3])
  })

  it('calcula o fim do plano e a data local de hoje', () => {
    expect(planEndDate('2026-12-15', 13)).toBe('2027-03-15')
    expect(addDays('2026-12-31', 1)).toBe('2027-01-01')
    expect(addDays('2027-03-01', -1)).toBe('2027-02-28')
    expect(todayIso(new Date(2026, 11, 15, 10))).toBe('2026-12-15')
    expect(formatDateBr('2026-12-15')).toBe('15/12/2026')
  })

  it('situa a semana atual na fase correspondente', () => {
    const phases = draft().phases
    expect(currentPhaseIndex(phases, 0)).toBe(0)
    expect(currentPhaseIndex(phases, 1)).toBe(1)
    expect(currentPhaseIndex(phases, 4)).toBe(1)
    expect(currentPhaseIndex(phases, 5)).toBe(2)
    expect(currentPhaseIndex(phases, 13)).toBe(3)
    expect(currentPhaseIndex(phases, 14)).toBe(0)
    expect(sumPhaseWeeks(phases)).toBe(13)
  })

  it('rotula fases, status e ajuste de carga', () => {
    expect(phaseTypeLabel('PROGRESSION')).toBe('Progressão')
    expect(loadAdjustmentLabel(0)).toBe('Carga base')
    expect(loadAdjustmentLabel(10)).toBe('+10% de carga')
    expect(loadAdjustmentLabel(-30)).toBe('-30% de carga')
  })
})

describe('validação do plano', () => {
  it('aceita o encadeamento completo', () => {
    expect(validatePlanDraft(draft())).toBe('')
  })

  it('exige nome, início e ao menos uma fase', () => {
    expect(validatePlanDraft(draft({ name: '  ' }))).toBe('Informe o nome do plano.')
    expect(validatePlanDraft(draft({ start_date: '15/12/2026' }))).toBe('Informe a data de início.')
    expect(validatePlanDraft(draft({ start_date: '2026-02-30' }))).toBe('Informe a data de início.')
    expect(validatePlanDraft(draft({ phases: [] }))).toBe('Adicione pelo menos uma fase.')
  })

  it('exige que a soma das fases bata com a duração', () => {
    const invalid = draft({ duration_weeks: 12 })
    expect(validatePlanDraft(invalid)).toBe('A soma das fases (13 semanas) deve ser igual à duração (12 semanas).')
  })

  it('limita a duração do plano e das fases', () => {
    const invalid = draft({ duration_weeks: 0 })
    expect(validatePlanDraft(invalid)).toContain('entre 1 e 104 semanas')
    const huge = draft({ phases: [phase({ duration_weeks: 60 })], duration_weeks: 60 })
    expect(validatePlanDraft(huge)).toContain('Fase 1 (Adaptação)')
  })

  it('respeita o ajuste de carga por tipo de fase', () => {
    const deloadPositive = draft()
    const deload = deloadPositive.phases[2]
    expect(deload).toBeDefined()
    if (deload) deload.load_adjustment_percent = 5
    expect(validatePlanDraft(deloadPositive)).toContain('o deload precisa de ajuste de carga negativo')

    const progressionNegative = draft()
    const progression = progressionNegative.phases[1]
    if (progression) progression.load_adjustment_percent = -10
    expect(validatePlanDraft(progressionNegative)).toContain('só o deload reduz a carga')

    const outOfRange = draft()
    const adaptation = outOfRange.phases[0]
    if (adaptation) adaptation.load_adjustment_percent = 60
    expect(validatePlanDraft(outOfRange)).toContain('ajuste de carga deve ficar entre')
  })
})
