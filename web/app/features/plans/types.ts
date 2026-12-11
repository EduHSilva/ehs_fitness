export type PlanPhaseType = 'ADAPTATION' | 'PROGRESSION' | 'DELOAD'

export type PlanStatus = 'DRAFT' | 'ACTIVE' | 'ENDED'

export type PlanWorkout = {
  id: number
  name: string
  dayOfWeek?: number
}

/** Fase de periodização. Datas e posição vêm do backend quando o plano é salvo. */
export type PlanPhase = {
  id?: number
  type: PlanPhaseType
  position?: number
  duration_weeks: number
  load_adjustment_percent: number
  notes: string
  start_date?: string
  end_date?: string
  workouts: PlanWorkout[]
}

export type Plan = {
  id: number
  name: string
  student_id?: string
  author_id?: string
  start_date: string
  end_date: string
  duration_weeks: number
  status: PlanStatus
  current_week: number
  ended_at?: string | null
  createAt?: string
  updateAt?: string
  phases: PlanPhase[]
}

export type PlanPhaseDraft = Omit<PlanPhase, 'id' | 'position' | 'start_date' | 'end_date'>

export type PlanDraft = {
  name: string
  start_date: string
  duration_weeks: number
  phases: PlanPhaseDraft[]
}

export type PlanPhasePayload = {
  type: PlanPhaseType
  duration_weeks: number
  load_adjustment_percent: number
  notes: string
  workout_ids: number[]
}

export type PlanPayload = {
  name: string
  start_date: string
  duration_weeks: number
  phases: PlanPhasePayload[]
}
