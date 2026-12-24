package com.ehs.fitness.domain.strava

import com.ehs.fitness.data.model.StravaStatus
import com.ehs.fitness.data.model.StravaSyncResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StravaFormatTest {
    @Test
    fun `formata data e hora no fuso de Sao Paulo`() {
        assertEquals("22/12/2026 19:30", StravaFormat.dateTime("2026-12-22T22:30:00Z"))
        assertEquals("05/01/2026 09:05", StravaFormat.dateTime("2026-01-05T12:05:00Z"))
        assertNull(StravaFormat.dateTime(null))
        assertNull(StravaFormat.dateTime(""))
        assertNull(StravaFormat.dateTime("inválido"))
    }

    @Test
    fun `secao fica oculta quando o Strava nao esta configurado nem conectado`() {
        assertEquals(false, StravaFormat.sectionVisible(configured = false, connected = false))
        assertEquals(true, StravaFormat.sectionVisible(configured = true, connected = false))
        assertEquals(true, StravaFormat.sectionVisible(configured = false, connected = true))
    }

    @Test
    fun `rotulo do atleta usa fallbacks`() {
        assertEquals(
            "Ana Souza",
            StravaFormat.athleteLabel(
                StravaStatus(configured = true, connected = true, athleteId = 42, athleteName = "  Ana Souza  "),
            ),
        )
        assertEquals(
            "Atleta 42",
            StravaFormat.athleteLabel(
                StravaStatus(configured = true, connected = true, athleteId = 42, athleteName = "  "),
            ),
        )
        assertEquals("Conta Strava", StravaFormat.athleteLabel(StravaStatus(configured = true, connected = true)))
        assertEquals("Conta Strava", StravaFormat.athleteLabel(null))
    }

    @Test
    fun `resume a sincronizacao`() {
        assertEquals(
            "Strava sincronizado: 4 atividades (3 novas, 1 atualizada) em 2 dias · 2h de cardio no Strava.",
            StravaFormat.syncSummary(
                StravaSyncResult(
                    imported = 3,
                    updated = 1,
                    totalSynced = 5,
                    datesAffected = listOf("2026-12-20", "2026-12-21"),
                    totalStravaCardio = 120.0,
                ),
            ),
        )
        assertEquals(
            "Strava sincronizado: 1 atividade nova em 1 dia · 45 min de cardio no Strava.",
            StravaFormat.syncSummary(
                StravaSyncResult(
                    imported = 1,
                    totalSynced = 1,
                    datesAffected = listOf("2026-12-22"),
                    totalStravaCardio = 45.0,
                ),
            ),
        )
        assertEquals(
            "Strava sincronizado: 2 atividades novas.",
            StravaFormat.syncSummary(
                StravaSyncResult(imported = 2, totalSynced = 2),
            ),
        )
        assertEquals(
            "Strava sincronizado: nenhuma atividade alterada.",
            StravaFormat.syncSummary(
                StravaSyncResult(totalSynced = 2),
            ),
        )
    }
}
