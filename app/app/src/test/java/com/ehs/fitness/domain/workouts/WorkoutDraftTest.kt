package com.ehs.fitness.domain.workouts

import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.WorkoutExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutDraftTest {
    private val supino = ExerciseCatalogItem(id = 10, name = "Supino", bodyPart = "chest")
    private val corrida = ExerciseCatalogItem(id = 20, name = "Corrida", bodyPart = "cardio")

    @Test
    fun `exige nome e ao menos um exercicio`() {
        assertEquals("Informe o nome do treino.", WorkoutDraft.validate("  ", listOf(WorkoutDraft.fromCatalog(supino))))
        assertEquals("Adicione pelo menos um exercício.", WorkoutDraft.validate("Peito", emptyList()))
        assertNull(WorkoutDraft.validate("Peito", listOf(WorkoutDraft.fromCatalog(supino))))
    }

    @Test
    fun `cardio exige duracao em minutos`() {
        val draft = WorkoutDraft.fromCatalog(corrida).copy(minutes = "")

        assertEquals("Informe a duração dos exercícios de cardio.", WorkoutDraft.validate("Corrida", listOf(draft)))
        assertNull(WorkoutDraft.validate("Corrida", listOf(draft.copy(minutes = "15"))))
    }

    @Test
    fun `filtra catalogo por nome sem acento e grupo`() {
        val elevacao = ExerciseCatalogItem(id = 30, name = "Elevação lateral", bodyPart = "shoulders")
        val catalog = listOf(supino, corrida, elevacao)

        assertEquals(listOf(elevacao), WorkoutDraft.filterCatalog(catalog, "elevacao", ""))
        assertEquals(listOf(corrida), WorkoutDraft.filterCatalog(catalog, "", "cardio"))
        assertEquals(3, WorkoutDraft.filterCatalog(catalog, "", "").size)
    }

    @Test
    fun `converte cardio para duracao e zera series`() {
        val exercise = WorkoutDraft.toExercise(WorkoutDraft.fromCatalog(corrida).copy(minutes = "25", load = "10", series = "4"))

        assertEquals(1, exercise.series)
        assertEquals(0, exercise.repetitions)
        assertNull(exercise.load)
        assertEquals(1500, exercise.durationSeconds)
    }

    @Test
    fun `converte musculacao com carga opcional`() {
        val draft = WorkoutDraft.fromCatalog(supino).copy(series = "4", repetitions = "8", load = "22,5", rest = "90")
        val exercise = WorkoutDraft.toExercise(draft)

        assertEquals(4, exercise.series)
        assertEquals(8, exercise.repetitions)
        assertEquals(22.5, exercise.load!!, 0.0)
        assertEquals(90, exercise.restSeconds)
        assertNull(exercise.durationSeconds)
    }

    @Test
    fun `reconstroi rascunho a partir do exercicio salvo`() {
        val exercise = WorkoutExercise(
            exerciseId = 20,
            name = "Corrida",
            bodyPart = "cardio",
            series = 1,
            repetitions = 0,
            durationSeconds = 900,
            restSeconds = 30,
        )

        val draft = WorkoutDraft.fromExercise(exercise)

        assertEquals("15", draft.minutes)
        assertEquals("30", draft.rest)
    }

    @Test
    fun `normalize limpa campos que nao pertencem ao tipo`() {
        val musculacao = WorkoutDraft.normalize(
            WorkoutExercise(exerciseId = 1, name = "Supino", durationSeconds = 600),
        )
        val cardio = WorkoutDraft.normalize(
            WorkoutExercise(exerciseId = 2, name = "Corrida", bodyPart = "cardio", series = 4, repetitions = 10, load = 5.0),
        )

        assertNull(musculacao.durationSeconds)
        assertEquals(1, cardio.series)
        assertEquals(0, cardio.repetitions)
        assertNull(cardio.load)
    }

    @Test
    fun `nao duplica exercicio e permite reordenar`() {
        val once = WorkoutDraft.add(emptyList(), supino)
        val stillOnce = WorkoutDraft.add(once, supino)
        val reordered = WorkoutDraft.move(WorkoutDraft.add(stillOnce, corrida), 1, -1)

        assertEquals(1, stillOnce.size)
        assertTrue(reordered.first().exerciseId == corrida.id)
    }
}
