import { formatMinutes } from '~/features/tracking/history'
import type { StravaStatus, StravaSyncResult } from './types'

const datePartsFormatter = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hour12: false,
  timeZone: 'America/Sao_Paulo'
})

export function formatStravaDateTime(value?: string | null) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const parts = datePartsFormatter.formatToParts(date)
  const part = (type: Intl.DateTimeFormatPartTypes) => parts.find(item => item.type === type)?.value ?? ''
  return `${part('day')}/${part('month')}/${part('year')} às ${part('hour')}:${part('minute')}`
}

export function stravaSectionVisible(status: StravaStatus | null) {
  return status?.configured === true || status?.connected === true
}

export function stravaAthleteLabel(status: StravaStatus | null) {
  const name = status?.athleteName?.trim()
  if (name) return name
  if (status?.athleteId) return `Atleta ${status.athleteId}`
  return 'Conta Strava'
}

export function formatStravaSync(result: StravaSyncResult) {
  const imported = Math.max(0, result.imported ?? 0)
  const updated = Math.max(0, result.updated ?? 0)
  const changed = imported + updated
  let changesLabel = 'nenhuma atividade alterada'
  if (changed > 0) {
    changesLabel = `${changed} ${changed === 1 ? 'atividade' : 'atividades'}`
    if (imported > 0 && updated > 0) {
      changesLabel += ` (${imported} ${imported === 1 ? 'nova' : 'novas'}, ${updated} ${updated === 1 ? 'atualizada' : 'atualizadas'})`
    } else if (imported > 0) {
      changesLabel += imported === 1 ? ' nova' : ' novas'
    } else {
      changesLabel += updated === 1 ? ' atualizada' : ' atualizadas'
    }
  }
  const days = result.datesAffected?.length ?? 0
  const daysLabel = days > 0 ? ` em ${days} ${days === 1 ? 'dia' : 'dias'}` : ''
  const totalCardio = result.totalStravaCardio > 0
    ? ` · ${formatMinutes(result.totalStravaCardio)} de cardio no Strava`
    : ''
  return `Strava sincronizado: ${changesLabel}${daysLabel}${totalCardio}.`
}
