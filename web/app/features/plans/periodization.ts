import type { PlanDraft, PlanPhaseDraft, PlanPhaseType, PlanStatus } from './types'

/** Limites espelhados do backend (`fitness/schemas/plan`). */
export const MAX_PLAN_WEEKS = 104
export const MAX_PHASE_WEEKS = 52
export const MAX_PHASES = 12
export const MIN_LOAD_ADJUSTMENT = -60
export const MAX_LOAD_ADJUSTMENT = 50

export type PhaseTypeOption = {
  value: PlanPhaseType
  label: string
  hint: string
  defaultWeeks: number
  defaultLoad: number
}

/**
 * Fases sequenciais do macrocliclo: a adaptação abre o plano, a progressão
 * aumenta a carga e o deload fecha com uma semana leve.
 */
const PHASE_BY_TYPE: Record<PlanPhaseType, PhaseTypeOption> = {
  ADAPTATION: {
    value: 'ADAPTATION',
    label: 'Adaptação',
    hint: 'Técnica e consistência antes de subir a carga.',
    defaultWeeks: 4,
    defaultLoad: 0
  },
  PROGRESSION: {
    value: 'PROGRESSION',
    label: 'Progressão',
    hint: 'Aumento gradual de carga dentro da fase.',
    defaultWeeks: 6,
    defaultLoad: 10
  },
  DELOAD: {
    value: 'DELOAD',
    label: 'Deload',
    hint: 'Semana leve: reduza de 40% a 60% do volume ou da carga para recuperar.',
    defaultWeeks: 1,
    defaultLoad: -40
  }
}

export const PHASE_TYPE_OPTIONS: PhaseTypeOption[] = [
  PHASE_BY_TYPE.ADAPTATION,
  PHASE_BY_TYPE.PROGRESSION,
  PHASE_BY_TYPE.DELOAD
]

const STATUS_LABELS: Record<PlanStatus, string> = {
  DRAFT: 'Rascunho',
  ACTIVE: 'Ativo',
  ENDED: 'Encerrado'
}

export function phaseTypeLabel(type: PlanPhaseType): string {
  return PHASE_BY_TYPE[type]?.label ?? type
}

export function phaseTypeHint(type: PlanPhaseType): string {
  return PHASE_BY_TYPE[type]?.hint ?? ''
}

export function statusLabel(status: PlanStatus): string {
  return STATUS_LABELS[status] ?? status
}

/** Rótulo do ajuste de carga aplicado durante a fase. */
export function loadAdjustmentLabel(percent: number): string {
  if (!percent) return 'Carga base'
  const signal = percent > 0 ? '+' : ''
  return `${signal}${percent}% de carga`
}

export function defaultPhase(type: PlanPhaseType = 'ADAPTATION'): PlanPhaseDraft {
  const option = PHASE_BY_TYPE[type] ?? PHASE_BY_TYPE.ADAPTATION
  return {
    type: option.value,
    duration_weeks: option.defaultWeeks,
    load_adjustment_percent: option.defaultLoad,
    notes: '',
    workouts: []
  }
}

export function planDays(weeks: number): number {
  return Math.max(0, Number(weeks) || 0) * 7
}

export function sumPhaseWeeks(phases: PlanPhaseDraft[]): number {
  return phases.reduce((total, phase) => total + (Number(phase.duration_weeks) || 0), 0)
}

/** Posição (1..) da fase da semana atual; 0 quando não há fase correspondente. */
export function currentPhaseIndex(phases: PlanPhaseDraft[], currentWeek: number): number {
  if (currentWeek < 1) return 0
  let week = 0
  for (const [index, phase] of phases.entries()) {
    week += Number(phase.duration_weeks) || 0
    if (currentWeek <= week) return index + 1
  }
  return 0
}

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/

function isoParts(value: string): [number, number, number] | null {
  if (!ISO_DATE.test(value)) return null
  const [year, month, day] = value.split('-')
  if (!year || !month || !day) return null
  return [Number(year), Number(month), Number(day)]
}

/** Interpreta `YYYY-MM-DD` em UTC para não deslocar o dia pelo fuso local. */
export function parseIsoDate(value: string): Date | null {
  const parts = isoParts(value)
  if (!parts) return null
  const [year, month, day] = parts
  const date = new Date(Date.UTC(year, month - 1, day))
  if (date.getUTCFullYear() !== year || date.getUTCMonth() !== month - 1 || date.getUTCDate() !== day) {
    return null
  }
  return date
}

