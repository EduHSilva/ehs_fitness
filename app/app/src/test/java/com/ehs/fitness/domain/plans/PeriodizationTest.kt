package com.ehs.fitness.domain.plans

import com.ehs.fitness.data.model.PlanPhase
import com.ehs.fitness.data.model.PlanPhaseType
import com.ehs.fitness.data.model.PlanStatus
import com.ehs.fitness.data.model.PlanWorkout
import com.ehs.fitness.data.model.TrainingPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PeriodizationTest {
    private fun phase(
        type: PlanPhaseType = PlanPhaseType.ADAPTATION,
        weeks: Int = 4,
        load: Int = 0,
        workouts: List<PlanWorkout> = emptyList(),
    ) = PlanPhaseDraft(
        type = type,
        durationWeeks = weeks,
        loadAdjustmentPercent = load,
        workouts = workouts,
    )

    private fun draft(
        name: String = "Hipertrofia 90 dias",
        startDate: String = "2026-01-05",
        weeks: Int = 4,
        phases: List<PlanPhaseDraft> = listOf(phase()),
    ) = PlanDraft(name = name, startDate = startDate, durationWeeks = weeks, phases = phases)

    private val supino = PlanWorkout(id = 1, name = "Peito")
    private val pernas = PlanWorkout(id = 2, name = "Pernas")

    @Test
    fun `plano valido nao tem erro`() {
        assertNull(Periodization.validate(draft()))
    }

    @Test
    fun `exige nome e data de inicio`() {
        assertEquals("Informe o nome do plano.", Periodization.validate(draft(name = "  ")))
        assertEquals("Informe a data de início.", Periodization.validate(draft(startDate = "2026-13-01")))
    }

    @Test
    fun `soma das fases deve ser igual a duracao`() {
        val error = Periodization.validate(
            draft(weeks = 6, phases = listOf(phase(weeks = 4), phase(PlanPhaseType.DELOAD, 1, -40))),
        )

        assertEquals(
            "A soma das fases (5 semanas) deve ser igual à duração (6 semanas).",
            error,
        )
    }

    @Test
    fun `deload precisa de ajuste negativo`() {
        val error = Periodization.validate(
            draft(phases = listOf(phase(PlanPhaseType.DELOAD, 4, 0))),
        )

        assertEquals("Fase 1 (Deload): o deload precisa de ajuste de carga negativo.", error)
    }

    @Test
    fun `somente o deload reduz a carga`() {
        val error = Periodization.validate(
            draft(phases = listOf(phase(PlanPhaseType.PROGRESSION, 4, -10))),
        )

        assertEquals("Fase 1 (Progressão): só o deload reduz a carga.", error)
    }

    @Test
    fun `limita o ajuste de carga entre menos sessenta e mais cinquenta`() {
        val high = Periodization.validate(
            draft(phases = listOf(phase(PlanPhaseType.PROGRESSION, 4, 60))),
        )
        val low = Periodization.validate(
            draft(phases = listOf(phase(PlanPhaseType.DELOAD, 4, -70))),
        )

        assertEquals(
            "Fase 1 (Progressão): o ajuste de carga deve ficar entre -60% e +50%.",
            high,
        )
        assertEquals(
            "Fase 1 (Deload): o ajuste de carga deve ficar entre -60% e +50%.",
            low,
        )
    }

    @Test
    fun `nao permite treino duplicado na mesma fase`() {
        val error = Periodization.validate(
            draft(phases = listOf(phase(workouts = listOf(supino, supino)))),
        )

        assertEquals(
            "Fase 1 (Adaptação): cada treino pode aparecer uma vez por fase.",
            error,
        )
    }

    @Test
    fun `exige ao menos uma fase`() {
        assertEquals(
            "Adicione pelo menos uma fase.",
            Periodization.validate(draft(phases = emptyList())),
        )
    }

    @Test
    fun `duracao fora do limite e semanas por fase invalidas`() {
        assertEquals(
            "A duração deve ficar entre 1 e $MAX_PLAN_WEEKS semanas.",
            Periodization.validate(draft(weeks = 0)),
        )
        assertEquals(
            "Fase 1 (Adaptação): a duração deve ficar entre 1 e $MAX_PHASE_WEEKS semanas.",
            Periodization.validate(draft(phases = listOf(phase(weeks = 0)))),
        )
    }

    @Test
    fun `fases iniciais somam onze semanas`() {
        val phases = Periodization.initialPhases()

        assertEquals(3, phases.size)
        assertEquals(11, Periodization.sumPhaseWeeks(phases))
        assertEquals(Periodization.initialPhases(), phases)
    }

    @Test
    fun `troca de tipo aplica o ajuste tipico`() {
        val phases = Periodization.changePhaseType(listOf(phase()), 0, PlanPhaseType.DELOAD)

        assertEquals(PlanPhaseType.DELOAD, phases.single().type)
        assertEquals(-40, phases.single().loadAdjustmentPercent)
        assertEquals(10, Periodization.changePhaseType(phases, 0, PlanPhaseType.PROGRESSION).single().loadAdjustmentPercent)
    }

    @Test
    fun `vincula e desvincula treino sem duplicar`() {
        val linked = Periodization.toggleWorkout(listOf(phase()), 0, supino)
        assertEquals(listOf(supino), linked.single().workouts)
        assertTrue(Periodization.hasWorkout(linked, 0, supino.id))

        val twice = Periodization.toggleWorkout(linked, 0, supino)
        assertTrue(twice.single().workouts.isEmpty())
    }

    @Test
    fun `move a fase trocando com a vizinha`() {
        val phases = listOf(phase(), phase(PlanPhaseType.PROGRESSION, 6, 10), phase(PlanPhaseType.DELOAD, 1, -40))

        val moved = Periodization.movePhase(phases, 0, 1)

        assertEquals(PlanPhaseType.PROGRESSION, moved[0].type)
        assertEquals(PlanPhaseType.ADAPTATION, moved[1].type)
        assertEquals(phases, Periodization.movePhase(phases, 2, 1))
    }

    @Test
    fun `remove a fase pelo indice`() {
        val phases = listOf(phase(), phase(PlanPhaseType.DELOAD, 1, -40))

        assertEquals(listOf(phase()), Periodization.removePhase(phases, 1))
        assertEquals(phases, Periodization.removePhase(phases, 9))
    }

    @Test
    fun `encadeia as fases a partir da data de inicio`() {
        val timeline = Periodization.phaseTimeline(
            "2026-01-05",
            listOf(phase(weeks = 4), phase(PlanPhaseType.DELOAD, 1, -40)),
        )

        assertEquals(2, timeline.size)
        assertEquals(1, timeline[0].position)
        assertEquals("2026-01-05", timeline[0].startDate)
        assertEquals("2026-02-01", timeline[0].endDate)
        assertEquals(2, timeline[1].position)
        assertEquals("2026-02-02", timeline[1].startDate)
        assertEquals("2026-02-08", timeline[1].endDate)
        assertTrue(Periodization.phaseTimeline("", listOf(phase())).isEmpty())
    }

    @Test
    fun `identifica a fase da semana atual`() {
        val phases = listOf(phase(weeks = 4), phase(PlanPhaseType.PROGRESSION, 6, 10))

        assertEquals(0, Periodization.currentPhaseIndex(phases, 0))
        assertEquals(1, Periodization.currentPhaseIndex(phases, 1))
        assertEquals(1, Periodization.currentPhaseIndex(phases, 4))
        assertEquals(2, Periodization.currentPhaseIndex(phases, 5))
        assertEquals(0, Periodization.currentPhaseIndex(phases, 11))
    }

    @Test
    fun `calcula fim do plano e formata datas`() {
        assertEquals("2026-02-01", Periodization.planEndDate("2026-01-05", 4))
        assertEquals("", Periodization.planEndDate("", 4))
        assertEquals("05/01/2026", Periodization.formatDateBr("2026-01-05"))
        assertEquals("05/01/2026 – 01/02/2026", Periodization.dateRange("2026-01-05", "2026-02-01"))
        assertEquals("05/01/2026", Periodization.dateRange("2026-01-05", ""))
        assertEquals("2026-02-01", Periodization.addDays("2026-01-05", 27))
    }

    @Test
    fun `fase atual so existe em plano ativo`() {
        val phases = listOf(
            PlanPhase(id = 1, type = PlanPhaseType.ADAPTATION, position = 1, durationWeeks = 4),
            PlanPhase(
                id = 2,
                type = PlanPhaseType.PROGRESSION,
                position = 2,
                durationWeeks = 6,
                loadAdjustmentPercent = 10,
            ),
        )
        val plan = TrainingPlan(
            id = 7,
            name = "Hipertrofia",
            startDate = "2026-01-05",
            endDate = "2026-03-15",
            durationWeeks = 10,
            status = PlanStatus.ACTIVE,
            currentWeek = 5,
            phases = phases,
        )

        assertEquals(2, Periodization.currentPhase(plan)?.id)
        assertEquals("2. Progressão · +10% de carga", Periodization.phaseLabel(phases[1]))
        assertNull(Periodization.currentPhase(plan.copy(status = PlanStatus.DRAFT)))
        assertEquals(phases.map(Periodization::toDraft), Periodization.planDraft(plan).phases)
        assertEquals("2026-03-15", Periodization.planEndDate(plan))
    }
}
