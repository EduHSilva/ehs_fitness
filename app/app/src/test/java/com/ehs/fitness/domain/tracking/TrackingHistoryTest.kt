package com.ehs.fitness.domain.tracking

import com.ehs.fitness.data.model.TrackingConfig
import com.ehs.fitness.data.model.TrackingDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class TrackingHistoryTest {
    private val config = TrackingConfig(showCreatine = true, showWorkout = true, dailyCardio = 30.0)

    private fun day(
        date: String,
        creatine: Boolean = false,
        trained: Boolean = false,
        cardio: Double = 0.0,
        manualCardio: Double? = null,
        stravaCardio: Double? = null,
    ) = TrackingDay(
        LocalDate.parse(date),
        creatine = creatine,
        trained = trained,
        cardio = cardio,
        manualCardio = manualCardio,
        stravaCardio = stravaCardio,
    )

    @Test
    fun `tipos ativos seguem a configuracao`() {
        assertEquals(
            listOf(TrackingType.CREATINE, TrackingType.WORKOUT, TrackingType.CARDIO),
            TrackingHistory.activeTypes(config),
        )
        assertEquals(
            listOf(TrackingType.WORKOUT),
            TrackingHistory.activeTypes(TrackingConfig(showCreatine = false, showWorkout = true, dailyCardio = 0.0)),
        )
        assertTrue(TrackingHistory.activeTypes(null).isEmpty())
    }

    @Test
    fun `tipos do dia ignoram o que nao esta ativo`() {
        val record = day("2026-11-02", creatine = true, trained = true, cardio = 20.0)
        assertEquals(
            setOf(TrackingType.CREATINE, TrackingType.WORKOUT, TrackingType.CARDIO),
            TrackingHistory.typesFor(record, config),
        )
        assertEquals(
            setOf(TrackingType.WORKOUT),
            TrackingHistory.typesFor(record, TrackingConfig(showCreatine = false, showWorkout = true, dailyCardio = 0.0)),
        )
        assertTrue(TrackingHistory.typesFor(null, config).isEmpty())
    }

    @Test
    fun `estatisticas somam apenas o mes e os tipos ativos`() {
        val days = listOf(
            day("2026-11-02", creatine = true, trained = true, cardio = 20.0),
            day("2026-11-03", creatine = true),
            day("2026-11-04", trained = true, cardio = 45.5),
            day("2026-11-05"),
            day("2026-10-31", creatine = true, cardio = 90.0),
        )
        assertEquals(
            TrackingStats(
                registeredDays = 3,
                creatineDays = 2,
                workoutDays = 2,
                cardioDays = 2,
                cardioMinutes = 65.5,
                manualCardioMinutes = 65.5,
                stravaCardioMinutes = 0.0,
            ),
            TrackingHistory.stats(days, config, YearMonth.of(2026, 11)),
        )
        assertEquals(
            TrackingStats(),
            TrackingHistory.stats(days, TrackingConfig(showCreatine = false, showWorkout = false, dailyCardio = 0.0), YearMonth.of(2026, 11)),
        )
    }

    @Test
    fun `separa cardio manual do cardio do Strava`() {
        assertEquals(
            30.0 to 0.0,
            TrackingHistory.cardioSources(day("2026-11-02", cardio = 30.0)),
        )
        assertEquals(
            10.0 to 45.0,
            TrackingHistory.cardioSources(
                day("2026-11-02", cardio = 55.0, manualCardio = 10.0, stravaCardio = 45.0),
            ),
        )
        assertEquals(
            0.0 to 20.0,
            TrackingHistory.cardioSources(
                day("2026-11-02", cardio = 20.0, manualCardio = 0.0, stravaCardio = 20.0),
            ),
        )
        assertEquals(
            0.0 to 30.0,
            TrackingHistory.cardioSources(day("2026-11-02", cardio = 15.0, stravaCardio = 30.0)),
        )

        val days = listOf(
            day("2026-11-02", cardio = 60.0, manualCardio = 15.0, stravaCardio = 45.0),
            day("2026-11-03", cardio = 20.0, manualCardio = 0.0, stravaCardio = 20.0),
            day("2026-11-04", cardio = 10.0, manualCardio = 10.0, stravaCardio = 0.0),
        )
        val stats = TrackingHistory.stats(days, config, YearMonth.of(2026, 11))
        assertEquals(90.0, stats.cardioMinutes, 0.0)
        assertEquals(25.0, stats.manualCardioMinutes, 0.0)
        assertEquals(65.0, stats.stravaCardioMinutes, 0.0)
        assertEquals(3, stats.cardioDays)
    }

    @Test
    fun `media de cardio usa os dias com cardio`() {
        val days = listOf(
            day("2026-11-02", cardio = 20.0),
            day("2026-11-03", cardio = 45.0),
            day("2026-11-04"),
        )
        val stats = TrackingHistory.stats(days, config, YearMonth.of(2026, 11))

        assertEquals(2, stats.cardioDays)
        assertEquals(65.0, stats.cardioMinutes, 0.0)
        assertEquals(32.5, stats.cardioAverage, 0.0)
        assertEquals(0.0, TrackingStats().cardioAverage, 0.0)
    }

    @Test
    fun `calendario comeca na segunda e completa as semanas`() {
        val april = TrackingHistory.monthDays(YearMonth.of(2026, 4))
        assertEquals(35, april.size)
        assertEquals(listOf(null, null), april.take(2))
        assertEquals(LocalDate.of(2026, 4, 1), april[2])
        assertEquals(LocalDate.of(2026, 4, 30), april[31])
        assertEquals(listOf(null, null, null), april.takeLast(3))

        assertEquals(35, TrackingHistory.monthDays(YearMonth.of(2026, 2)).size)
        assertEquals(LocalDate.of(2026, 2, 1), TrackingHistory.monthDays(YearMonth.of(2026, 2))[6])
    }

    @Test
    fun `troca de mes cruza o ano`() {
        assertEquals(YearMonth.of(2027, 1), TrackingHistory.shiftMonth(YearMonth.of(2026, 12), 1))
        assertEquals(YearMonth.of(2025, 12), TrackingHistory.shiftMonth(YearMonth.of(2026, 1), -1))
    }

    @Test
    fun `formata minutos de cardio`() {
        assertEquals("45 min", TrackingHistory.formatMinutes(45.0))
        assertEquals("1h", TrackingHistory.formatMinutes(60.0))
        assertEquals("1h15", TrackingHistory.formatMinutes(75.0))
        assertEquals("2h", TrackingHistory.formatMinutes(120.0))
    }

    @Test
    fun `rotula o mes em portugues`() {
        assertEquals("Novembro de 2026", TrackingHistory.monthLabel(YearMonth.of(2026, 11)))
        assertEquals("Março de 2026", TrackingHistory.monthLabel(YearMonth.of(2026, 3)))
    }
}
