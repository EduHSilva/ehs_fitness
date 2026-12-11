package com.ehs.fitness.domain.workouts

import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.WorkoutExercise
import java.text.Normalizer
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Rascunho de exercício usado no formulário do app. Os campos numéricos ficam
 * como texto para permitir edição livre; a validação e a conversão para o
 * modelo acontecem aqui, longe da tela.
 */
data class ExerciseDraft(
    val exerciseId: Int,
    val name: String,
    val bodyPart: String = "",
    val series: String = "3",
    val repetitions: String = "12",
    val load: String = "",
    val rest: String = "",
    val minutes: String = "",
    val notes: String = "",
    /** Técnica avançada (`Techniques`); cardio nunca recebe técnica. */
    val technique: String = Techniques.NONE,
    val techniqueSets: String = "",
    val dropPercent: String = "",
    val restPauseSeconds: String = "",
    val restPauseReps: String = "",
    /** Grupo do bi-set; 0 = exercício sem par. */
    val techniqueGroup: Int = 0,
)

object WorkoutDraft {
    const val CARDIO = "cardio"

    fun isCardio(bodyPart: String?): Boolean = WorkoutFormat.isCardio(bodyPart)

    fun fromCatalog(item: ExerciseCatalogItem): ExerciseDraft =
        if (isCardio(item.bodyPart)) {
            ExerciseDraft(
                exerciseId = item.id,
                name = item.name,
                bodyPart = item.bodyPart,
                series = "1",
                repetitions = "0",
                minutes = "10",
            )
        } else {
            ExerciseDraft(exerciseId = item.id, name = item.name, bodyPart = item.bodyPart)
        }

    fun fromExercise(exercise: WorkoutExercise): ExerciseDraft = ExerciseDraft(
        exerciseId = exercise.exerciseId,
        name = exercise.name,
        bodyPart = exercise.bodyPart,
        series = exercise.series.toString(),
        repetitions = exercise.repetitions.toString(),
        load = exercise.load?.takeIf { it > 0.0 }?.let(WorkoutFormat::formatDecimal) ?: "",
        rest = exercise.restSeconds?.takeIf { it > 0 }?.toString() ?: "",
        minutes = exercise.durationSeconds?.takeIf { it > 0 }
            ?.let { (it / 60.0).roundToInt().coerceAtLeast(1).toString() }
            ?: "",
        notes = exercise.notes,
        technique = exercise.technique.takeIf { Techniques.isSupported(it) } ?: Techniques.NONE,
        techniqueSets = exercise.techniqueSets.takeIf { it > 0 }?.toString() ?: "",
        dropPercent = exercise.dropPercent.takeIf { it > 0 }?.toString() ?: "",
        restPauseSeconds = exercise.restPauseSeconds.takeIf { it > 0 }?.toString() ?: "",
        restPauseReps = exercise.restPauseReps.takeIf { it > 0 }?.toString() ?: "",
        techniqueGroup = exercise.techniqueGroup,
    )

    fun add(drafts: List<ExerciseDraft>, item: ExerciseCatalogItem): List<ExerciseDraft> =
        if (drafts.any { it.exerciseId == item.id }) drafts else drafts + fromCatalog(item)

    /** Remove o exercício e desfaz o pareamento do bi-set que o usava. */
    fun remove(drafts: List<ExerciseDraft>, exerciseId: Int): List<ExerciseDraft> {
        val partnerId = biSetPartnerId(drafts, exerciseId)
        return drafts
            .filterNot { it.exerciseId == exerciseId }
            .map { if (partnerId != null && it.exerciseId == partnerId) withTechnique(it, Techniques.NONE) else it }
    }

    /** Aplica a técnica ao exercício e limpa o par/parâmetros que deixaram de valer. */
    fun applyTechnique(
        drafts: List<ExerciseDraft>,
        exerciseId: Int,
        technique: String,
    ): List<ExerciseDraft> {
        val draft = drafts.firstOrNull { it.exerciseId == exerciseId } ?: return drafts
        if (isCardio(draft.bodyPart)) return drafts
        val next = technique.takeIf { Techniques.isSupported(it) } ?: Techniques.NONE
        val partnerId = biSetPartnerId(drafts, exerciseId)
        return drafts.map { item ->
            when {
                item.exerciseId == exerciseId -> withTechnique(item, next)
                partnerId != null && item.exerciseId == partnerId && next != Techniques.BI_SET ->
                    withTechnique(item, Techniques.NONE)
                else -> item
            }
        }
    }

