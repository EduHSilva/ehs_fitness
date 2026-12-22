package com.ehs.fitness.core.time

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Relógio de "hoje" do produto. Usa o fuso de negócio (Brasil) para evitar que
 * UTC vire o dia antes da hora (ex.: 22:44 BRT = 01:44 UTC do dia seguinte).
 */
object AppClock {
    val zone: ZoneId = runCatching { ZoneId.of("America/Sao_Paulo") }.getOrElse { ZoneId.systemDefault() }

    fun today(): LocalDate = LocalDate.now(zone)

    fun currentMonth(): YearMonth = YearMonth.now(zone)
}
