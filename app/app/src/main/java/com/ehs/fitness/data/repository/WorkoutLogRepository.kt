package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.ApiException
import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.data.remote.CreateLoadChangeRequest
import com.ehs.fitness.data.remote.UpsertWorkoutLogRequest
import com.ehs.fitness.data.remote.WorkoutApi
import com.ehs.fitness.domain.workouts.LoadChangeRetry
import com.ehs.fitness.domain.workouts.LoadChanges
import com.ehs.fitness.domain.workouts.PendingLoadChange
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.time.LocalDate
import com.ehs.fitness.core.time.AppClock

/**
 * Registro de treino do dia (upsert idempotente por aluno + data) e mudanças de
 * carga. O delta só é enviado quando a carga muda; sem conexão (ou com falha
 * temporária) ele fica numa fila local e é reenviado na próxima oportunidade.
 */
class WorkoutLogRepository(
    private val api: WorkoutApi,
    private val queue: LoadChangeQueueRepository,
    private val today: () -> LocalDate = { AppClock.today() },
) {
    /** Registra o treino do dia, vinculando o treino executado; repetir atualiza a mesma linha. */
    suspend fun registerDay(
        workoutId: Int,
        cardioMinutes: Double = 0.0,
        notes: String = "",
        date: LocalDate = today(),
    ) {
        api.upsertLog(
            UpsertWorkoutLogRequest(
                workoutId = workoutId,
                date = date.toString(),
                cardioMinutes = LoadChanges.normalized(cardioMinutes),
                notes = notes.trim().takeIf { it.isNotEmpty() },
            ),
        ).unwrap()
    }

    /**
     * Envia a mudança de carga (best-effort). Falha de rede ou servidor mantém o
     * delta na fila; erro de validação é descartado para não travar a fila.
     */
    suspend fun registerLoadChange(
        workoutId: Int,
        exerciseId: Int,
        load: Double,
        date: LocalDate = today(),
    ) {
        send(PendingLoadChange(workoutId, exerciseId, LoadChanges.normalized(load), date.toString()))
    }

    /**
     * Reenvia a fila na ordem em que foi criada. Para na primeira falha que valha
     * nova tentativa; devolve quantos deltas foram enviados.
     */
    suspend fun flushPending(): Int {
        var sent = 0
        for (change in queue.pending()) {
            if (!send(change)) break
            sent++
        }
        return sent
    }

    fun pendingChanges(): List<PendingLoadChange> = queue.pending()

    private suspend fun send(change: PendingLoadChange): Boolean {
        return try {
            api.createLoadChange(
                CreateLoadChangeRequest(
                    workoutId = change.workoutId,
                    exerciseId = change.exerciseId,
                    load = change.load,
                    date = change.date,
                ),
            ).unwrap()
            queue.remove(change)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // O Retrofit entrega o status HTTP em HttpException; ApiException só aparece
            // com 2xx sem payload útil e reenviar nesse caso não resolve.
            val status = (e as? HttpException)?.code() ?: (e as? ApiException)?.status
            if (e !is ApiException && LoadChangeRetry.keep(status)) {
                queue.enqueue(change)
                false
            } else {
                // O servidor recusou o payload; reenviar nunca vai funcionar.
                queue.remove(change)
                false
            }
        }
    }
}
