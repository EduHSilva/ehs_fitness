package com.ehs.fitness.domain.workouts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadChangesTest {
    @Test
    fun `carga ausente e zero sao o mesmo valor`() {
        assertTrue(LoadChanges.same(null, 0.0))
        assertFalse(LoadChanges.changed(null, 0.0))
        assertFalse(LoadChanges.changed(0.0, 0.0))
    }

    @Test
    fun `so registra quando o valor muda`() {
        assertFalse(LoadChanges.changed(40.0, 40.0))
        assertTrue(LoadChanges.changed(40.0, 42.5))
        assertTrue(LoadChanges.changed(40.0, 0.0))
        assertTrue(LoadChanges.changed(null, 20.0))
    }

    @Test
    fun `arredonda para duas casas antes de comparar`() {
        assertEquals(42.5, LoadChanges.normalized(42.4999), 0.0)
        assertFalse(LoadChanges.changed(40.001, 40.0))
    }

    @Test
    fun `fila substitui o pendente do mesmo exercicio e dia`() {
        val first = PendingLoadChange(workoutId = 1, exerciseId = 2, load = 40.0, date = "2026-12-10")
        val second = first.copy(load = 45.0)

        val queued = LoadChanges.enqueue(LoadChanges.enqueue(emptyList(), first), second)

        assertEquals(listOf(second), queued)
    }

    @Test
    fun `repetir o mesmo valor nao duplica a fila`() {
        val change = PendingLoadChange(workoutId = 1, exerciseId = 2, load = 40.0, date = "2026-12-10")
        val queued = LoadChanges.enqueue(loadOf(change), change)

        assertEquals(1, queued.size)
        assertEquals(queued, LoadChanges.enqueue(queued, change))
    }

    @Test
    fun `mesmo exercicio em dias diferentes fica separado`() {
        val first = PendingLoadChange(workoutId = 1, exerciseId = 2, load = 40.0, date = "2026-12-10")
        val otherDay = first.copy(date = "2026-12-11")

        val queued = LoadChanges.enqueue(LoadChanges.enqueue(emptyList(), first), otherDay)

        assertEquals(listOf(first, otherDay), queued)
    }

    @Test
    fun `remove apenas a mudanca enviada`() {
        val sent = PendingLoadChange(workoutId = 1, exerciseId = 2, load = 40.0, date = "2026-12-10")
        val pending = PendingLoadChange(workoutId = 1, exerciseId = 3, load = 12.0, date = "2026-12-10")

        assertEquals(listOf(pending), LoadChanges.remove(listOf(sent, pending), sent))
    }

    @Test
    fun `fila tenta de novo sem conexao e erros temporarios`() {
        assertTrue(LoadChangeRetry.keep(null))
        assertTrue(LoadChangeRetry.keep(401))
        assertTrue(LoadChangeRetry.keep(429))
        assertTrue(LoadChangeRetry.keep(500))
        assertTrue(LoadChangeRetry.keep(503))
    }

    @Test
    fun `fila descarta payload recusado`() {
        assertFalse(LoadChangeRetry.keep(400))
        assertFalse(LoadChangeRetry.keep(403))
        assertFalse(LoadChangeRetry.keep(404))
    }

    private fun loadOf(change: PendingLoadChange): List<PendingLoadChange> =
        LoadChanges.enqueue(emptyList(), change)
}