    fun biSetPartnerId(drafts: List<ExerciseDraft>, exerciseId: Int): Int? {
        val exercise = drafts.firstOrNull { it.exerciseId == exerciseId } ?: return null
        if (exercise.technique != Techniques.BI_SET || exercise.techniqueGroup <= 0) return null
        return drafts.firstOrNull {
            it.exerciseId != exerciseId &&
                it.technique == Techniques.BI_SET &&
                it.techniqueGroup == exercise.techniqueGroup
        }?.exerciseId
    }

    fun biSetCandidates(drafts: List<ExerciseDraft>, exerciseId: Int): List<ExerciseDraft> =
        drafts.filter { it.exerciseId != exerciseId && !isCardio(it.bodyPart) }

    /** Pareia dois exercícios de musculação; o grupo é renumerado ao salvar. */
    fun pairBiSet(drafts: List<ExerciseDraft>, exerciseId: Int, partnerId: Int): List<ExerciseDraft> {
        if (exerciseId == partnerId) return drafts
        val first = drafts.firstOrNull { it.exerciseId == exerciseId } ?: return drafts
        val partner = drafts.firstOrNull { it.exerciseId == partnerId } ?: return drafts
        if (isCardio(first.bodyPart) || isCardio(partner.bodyPart)) return drafts
        val oldFirstPartner = biSetPartnerId(drafts, exerciseId)
        val oldPartnerPartner = biSetPartnerId(drafts, partnerId)
        val group = drafts.maxOf { it.techniqueGroup }.coerceAtLeast(0) + 1
        return drafts.map { item ->
            when {
                item.exerciseId == exerciseId || item.exerciseId == partnerId ->
                    withTechnique(item, Techniques.BI_SET).copy(techniqueGroup = group)
                item.exerciseId == oldFirstPartner || item.exerciseId == oldPartnerPartner ->
                    withTechnique(item, Techniques.NONE)
                else -> item
            }
        }
    }

    /** Renumera os grupos de bi-set em sequência para o payload ficar estável. */
    fun normalizeGroups(drafts: List<ExerciseDraft>): List<ExerciseDraft> {
        val remap = mutableMapOf<Int, Int>()
        var next = 1
        return drafts.map { draft ->
            if (draft.technique != Techniques.BI_SET || draft.techniqueGroup <= 0) {
                return@map draft.copy(techniqueGroup = 0)
            }
            val group = remap.getOrPut(draft.techniqueGroup) { next++ }
            draft.copy(techniqueGroup = group)
        }
    }

    private fun withTechnique(draft: ExerciseDraft, technique: String): ExerciseDraft {
        val keep = draft.technique == technique
        return when (technique) {
            Techniques.DROP_SET -> draft.copy(
                technique = technique,
                techniqueSets = if (keep) draft.techniqueSets else Techniques.DEFAULT_DROP_SETS.toString(),
                dropPercent = if (keep) draft.dropPercent else Techniques.DEFAULT_DROP_PERCENT.toString(),
                restPauseSeconds = "",
                restPauseReps = "",
                techniqueGroup = 0,
            )
            Techniques.REST_PAUSE -> draft.copy(
                technique = technique,
                techniqueSets = if (keep) draft.techniqueSets else Techniques.DEFAULT_REST_PAUSE_SETS.toString(),
                dropPercent = "",
                restPauseSeconds = if (keep) draft.restPauseSeconds else Techniques.DEFAULT_REST_PAUSE_SECONDS.toString(),
                restPauseReps = if (keep) draft.restPauseReps else Techniques.DEFAULT_REST_PAUSE_REPS.toString(),
                techniqueGroup = 0,
            )
            else -> draft.copy(
                technique = technique,
                techniqueSets = "",
                dropPercent = "",
                restPauseSeconds = "",
                restPauseReps = "",
                techniqueGroup = 0,
            )
        }
    }

    fun move(drafts: List<ExerciseDraft>, index: Int, offset: Int): List<ExerciseDraft> {
        val target = index + offset
        if (index !in drafts.indices || target !in drafts.indices) return drafts
        return drafts.toMutableList().apply {
            val moved = removeAt(index)
            add(target, moved)
        }
    }

    /** Busca do catálogo por nome (sem acento) e grupo muscular. */
    fun filterCatalog(
        catalog: List<ExerciseCatalogItem>,
        query: String,
        bodyPart: String,
    ): List<ExerciseCatalogItem> {
        val term = normalize(query)
        return catalog.filter { item ->
            (bodyPart.isBlank() || item.bodyPart.equals(bodyPart, ignoreCase = true)) &&
                (term.isEmpty() || normalize(item.name).contains(term))
        }
    }

