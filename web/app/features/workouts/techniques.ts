import type { ExerciseTechnique, WorkoutFormExercise } from './types'

export type TechniqueOption = {
  value: ExerciseTechnique
  label: string
  description: string
}

export const TECHNIQUE_OPTIONS: TechniqueOption[] = [
  { value: '', label: 'Nenhuma', description: 'Séries normais, sem técnica avançada.' },
  { value: 'drop_set', label: 'Drop set', description: 'Após a última série, reduza a carga e siga sem descanso longo.' },
  { value: 'rest_pause', label: 'Rest-pause', description: 'Após a série, descanse pouco e faça repetições extras.' },
  { value: 'bi_set', label: 'Bi-set', description: 'Alterne dois exercícios sem descanso e descanse ao completar o par.' }
]

export const TECHNIQUE_DEFAULTS = {
  drop_set: { sets: 3, percent: 20 },
  rest_pause: { sets: 2, seconds: 15, reps: 5 }
} as const

export function techniqueLabel(technique?: string): string {
  return TECHNIQUE_OPTIONS.find(option => option.value === technique)?.label ?? 'Nenhuma'
}

export function isTechnique(value: string): value is ExerciseTechnique {
  return TECHNIQUE_OPTIONS.some(option => option.value === value)
}

/** Aplica a técnica escolhida com os valores padrão e limpa o agrupamento antigo. */
export function withTechnique(exercise: WorkoutFormExercise, technique: ExerciseTechnique): WorkoutFormExercise {
  if (technique === 'drop_set') {
    return {
      ...exercise,
      technique,
      technique_sets: exercise.technique === 'drop_set' ? (exercise.technique_sets ?? TECHNIQUE_DEFAULTS.drop_set.sets) : TECHNIQUE_DEFAULTS.drop_set.sets,
      drop_percent: exercise.technique === 'drop_set' ? (exercise.drop_percent ?? TECHNIQUE_DEFAULTS.drop_set.percent) : TECHNIQUE_DEFAULTS.drop_set.percent,
      rest_pause_seconds: 0,
      rest_pause_reps: 0,
      technique_group: 0
    }
  }
  if (technique === 'rest_pause') {
    return {
      ...exercise,
      technique,
      technique_sets: exercise.technique === 'rest_pause' ? (exercise.technique_sets ?? TECHNIQUE_DEFAULTS.rest_pause.sets) : TECHNIQUE_DEFAULTS.rest_pause.sets,
      drop_percent: 0,
      rest_pause_seconds: exercise.technique === 'rest_pause' ? (exercise.rest_pause_seconds ?? TECHNIQUE_DEFAULTS.rest_pause.seconds) : TECHNIQUE_DEFAULTS.rest_pause.seconds,
      rest_pause_reps: exercise.technique === 'rest_pause' ? (exercise.rest_pause_reps ?? TECHNIQUE_DEFAULTS.rest_pause.reps) : TECHNIQUE_DEFAULTS.rest_pause.reps,
      technique_group: 0
    }
  }
  return {
    ...exercise,
    technique,
    technique_sets: 0,
    drop_percent: 0,
    rest_pause_seconds: 0,
    rest_pause_reps: 0,
    technique_group: 0
  }
}

/** Assinatura curta usada na lista/detalhe do treino. */
export function techniqueSummary(exercise: Pick<WorkoutFormExercise, 'technique' | 'technique_sets' | 'drop_percent' | 'rest_pause_seconds' | 'rest_pause_reps'>): string {
  switch (exercise.technique) {
    case 'drop_set':
      return `Drop set · ${exercise.technique_sets ?? TECHNIQUE_DEFAULTS.drop_set.sets} mini-séries · -${exercise.drop_percent ?? TECHNIQUE_DEFAULTS.drop_set.percent}%`
    case 'rest_pause':
      return `Rest-pause · ${exercise.technique_sets ?? TECHNIQUE_DEFAULTS.rest_pause.sets} mini-séries · ${exercise.rest_pause_seconds ?? TECHNIQUE_DEFAULTS.rest_pause.seconds}s · +${exercise.rest_pause_reps ?? TECHNIQUE_DEFAULTS.rest_pause.reps} reps`
    case 'bi_set':
      return 'Bi-set'
    default:
      return ''
  }
}

function inRange(value: number | undefined, min: number, max: number): boolean {
  return typeof value === 'number' && Number.isInteger(value) && value >= min && value <= max
}

/** Validação do exercício isolado; o pareamento do bi-set é verificado no treino todo. */
export function validateTechnique(exercise: WorkoutFormExercise): string | null {
  if (!exercise.technique) return null
  if (exercise.body_part?.trim().toLocaleLowerCase('pt-BR') === 'cardio') {
    return 'Cardio não recebe técnica avançada.'
  }
  if (exercise.technique === 'drop_set') {
    if (!inRange(exercise.technique_sets, 1, 5)) return 'O drop set aceita de 1 a 5 mini-séries.'
    if (!inRange(exercise.drop_percent, 5, 50)) return 'A redução do drop set deve ficar entre 5% e 50%.'
  }
  if (exercise.technique === 'rest_pause') {
    if (!inRange(exercise.technique_sets, 1, 5)) return 'O rest-pause aceita de 1 a 5 mini-séries.'
    if (!inRange(exercise.rest_pause_seconds, 5, 60)) return 'O descanso do rest-pause deve ficar entre 5 e 60 segundos.'
    if (!inRange(exercise.rest_pause_reps, 1, 30)) return 'As repetições extras do rest-pause devem ficar entre 1 e 30.'
  }
  if (exercise.technique === 'bi_set' && !exercise.technique_group) {
    return 'Escolha o par do bi-set.'
  }
  return null
}

/** Valida todas as técnicas e exige exatamente dois exercícios por grupo de bi-set. */
export function validateTechniques(exercises: WorkoutFormExercise[]): string | null {
  for (const exercise of exercises) {
    const error = validateTechnique(exercise)
    if (error) return error
  }

  const groups = new Map<number, number>()
  for (const exercise of exercises) {
    if (exercise.technique !== 'bi_set') continue
    const group = exercise.technique_group ?? 0
    groups.set(group, (groups.get(group) ?? 0) + 1)
  }
  for (const count of groups.values()) {
    if (count !== 2) return 'Cada bi-set precisa de exatamente dois exercícios.'
  }
  return null
}

/** Renumera os grupos de bi-set em sequência para o payload ficar estável. */
export function normalizeTechniqueGroups(exercises: WorkoutFormExercise[]): WorkoutFormExercise[] {
  const remap = new Map<number, number>()
  let next = 1
  return exercises.map((exercise) => {
    if (exercise.technique !== 'bi_set') {
      return { ...exercise, technique_group: 0 }
    }
    if (!exercise.technique_group) return exercise
    const current = exercise.technique_group
    if (!remap.has(current)) remap.set(current, next++)
    return { ...exercise, technique_group: remap.get(current) }
  })
}
