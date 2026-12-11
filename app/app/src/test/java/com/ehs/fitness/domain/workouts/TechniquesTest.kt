package com.ehs.fitness.domain.workouts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TechniquesTest {
    @Test
    fun `drop set reduz a carga a cada mini-serie`() {
        assertEquals(20.0, Techniques.dropLoad(20.0, 20, 0)!!, 0.0)
        assertEquals(16.0, Techniques.dropLoad(20.0, 20, 1)!!, 0.0)
        assertEquals(13.0, Techniques.dropLoad(20.0, 20, 2)!!, 0.0)
        assertNull(Techniques.dropLoad(null, 20, 1))
        assertNull(Techniques.dropLoad(0.0, 20, 1))
    }

    @Test
    fun `mini-series extras so existem em drop set e rest-pause`() {
        assertEquals(3, Techniques.extraSets(Techniques.DROP_SET, 3))
        assertEquals(2, Techniques.extraSets(Techniques.REST_PAUSE, 2))
        assertEquals(0, Techniques.extraSets(Techniques.BI_SET, 3))
        assertEquals(0, Techniques.extraSets(Techniques.NONE, 3))
        assertEquals(5, Techniques.extraSets(Techniques.DROP_SET, 99))
    }

    @Test
    fun `resumo descreve os parametros da tecnica`() {
        assertEquals(
            "Drop set · 3 mini-séries · -20%",
            Techniques.summary(Techniques.DROP_SET, 3, 20, 0, 0),
        )
        assertEquals(
            "Rest-pause · 2 mini-séries · 15s · +5 reps",
            Techniques.summary(Techniques.REST_PAUSE, 2, 0, 15, 5),
        )
        assertEquals("Bi-set", Techniques.summary(Techniques.BI_SET, 0, 0, 0, 0))
        assertEquals("", Techniques.summary(Techniques.NONE, 0, 0, 0, 0))
    }

    @Test
    fun `valida limites das tecnicas`() {
        assertNull(Techniques.validate(Techniques.NONE, "", "", "", ""))
        assertNull(Techniques.validate(Techniques.DROP_SET, "3", "20", "", ""))
        assertNull(Techniques.validate(Techniques.REST_PAUSE, "2", "", "15", "5"))
        assertNull(Techniques.validate(Techniques.BI_SET, "", "", "", "", techniqueGroup = 1))

        assertEquals(
            "O drop set aceita de 1 a 5 mini-séries.",
            Techniques.validate(Techniques.DROP_SET, "6", "20", "", ""),
        )
        assertEquals(
            "A redução do drop set deve ficar entre 5% e 50%.",
            Techniques.validate(Techniques.DROP_SET, "3", "80", "", ""),
        )
        assertEquals(
            "O descanso do rest-pause deve ficar entre 5 e 60 segundos.",
            Techniques.validate(Techniques.REST_PAUSE, "2", "", "90", "5"),
        )
        assertEquals(
            "As repetições extras do rest-pause devem ficar entre 1 e 30.",
            Techniques.validate(Techniques.REST_PAUSE, "2", "", "15", "40"),
        )
        assertEquals(
            "Escolha o par do bi-set.",
            Techniques.validate(Techniques.BI_SET, "", "", "", "", techniqueGroup = 0),
        )
    }

    @Test
    fun `prescricao do exercicio calcula etapas e carga da mini-serie`() {
        val drop = TrainingExercise(
            exerciseId = 1,
            name = "Crucifixo",
            series = 2,
            repetitions = 12,
            load = 20.0,
            technique = Techniques.DROP_SET,
            techniqueSets = 2,
            dropPercent = 20,
        )

        assertEquals(2, drop.normalSeries)
        assertEquals(2, drop.extraSets)
        assertEquals(4, drop.totalSeries)
        assertFalse(drop.isExtraStep(2))
        assertTrue(drop.isExtraStep(3))
        assertEquals(1, drop.extraStepNumber(3))
        assertEquals(16.0, drop.loadForStep(3)!!, 0.0)
        assertEquals(13.0, drop.loadForStep(4)!!, 0.0)

        val plain = drop.copy(technique = Techniques.NONE, techniqueSets = 0, dropPercent = 0)
        assertEquals(2, plain.totalSeries)
        assertFalse(plain.isExtraStep(3))
        assertEquals(20.0, plain.loadForStep(3)!!, 0.0)
    }
}