    /** Mensagem do primeiro impedimento; `null` quando o rascunho pode ser salvo. */
    fun validate(name: String, exercises: List<ExerciseDraft>): String? {
        if (name.isBlank()) return "Informe o nome do treino."
        if (exercises.isEmpty()) return "Adicione pelo menos um exercício."
        if (exercises.any { isCardio(it.bodyPart) && (it.minutes.toIntOrNull() ?: 0) <= 0 }) {
            return "Informe a duração dos exercícios de cardio."
        }
        if (exercises.any { draft ->
                !isCardio(draft.bodyPart) &&
                    ((draft.series.toIntOrNull() ?: 0) <= 0 || (draft.repetitions.toIntOrNull() ?: 0) <= 0)
            }
        ) {
            return "Séries e repetições devem ser maiores que zero."
        }
        for (draft in exercises) {
            if (isCardio(draft.bodyPart)) {
                if (draft.technique != Techniques.NONE) return "Cardio não recebe técnica avançada."
                continue
            }
            val error = Techniques.validate(
                draft.technique,
                draft.techniqueSets,
                draft.dropPercent,
                draft.restPauseSeconds,
                draft.restPauseReps,
                draft.techniqueGroup,
            )
            if (error != null) return error
        }
        val groups = mutableMapOf<Int, Int>()
        for (draft in exercises) {
            if (draft.technique != Techniques.BI_SET) continue
            groups[draft.techniqueGroup] = (groups[draft.techniqueGroup] ?: 0) + 1
        }
        if (groups.values.any { it != 2 }) return "Cada bi-set precisa de exatamente dois exercícios."
        return null
    }

    fun toExercise(draft: ExerciseDraft): WorkoutExercise {
        val cardio = isCardio(draft.bodyPart)
        val technique = if (cardio) {
            Techniques.NONE
        } else {
            draft.technique.takeIf { Techniques.isSupported(it) } ?: Techniques.NONE
        }
        return WorkoutExercise(
            exerciseId = draft.exerciseId,
            name = draft.name,
            bodyPart = draft.bodyPart,
            series = if (cardio) 1 else draft.series.toIntOrNull()?.takeIf { it > 0 } ?: 3,
            repetitions = if (cardio) 0 else draft.repetitions.toIntOrNull()?.takeIf { it > 0 } ?: 12,
            load = if (cardio) null else draft.load.toDecimal()?.takeIf { it > 0.0 },
            restSeconds = draft.rest.toIntOrNull()?.takeIf { it > 0 },
            durationSeconds = if (cardio) {
                draft.minutes.toIntOrNull()?.takeIf { it > 0 }?.times(60)
            } else {
                null
            },
            notes = draft.notes.trim(),
            technique = technique,
            techniqueSets = when (technique) {
                Techniques.DROP_SET, Techniques.REST_PAUSE ->
                    Techniques.setsOr(technique, draft.techniqueSets.toIntOrNull() ?: 0)
                else -> 0
            },
            dropPercent = if (technique == Techniques.DROP_SET) {
                Techniques.dropPercentOr(draft.dropPercent.toIntOrNull() ?: 0)
            } else {
                0
            },
            restPauseSeconds = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseSecondsOr(draft.restPauseSeconds.toIntOrNull() ?: 0)
            } else {
                0
            },
            restPauseReps = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseRepsOr(draft.restPauseReps.toIntOrNull() ?: 0)
            } else {
                0
            },
            techniqueGroup = if (technique == Techniques.BI_SET) draft.techniqueGroup else 0,
        )
    }

    /** Regra compartilhada com o envio: cardio nunca envia séries/repetições/carga/técnica. */
    fun normalize(exercise: WorkoutExercise): WorkoutExercise {
        if (isCardio(exercise.bodyPart)) {
            return exercise.copy(
                series = 1,
                repetitions = 0,
                load = null,
                technique = Techniques.NONE,
                techniqueSets = 0,
                dropPercent = 0,
                restPauseSeconds = 0,
                restPauseReps = 0,
                techniqueGroup = 0,
            )
        }
        val technique = exercise.technique.takeIf { Techniques.isSupported(it) } ?: Techniques.NONE
        return exercise.copy(
            durationSeconds = null,
            technique = technique,
            techniqueSets = when (technique) {
                Techniques.DROP_SET, Techniques.REST_PAUSE ->
                    Techniques.setsOr(technique, exercise.techniqueSets)
                else -> 0
            },
            dropPercent = if (technique == Techniques.DROP_SET) {
                Techniques.dropPercentOr(exercise.dropPercent)
            } else {
                0
            },
            restPauseSeconds = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseSecondsOr(exercise.restPauseSeconds)
            } else {
                0
            },
            restPauseReps = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseRepsOr(exercise.restPauseReps)
            } else {
                0
            },
            techniqueGroup = if (technique == Techniques.BI_SET) exercise.techniqueGroup else 0,
        )
    }

    private fun String.toDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()

    private val PT_BR = Locale.forLanguageTag("pt-BR")

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(PT_BR)
            .trim()
}
