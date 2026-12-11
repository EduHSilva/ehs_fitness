package com.ehs.fitness.domain.workouts

import kotlinx.serialization.Serializable
import kotlin.math.round

/**
 * Mudança de carga aguardando envio (fila offline). `date` é o dia local do ajuste
 * no formato ISO (YYYY-MM-DD), para o envio atrasado cair no dia certo.
 */
@Serializable
data class PendingLoadChange(
    val workoutId: Int,
    val exerciseId: Int,
    val load: Double,
    val date: String,
)

/**
 * Regras puras do registro "somente mudanças": a carga só vira delta quando muda
 * de verdade, e a fila offline mantém apenas o último valor por exercício e dia.
 */
object LoadChanges {
    /** Duas casas decimais, o mesmo arredondamento usado pela API. */
    fun normalized(load: Double?): Double {
        val safe = (load ?: 0.0).coerceIn(0.0, 1000.0)
        return round(safe * 100) / 100
    }

    /** Carga ausente (null) e 0 significam "sem carga". */
    fun same(previous: Double?, next: Double?): Boolean =
        normalized(previous) == normalized(next)

    fun changed(previous: Double?, next: Double): Boolean = !same(previous, next)

    /**
     * Enfileira a mudança substituindo a pendência do mesmo treino/exercício/dia.
     * Repetir o mesmo valor não duplica nem altera a posição da fila.
     */
    fun enqueue(queue: List<PendingLoadChange>, change: PendingLoadChange): List<PendingLoadChange> {
        val pending = queue.firstOrNull { sameTarget(it, change) }
        if (pending != null && same(pending.load, change.load)) return queue
        return queue.filterNot { sameTarget(it, change) } + change
    }

    fun remove(queue: List<PendingLoadChange>, change: PendingLoadChange): List<PendingLoadChange> =
        queue.filterNot { it == change }

    private fun sameTarget(left: PendingLoadChange, right: PendingLoadChange): Boolean =
        left.workoutId == right.workoutId &&
            left.exerciseId == right.exerciseId &&
            left.date == right.date
}

/**
 * Decide se a mudança continua na fila depois de uma falha de envio.
 * Sem conexão (`status` nulo), sessão expirada ou erro do servidor, tenta de novo
 * depois; erros de validação (400/403/404) nunca vão passar e são descartados.
 */
object LoadChangeRetry {
    fun keep(status: Int?): Boolean = when (status) {
        null -> true
        401, 408, 429 -> true
        else -> status >= 500
    }
}
