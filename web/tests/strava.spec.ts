import { describe, expect, it } from 'vitest'
import { formatStravaDateTime, formatStravaSync, stravaAthleteLabel, stravaSectionVisible } from '~/features/strava/strava'

describe('formatação do Strava', () => {
  it('oculta a seção quando o Strava não está configurado nem conectado', () => {
    expect(stravaSectionVisible(null)).toBe(false)
    expect(stravaSectionVisible({ configured: false, connected: false })).toBe(false)
    expect(stravaSectionVisible({ configured: true, connected: false })).toBe(true)
    expect(stravaSectionVisible({ configured: false, connected: true })).toBe(true)
  })

  it('formata timestamps RFC3339 no fuso de São Paulo', () => {
    expect(formatStravaDateTime('2026-12-22T22:30:00Z')).toBe('22/12/2026 às 19:30')
    expect(formatStravaDateTime('2026-01-05T12:05:00Z')).toBe('05/01/2026 às 09:05')
    expect(formatStravaDateTime('')).toBe('')
    expect(formatStravaDateTime(null)).toBe('')
    expect(formatStravaDateTime('inválido')).toBe('')
  })

  it('escolhe o rótulo do atleta com fallbacks', () => {
    expect(stravaAthleteLabel({
      configured: true,
      connected: true,
      athleteId: 42,
      athleteName: '  Ana Souza  '
    })).toBe('Ana Souza')
    expect(stravaAthleteLabel({
      configured: true,
      connected: true,
      athleteId: 42,
      athleteName: '  '
    })).toBe('Atleta 42')
    expect(stravaAthleteLabel({ configured: true, connected: true })).toBe('Conta Strava')
    expect(stravaAthleteLabel(null)).toBe('Conta Strava')
  })

  it('resume a sincronização com importadas, atualizadas e dias afetados', () => {
    expect(formatStravaSync({
      imported: 3,
      updated: 1,
      totalSynced: 5,
      datesAffected: ['2026-12-20', '2026-12-21'],
      totalStravaCardio: 120
    })).toBe('Strava sincronizado: 4 atividades (3 novas, 1 atualizada) em 2 dias · 2h de cardio no Strava.')
    expect(formatStravaSync({
      imported: 1,
      updated: 0,
      totalSynced: 1,
      datesAffected: ['2026-12-22'],
      totalStravaCardio: 45
    })).toBe('Strava sincronizado: 1 atividade nova em 1 dia · 45 min de cardio no Strava.')
    expect(formatStravaSync({
      imported: 2,
      updated: 0,
      totalSynced: 2,
      datesAffected: [],
      totalStravaCardio: 0
    })).toBe('Strava sincronizado: 2 atividades novas.')
    expect(formatStravaSync({
      imported: 0,
      updated: 0,
      totalSynced: 2,
      datesAffected: [],
      totalStravaCardio: 0
    })).toBe('Strava sincronizado: nenhuma atividade alterada.')
  })
})
