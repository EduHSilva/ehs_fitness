package com.ehs.fitness.domain.strava

import com.ehs.fitness.core.time.AppClock
import com.ehs.fitness.data.model.StravaStatus
import com.ehs.fitness.data.model.StravaSyncResult
import java.time.Instant
import java.time.format.DateTimeFormatter

object StravaFormat {
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun sectionVisible(configured: Boolean, connected: Boolean): Boolean = configured || connected

    fun athleteLabel(status: StravaStatus?): String {
        val name = status?.athleteName?.trim().orEmpty()
        if (name.isNotEmpty()) return name
        return status?.athleteId?.let { "Atleta $it" } ?: "Conta Strava"
    }

    fun dateTime(iso: String?): String? {
        val raw = iso?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val instant = runCatching { Instant.parse(raw) }.getOrNull() ?: return null
        return dateTimeFormatter.format(instant.atZone(AppClock.zone))
    }

    fun syncSummary(result: StravaSyncResult): String {
        val imported = result.imported.coerceAtLeast(0)
        val updated = result.updated.coerceAtLeast(0)
        val changed = imported + updated
        val changesLabel = when {
            changed == 0 -> "nenhuma atividade alterada"
            imported > 0 && updated > 0 -> "$changed ${if (changed == 1) "atividade" else "atividades"} " +
                "($imported ${if (imported == 1) "nova" else "novas"}, " +
                "$updated ${if (updated == 1) "atualizada" else "atualizadas"})"
            imported > 0 -> "$changed ${if (changed == 1) "atividade" else "atividades"} " +
                if (imported == 1) "nova" else "novas"
            else -> "$changed ${if (changed == 1) "atividade" else "atividades"} " +
                if (updated == 1) "atualizada" else "atualizadas"
        }
        val days = result.datesAffected.size
        val daysLabel = if (days > 0) " em $days ${if (days == 1) "dia" else "dias"}" else ""
        val cardioLabel = if (result.totalStravaCardio > 0.0) {
            " · ${formatMinutes(result.totalStravaCardio)} de cardio no Strava"
        } else {
            ""
        }
        return "Strava sincronizado: $changesLabel$daysLabel$cardioLabel."
    }

    private fun formatMinutes(value: Double): String {
        val total = kotlin.math.round(value).toInt()
        if (total < 60) return "$total min"
        val hours = total / 60
        val minutes = total % 60
        return if (minutes == 0) "${hours}h" else "${hours}h${minutes.toString().padStart(2, '0')}"
    }
}
