export type TrackingConfig = {
  id?: number
  showCreatine: boolean
  dailyCardio: number
  showWorkout: boolean
}

export type TrackingInput = {
  showCreatine: boolean
  dailyCardio: number
  showWorkout: boolean
}

/** Registro diário do aluno (`eventDate` no formato YYYY-MM-DD). */
export type TrackingDay = {
  id?: number
  eventDate: string
  creatine: boolean
  /** Total de cardio do dia (manual + Strava). */
  cardio: number
  /** Cardio lançado manualmente; ausente em respostas antigas (= `cardio`). */
  manualCardio?: number
  /** Cardio importado do Strava; ausente em respostas antigas (= 0). */
  stravaCardio?: number
  trained: boolean
}
