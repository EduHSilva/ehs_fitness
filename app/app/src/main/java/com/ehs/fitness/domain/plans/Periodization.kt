package com.ehs.fitness.domain.plans

import com.ehs.fitness.data.model.PlanPhase
import com.ehs.fitness.data.model.PlanPhaseType
import com.ehs.fitness.data.model.PlanStatus
import com.ehs.fitness.data.model.PlanWorkout
import com.ehs.fitness.data.model.TrainingPlan
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Limites espelhados do backend (`fitness/schemas/plan`). */
const val MAX_PLAN_WEEKS = 104
const val MAX_PHASE_WEEKS = 52
const val MAX_PHASES = 12
const val MIN_LOAD_ADJUSTMENT = -60
const val MAX_LOAD_ADJUSTMENT = 50

/** Fase no formulário; o encadeamento e as datas são derivados aqui. */
data class PlanPhaseDraft(
    val type: PlanPhaseType,
    val durationWeeks: Int,
    val loadAdjustmentPercent: Int,
    val notes: String = "",
    val workouts: List<PlanWorkout> = emptyList(),
)

data class PlanDraft(
    val name: String,
    val startDate: String,
    val durationWeeks: Int,
    val phases: List<PlanPhaseDraft>,
)

data class PhaseTimelineItem(
    val phase: PlanPhaseDraft,
    val position: Int,
    val startDate: String,
    val endDate: String,
)

/**
 * Regras puras da periodização (porte de `web/app/features/plans/periodization.ts`):
 * fases sequenciais, encadeamento de datas, rótulos e validação local. A tela e o
 * ViewModel só consomem estas funções.
 */
object Periodization {
    private val ISO_DATE = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val BR_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private data class PhaseTypeInfo(
        val label: String,
        val hint: String,
        val defaultWeeks: Int,
        val defaultLoad: Int,
    )

    /**
     * A adaptação abre o plano, a progressão aumenta a carga e o deload fecha
     * com uma semana leve (redução de 40% a 60% na referência prática).
     */
    private val PHASE_INFO = mapOf(
        PlanPhaseType.ADAPTATION to PhaseTypeInfo(
            label = "Adaptação",
            hint = "Técnica e consistência antes de subir a carga.",
            defaultWeeks = 4,
            defaultLoad = 0,
        ),
        PlanPhaseType.PROGRESSION to PhaseTypeInfo(
            label = "Progressão",
            hint = "Aumento gradual de carga dentro da fase.",
            defaultWeeks = 6,
            defaultLoad = 10,
        ),
        PlanPhaseType.DELOAD to PhaseTypeInfo(
            label = "Deload",
            hint = "Semana leve: reduza de 40% a 60% do volume ou da carga para recuperar.",
            defaultWeeks = 1,
            defaultLoad = -40,
        ),
    )

    val phaseTypeOptions: List<PlanPhaseType> = listOf(
        PlanPhaseType.ADAPTATION,
        PlanPhaseType.PROGRESSION,
        PlanPhaseType.DELOAD,
    )

    fun phaseTypeLabel(type: PlanPhaseType): String = PHASE_INFO.getValue(type).label

    fun phaseTypeHint(type: PlanPhaseType): String = PHASE_INFO.getValue(type).hint

    fun statusLabel(status: PlanStatus): String = when (status) {
        PlanStatus.DRAFT -> "Rascunho"
        PlanStatus.ACTIVE -> "Ativo"
        PlanStatus.ENDED -> "Encerrado"
    }

    /** "+10% de carga", "-40% de carga" ou "Carga base". */
    fun loadAdjustmentLabel(percent: Int): String = when {
        percent == 0 -> "Carga base"
        percent > 0 -> "+$percent% de carga"
        else -> "$percent% de carga"
    }

    fun defaultPhase(type: PlanPhaseType = PlanPhaseType.ADAPTATION): PlanPhaseDraft {
        val info = PHASE_INFO.getValue(type)
        return PlanPhaseDraft(
            type = type,
            durationWeeks = info.defaultWeeks,
            loadAdjustmentPercent = info.defaultLoad,
        )
    }

    /** Plano novo sugerido: adaptação + progressão + deload (13 semanas). */
    fun initialPhases(): List<PlanPhaseDraft> = phaseTypeOptions.map(::defaultPhase)

    fun planDays(weeks: Int): Int = weeks.coerceAtLeast(0) * 7

    fun sumPhaseWeeks(phases: List<PlanPhaseDraft>): Int = phases.sumOf { it.durationWeeks }