export function formatIsoDate(date: Date): string {
  const year = String(date.getUTCFullYear()).padStart(4, '0')
  const month = String(date.getUTCMonth() + 1).padStart(2, '0')
  const day = String(date.getUTCDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

export function addDays(value: string, days: number): string {
  const date = parseIsoDate(value)
  if (!date) return value
  return formatIsoDate(new Date(date.getTime() + days * 86400000))
}

/** Data local de hoje no formato da API. */
export function todayIso(now = new Date()): string {
  const year = String(now.getFullYear()).padStart(4, '0')
  const month = String(now.getMonth() + 1).padStart(2, '0')
  const day = String(now.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/** Último dia (inclusivo) do plano; vazio quando a data de início é inválida. */
export function planEndDate(startDate: string, weeks: number): string {
  if (!parseIsoDate(startDate)) return ''
  return addDays(startDate, planDays(weeks) - 1)
}

export function formatDateBr(value: string): string {
  const date = parseIsoDate(value)
  if (!date) return value
  const month = String(date.getUTCMonth() + 1).padStart(2, '0')
  return `${String(date.getUTCDate()).padStart(2, '0')}/${month}/${date.getUTCFullYear()}`
}

export type PhaseTimelineItem = {
  phase: PlanPhaseDraft
  position: number
  startDate: string
  endDate: string
}

/**
 * Encadeia as fases a partir da data de início: cada fase começa no dia
 * seguinte ao fim da anterior, como o backend calcula na resposta.
 */
export function phaseTimeline(startDate: string, phases: PlanPhaseDraft[]): PhaseTimelineItem[] {
  const timeline: PhaseTimelineItem[] = []
  const start = parseIsoDate(startDate)
  if (!start) return timeline

  let cursor = startDate
  phases.forEach((phase, index) => {
    const weeks = Number(phase.duration_weeks) || 0
    const endDate = weeks > 0 ? addDays(cursor, planDays(weeks) - 1) : cursor
    timeline.push({ phase, position: index + 1, startDate: cursor, endDate })
    cursor = addDays(endDate, 1)
  })
  return timeline
}

/** Validação local do formulário; o backend repete as mesmas regras com 400. */
export function validatePlanDraft(draft: PlanDraft): string {
  const name = draft.name.trim()
  if (!name) return 'Informe o nome do plano.'
  if (name.length > 120) return 'O nome do plano deve ter no máximo 120 caracteres.'
  if (!parseIsoDate(draft.start_date)) return 'Informe a data de início.'
  const weeks = Number(draft.duration_weeks)
  if (!Number.isInteger(weeks) || weeks < 1 || weeks > MAX_PLAN_WEEKS) {
    return `A duração deve ficar entre 1 e ${MAX_PLAN_WEEKS} semanas.`
  }
  if (!draft.phases.length) return 'Adicione pelo menos uma fase.'
  if (draft.phases.length > MAX_PHASES) return `Use no máximo ${MAX_PHASES} fases.`

  for (const [index, phase] of draft.phases.entries()) {
    const label = phaseTypeLabel(phase.type)
    const position = index + 1
    const phaseWeeks = Number(phase.duration_weeks)
    if (!Number.isInteger(phaseWeeks) || phaseWeeks < 1 || phaseWeeks > MAX_PHASE_WEEKS) {
      return `Fase ${position} (${label}): a duração deve ficar entre 1 e ${MAX_PHASE_WEEKS} semanas.`
    }
    const load = Number(phase.load_adjustment_percent)
    if (!Number.isFinite(load) || load < MIN_LOAD_ADJUSTMENT || load > MAX_LOAD_ADJUSTMENT) {
      return `Fase ${position} (${label}): o ajuste de carga deve ficar entre ${MIN_LOAD_ADJUSTMENT}% e +${MAX_LOAD_ADJUSTMENT}%.`
    }
    if (phase.type === 'DELOAD' && load >= 0) {
      return `Fase ${position} (${label}): o deload precisa de ajuste de carga negativo.`
    }
    if (phase.type !== 'DELOAD' && load < 0) {
      return `Fase ${position} (${label}): só o deload reduz a carga.`
    }
  }

  const total = sumPhaseWeeks(draft.phases)
  if (total !== weeks) {
    return `A soma das fases (${total} semanas) deve ser igual à duração (${weeks} semanas).`
  }
  return ''
}
