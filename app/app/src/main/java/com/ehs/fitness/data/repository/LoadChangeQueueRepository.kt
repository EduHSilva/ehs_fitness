package com.ehs.fitness.data.repository

import com.ehs.fitness.core.prefs.AppPreferences
import com.ehs.fitness.core.session.SessionManager
import com.ehs.fitness.domain.workouts.LoadChanges
import com.ehs.fitness.domain.workouts.PendingLoadChange
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Fila local (SharedPreferences) das mudanças de carga que ainda não chegaram à API.
 * Fica por conta, como as cargas locais, para não misturar dados de usuários diferentes.
 */
class LoadChangeQueueRepository(
    private val prefs: AppPreferences,
    private val session: SessionManager,
    private val json: Json,
) {
    fun pending(): List<PendingLoadChange> {
        val raw = prefs.readString(key()) ?: return emptyList()
        return runCatching { json.decodeFromString(StoredChanges.serializer(), raw).pending }
            .getOrDefault(emptyList())
    }

    fun save(queue: List<PendingLoadChange>) {
        if (queue.isEmpty()) {
            prefs.writeString(key(), null)
            return
        }
        prefs.writeString(key(), json.encodeToString(StoredChanges.serializer(), StoredChanges(queue)))
    }

    /** Substitui o pendente do mesmo exercício/dia; repetir o valor não duplica. */
    fun enqueue(change: PendingLoadChange) {
        val current = pending()
        val next = LoadChanges.enqueue(current, change)
        if (next != current) save(next)
    }

    fun remove(change: PendingLoadChange) {
        val current = pending()
        val next = LoadChanges.remove(current, change)
        if (next != current) save(next)
    }

    private fun key(): String {
        val userId = session.session.value?.user?.id?.takeIf { it.isNotBlank() } ?: "anon"
        return "$KEY_PREFIX$userId"
    }

    @Serializable
    private data class StoredChanges(val pending: List<PendingLoadChange> = emptyList())

    private companion object {
        const val KEY_PREFIX = "load-changes-"
    }
}