    fun addPhase(phases: List<PlanPhaseDraft>, type: PlanPhaseType): List<PlanPhaseDraft> =
        if (phases.size >= MAX_PHASES) phases else phases + defaultPhase(type)

    fun removePhase(phases: List<PlanPhaseDraft>, index: Int): List<PlanPhaseDraft> {
        if (index !in phases.indices) return phases
        return phases.filterIndexed { position, _ -> position != index }
    }

    /** Move a fase trocando com a vizinha; usada para ajustar a ordem enviada. */
    fun movePhase(phases: List<PlanPhaseDraft>, index: Int, offset: Int): List<PlanPhaseDraft> {
        val target = index + offset
        if (index !in phases.indices || target !in phases.indices) return phases
        return phases.toMutableList().apply {
            val moved = removeAt(index)
            add(target, moved)
        }
    }

    /** Troca o tipo e volta o ajuste típico do tipo (evita deload com carga base). */
    fun changePhaseType(phases: List<PlanPhaseDraft>, index: Int, type: PlanPhaseType): List<PlanPhaseDraft> =
        phases.mapIndexed { position, phase ->
            if (position != index) phase else phase.copy(
                type = type,
                loadAdjustmentPercent = defaultPhase(type).loadAdjustmentPercent,
            )
        }

    /** Vincula/desvincula um treino da fase sem duplicar ids. */
    fun toggleWorkout(
        phases: List<PlanPhaseDraft>,
        index: Int,
        workout: PlanWorkout,
    ): List<PlanPhaseDraft> = phases.mapIndexed { position, phase ->
        if (position != index) return@mapIndexed phase
        val linked = phase.workouts.any { it.id == workout.id }
        phase.copy(
            workouts = if (linked) {
                phase.workouts.filterNot { it.id == workout.id }
            } else {
                (phase.workouts + workout).distinctBy { it.id }
            },
        )
    }

    fun hasWorkout(phases: List<PlanPhaseDraft>, index: Int, workoutId: Int): Boolean =
        phases.getOrNull(index)?.workouts?.any { it.id == workoutId } == true

    fun updatePhase(
        phases: List<PlanPhaseDraft>,
        index: Int,
        transform: (PlanPhaseDraft) -> PlanPhaseDraft,
    ): List<PlanPhaseDraft> = phases.mapIndexed { position, phase ->
        if (position == index) transform(phase) else phase
    }

    // -----------------------------------------------------------------------
    // Datas (ISO `YYYY-MM-DD`), calculadas no fuso de negócio.
    // -----------------------------------------------------------------------
    private val businessZone: ZoneId = runCatching { ZoneId.of("America/Sao_Paulo") }
        .getOrDefault(ZoneId.systemDefault())

    fun parseIsoDate(value: String): LocalDate? {
        if (!ISO_DATE.matches(value)) return null
        return runCatching { LocalDate.parse(value) }.getOrNull()
    }

    fun addDays(value: String, days: Int): String {
        val date = parseIsoDate(value) ?: return value
        return date.plusDays(days.toLong()).toString()
    }

    fun todayIso(today: LocalDate = LocalDate.now(businessZone)): String = today.toString()

    /** Último dia (inclusivo) do plano; vazio quando a data de início é inválida. */
    fun planEndDate(startDate: String, weeks: Int): String {
        if (parseIsoDate(startDate) == null) return ""
        return addDays(startDate, planDays(weeks) - 1)
    }

    fun formatDateBr(value: String): String {
        val date = parseIsoDate(value) ?: return value
        return date.format(BR_DATE)
    }

    /** Vigência no formato "01/01/2026 – 31/03/2026". */
    fun dateRange(startDate: String, endDate: String): String {
        val start = formatDateBr(startDate)
        val end = formatDateBr(endDate)
        return when {
            start.isBlank() && end.isBlank() -> ""
            end.isBlank() -> start
            else -> "$start – $end"
        }
    }

    /**
     * Encadeia as fases a partir da data de início: cada fase começa no dia
     * seguinte ao fim da anterior, como o backend calcula na resposta.
     */
    fun phaseTimeline(startDate: String, phases: List<PlanPhaseDraft>): List<PhaseTimelineItem> {
        if (parseIsoDate(startDate) == null) return emptyList()
        val timeline = mutableListOf<PhaseTimelineItem>()
        var cursor = startDate
        phases.forEachIndexed { index, phase ->
            val weeks = phase.durationWeeks.coerceAtLeast(0)
            val endDate = if (weeks > 0) addDays(cursor, planDays(weeks) - 1) else cursor
            timeline += PhaseTimelineItem(
                phase = phase,
                position = index + 1,
                startDate = cursor,
                endDate = endDate,
            )
            cursor = addDays(endDate, 1)
        }
        return timeline
    }

