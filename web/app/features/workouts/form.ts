import { bodyPartLabel } from './bodyParts'
import { techniqueSummary, withTechnique } from './techniques'
import type { Exercise, ExerciseTechnique, WorkoutExercise, WorkoutFormExercise } from './types'

export function isCardioExercise(exercise: Pick<Exercise, 'body_part'>) {
  return exercise.body_part?.trim().toLocaleLowerCase('pt-BR') === 'cardio'
}

export function techniqueFields(exercise: Exercise) {
  return {
    technique: (exercise.technique ?? '') as ExerciseTechnique,
    technique_sets: exercise.technique_sets ?? 0,
    drop_percent: exercise.drop_percent ?? 0,
    rest_pause_seconds: exercise.rest_pause_seconds ?? 0,
    rest_pause_reps: exercise.rest_pause_reps ?? 0,
    technique_group: exercise.technique_group ?? 0
  }
}

export function toFormExercise(exercise: Exercise): WorkoutFormExercise {
  if (isCardioExercise(exercise)) {
    return {
      ...exercise,
      ...techniqueFields({ ...exercise, technique: '' }),
      series: exercise.series ?? 1,
      repetitions: exercise.repetitions ?? 0,
      rest_seconds: exercise.rest_seconds ?? 0,
      duration_minutes: Math.max(1, Math.round((exercise.duration_seconds ?? 600) / 60))
    }
  }
  return {
    ...exercise,
    ...techniqueFields(exercise),
    series: exercise.series ?? 3,
    repetitions: exercise.repetitions ?? 12,
    rest_seconds: exercise.rest_seconds ?? 60
  }
}

export function toPayloadExercise(exercise: WorkoutFormExercise): WorkoutExercise {
  const { duration_minutes, ...base } = exercise
  if (!isCardioExercise(base)) return base
  return {
    ...base,
    series: 1,
    repetitions: 0,
    load: undefined,
    duration_seconds: Math.max(1, Math.round(Number(duration_minutes) || 0)) * 60
  }
}

export function withAddedExercise(list: WorkoutFormExercise[], exercise: Exercise): WorkoutFormExercise[] {
  if (list.some(item => item.id === exercise.id)) return list
  return [...list, toFormExercise(exercise)]
}

export function findBiSetPartnerId(list: WorkoutFormExercise[], exerciseId: number): number | null {
  const exercise = list.find(item => item.id === exerciseId)
  if (!exercise || exercise.technique !== 'bi_set' || !exercise.technique_group) return null
  const partner = list.find(item =>
    item.id !== exerciseId
    && item.technique === 'bi_set'
    && item.technique_group === exercise.technique_group
  )
  return partner?.id ?? null
}

export function biSetCandidatesIn(list: WorkoutFormExercise[], exerciseId: number): WorkoutFormExercise[] {
  return list.filter(item => item.id !== exerciseId && !isCardioExercise(item))
}

export function withoutExercise(list: WorkoutFormExercise[], id: number): WorkoutFormExercise[] {
  const partnerId = findBiSetPartnerId(list, id)
  return list
    .filter(item => item.id !== id)
    .map(item => (partnerId && item.id === partnerId) ? withTechnique(item, '') : item)
}

export function movedExercise(list: WorkoutFormExercise[], index: number, offset: number): WorkoutFormExercise[] {
  const target = index + offset
  if (index < 0 || target < 0 || target >= list.length) return list
  const next = [...list]
  const moved = next[index]
  if (!moved) return list
  next.splice(index, 1)
  next.splice(target, 0, moved)
  return next
}

/** Aplica a técnica escolhida e desfaz o pareamento quando ela deixa de ser bi-set. */
export function appliedTechnique(list: WorkoutFormExercise[], exerciseId: number, technique: ExerciseTechnique): WorkoutFormExercise[] {
  const partnerId = findBiSetPartnerId(list, exerciseId)
  return list.map((item) => {
    if (item.id === exerciseId) return withTechnique(item, technique)
    if (partnerId && item.id === partnerId && technique !== 'bi_set') return withTechnique(item, '')
    return item
  })
}

/** Pareia dois exercícios non-cardio; o grupo é renumerado no salvamento. */
export function pairedBiSet(list: WorkoutFormExercise[], exerciseId: number, partnerId: number): WorkoutFormExercise[] {
  if (exerciseId === partnerId) return list
  const oldPartner = findBiSetPartnerId(list, exerciseId)
  const partnerOldPartner = findBiSetPartnerId(list, partnerId)
  const nextGroup = list.reduce((max, item) => Math.max(max, item.technique_group ?? 0), 0) + 1
  return list.map((item) => {
    if (item.id === exerciseId || item.id === partnerId) {
      return { ...withTechnique(item, 'bi_set'), technique_group: nextGroup }
    }
    if (item.id === oldPartner || item.id === partnerOldPartner) return withTechnique(item, '')
    return item
  })
}

export function exerciseSummary(exercise: Exercise): string {
  const technique = techniqueSummary(exercise)
  if (isCardioExercise(exercise) && exercise.duration_seconds) {
    return [`${Math.round(exercise.duration_seconds / 60)} min`, exercise.rest_seconds ? `${exercise.rest_seconds}s descanso` : ''].filter(Boolean).join(' · ')
  }
  return [
    exercise.series ? `${exercise.series} séries` : '',
    exercise.repetitions ? `${exercise.repetitions} repetições` : '',
    exercise.load ? `${exercise.load} kg` : '',
    exercise.rest_seconds ? `${exercise.rest_seconds}s descanso` : '',
    technique
  ].filter(Boolean).join(' · ') || bodyPartLabel(exercise.body_part) || 'Sem detalhes'
}
