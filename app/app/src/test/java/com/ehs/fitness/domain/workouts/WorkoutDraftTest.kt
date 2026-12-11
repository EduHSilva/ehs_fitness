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

    @Test
    fun `aplica os padroes das tecnicas avancadas`() {
        val drop = WorkoutDraft.applyTechnique(listOf(WorkoutDraft.fromCatalog(supino)), 10, Techniques.DROP_SET).single()
        assertEquals("3", drop.techniqueSets)
        assertEquals("20", drop.dropPercent)

        val restPause = WorkoutDraft.applyTechnique(listOf(WorkoutDraft.fromCatalog(supino)), 10, Techniques.REST_PAUSE).single()
        assertEquals("2", restPause.techniqueSets)
        assertEquals("15", restPause.restPauseSeconds)
        assertEquals("5", restPause.restPauseReps)
    }

    @Test
    fun `pareia e desfaz o bi-set`() {
        val remada = ExerciseCatalogItem(id = 11, name = "Remada", bodyPart = "back")
        var drafts = listOf(WorkoutDraft.fromCatalog(supino), WorkoutDraft.fromCatalog(remada))
        drafts = WorkoutDraft.applyTechnique(drafts, 10, Techniques.BI_SET)
        assertEquals(0, drafts[0].techniqueGroup)

        drafts = WorkoutDraft.pairBiSet(drafts, 10, 11)
        assertTrue(drafts[0].techniqueGroup > 0)
        assertEquals(drafts[0].techniqueGroup, drafts[1].techniqueGroup)
        assertEquals(11, WorkoutDraft.biSetPartnerId(drafts, 10))

        val cleared = WorkoutDraft.applyTechnique(drafts, 10, Techniques.NONE)
        assertEquals(Techniques.NONE, cleared[1].technique)

        val removed = WorkoutDraft.remove(drafts, 11)
        assertEquals(1, removed.size)
        assertEquals(Techniques.NONE, removed[0].technique)
    }

    @Test
    fun `valida tecnica avancada e pareamento do rascunho`() {
        val drop = WorkoutDraft.applyTechnique(listOf(WorkoutDraft.fromCatalog(supino)), 10, Techniques.DROP_SET)
            .single()
        assertNull(WorkoutDraft.validate("Peito", listOf(drop)))

        val tooManyDrops = WorkoutDraft.fromCatalog(supino)
            .copy(technique = Techniques.DROP_SET, techniqueSets = "9", dropPercent = "20")
        assertEquals("O drop set aceita de 1 a 5 mini-séries.", WorkoutDraft.validate("Peito", listOf(tooManyDrops)))

        val unpaired = WorkoutDraft.fromCatalog(supino)
            .copy(technique = Techniques.BI_SET, techniqueGroup = 0)
        assertEquals("Escolha o par do bi-set.", WorkoutDraft.validate("Peito", listOf(unpaired)))

        val cardioWithTechnique = WorkoutDraft.fromCatalog(corrida)
            .copy(technique = Techniques.DROP_SET, techniqueSets = "2", dropPercent = "20")
        assertEquals(
            "Cardio não recebe técnica avançada.",
            WorkoutDraft.validate("Corrida", listOf(cardioWithTechnique)),
        )
    }

    @Test
    fun `cardio envia sem tecnica e drop set envia parametros coerentes`() {
        val dropDraft = WorkoutDraft.applyTechnique(listOf(WorkoutDraft.fromCatalog(supino)), 10, Techniques.DROP_SET)
            .single()
            .copy(techniqueSets = "2", dropPercent = "25")
        val drop = WorkoutDraft.toExercise(dropDraft)
        assertEquals(Techniques.DROP_SET, drop.technique)
        assertEquals(2, drop.techniqueSets)
        assertEquals(25, drop.dropPercent)
        assertEquals(0, drop.restPauseSeconds)
        assertEquals(0, drop.techniqueGroup)

        val cardio = WorkoutDraft.toExercise(
            WorkoutDraft.fromCatalog(corrida).copy(technique = Techniques.DROP_SET, techniqueSets = "2"),
        )
        assertEquals(Techniques.NONE, cardio.technique)
        assertEquals(0, cardio.techniqueSets)

        val normalized = WorkoutDraft.normalize(drop.copy(techniqueGroup = 4))
        assertEquals(0, normalized.techniqueGroup)
    }

    @Test
    fun `renumera os grupos de bi-set em sequencia`() {
        val remada = ExerciseCatalogItem(id = 11, name = "Remada", bodyPart = "back")
        val triceps = ExerciseCatalogItem(id = 12, name = "Tríceps", bodyPart = "upper arms")
        val drafts = WorkoutDraft.pairBiSet(
            listOf(WorkoutDraft.fromCatalog(supino), WorkoutDraft.fromCatalog(remada), WorkoutDraft.fromCatalog(triceps)),
            11,
            12,
        )
        val normalized = WorkoutDraft.normalizeGroups(drafts)

        assertEquals(0, normalized[0].techniqueGroup)
        assertEquals(1, normalized[1].techniqueGroup)
        assertEquals(1, normalized[2].techniqueGroup)
        assertEquals(listOf(Techniques.NONE, Techniques.BI_SET, Techniques.BI_SET), normalized.map { it.technique })
    }
}