    /** Posição (1..) da fase da semana atual; 0 quando não há fase correspondente. */
    fun currentPhaseIndex(phases: List<PlanPhaseDraft>, currentWeek: Int): Int {
        if (currentWeek < 1) return 0
        var week = 0
        phases.forEachIndexed { index, phase ->
            week += phase.durationWeeks
            if (currentWeek <= week) return index + 1
        }
        return 0
    }

    fun toDraft(phase: PlanPhase): PlanPhaseDraft = PlanPhaseDraft(
        type = phase.type,
        durationWeeks = phase.durationWeeks,
        loadAdjustmentPercent = phase.loadAdjustmentPercent,
        notes = phase.notes,
        workouts = phase.workouts,
    )

    fun planDraft(plan: TrainingPlan): PlanDraft = PlanDraft(
        name = plan.name,
        startDate = plan.startDate,
        durationWeeks = plan.durationWeeks,
        phases = plan.phases.map(::toDraft),
    )

    /** Fase corrente do plano recebido da API (`null` fora de um plano ativo). */
    fun currentPhase(plan: TrainingPlan): PlanPhase? {
        if (plan.status != PlanStatus.ACTIVE) return null
        val position = currentPhaseIndex(plan.phases.map(::toDraft), plan.currentWeek)
        return plan.phases.firstOrNull { it.position == position }
    }

    /** "3. Deload · -40% de carga" para o resumo da lista. */
    fun phaseLabel(phase: PlanPhase): String = buildString {
        if (phase.position > 0) append("${phase.position}. ")
        append(phaseTypeLabel(phase.type))
        append(" · ")
        append(loadAdjustmentLabel(phase.loadAdjustmentPercent))
    }

    fun planEndDate(plan: TrainingPlan): String =
        plan.endDate.ifBlank { planEndDate(plan.startDate, plan.durationWeeks) }

    fun timelineOf(plan: TrainingPlan): List<PhaseTimelineItem> =
        phaseTimeline(plan.startDate, plan.phases.map(::toDraft))

    // -----------------------------------------------------------------------
    // Validação local (o backend repete as mesmas regras com 400)
    // -----------------------------------------------------------------------

    /** Mensagem do primeiro impedimento; `null` quando o plano pode ser salvo. */
    fun validate(draft: PlanDraft): String? {
        val name = draft.name.trim()
        if (name.isEmpty()) return "Informe o nome do plano."
        if (name.length > 120) return "O nome do plano deve ter no máximo 120 caracteres."
        if (parseIsoDate(draft.startDate) == null) return "Informe a data de início."
        if (draft.durationWeeks !in 1..MAX_PLAN_WEEKS) {
            return "A duração deve ficar entre 1 e $MAX_PLAN_WEEKS semanas."
        }
        if (draft.phases.isEmpty()) return "Adicione pelo menos uma fase."
        if (draft.phases.size > MAX_PHASES) return "Use no máximo $MAX_PHASES fases."

        draft.phases.forEachIndexed { index, phase ->
            val label = phaseTypeLabel(phase.type)
            val position = index + 1
            if (phase.durationWeeks !in 1..MAX_PHASE_WEEKS) {
                return "Fase $position ($label): a duração deve ficar entre 1 e $MAX_PHASE_WEEKS semanas."
            }
            if (phase.loadAdjustmentPercent !in MIN_LOAD_ADJUSTMENT..MAX_LOAD_ADJUSTMENT) {
                return "Fase $position ($label): o ajuste de carga deve ficar entre " +
                    "$MIN_LOAD_ADJUSTMENT% e +$MAX_LOAD_ADJUSTMENT%."
            }
            if (phase.type == PlanPhaseType.DELOAD && phase.loadAdjustmentPercent >= 0) {
                return "Fase $position ($label): o deload precisa de ajuste de carga negativo."
            }
            if (phase.type != PlanPhaseType.DELOAD && phase.loadAdjustmentPercent < 0) {
                return "Fase $position ($label): só o deload reduz a carga."
            }
            if (phase.workouts.map { it.id }.toSet().size != phase.workouts.size) {
                return "Fase $position ($label): cada treino pode aparecer uma vez por fase."
            }
        }

        val total = sumPhaseWeeks(draft.phases)
        if (total != draft.durationWeeks) {
            return "A soma das fases ($total semanas) deve ser igual à duração (${draft.durationWeeks} semanas)."
        }
        return null
    }
}
