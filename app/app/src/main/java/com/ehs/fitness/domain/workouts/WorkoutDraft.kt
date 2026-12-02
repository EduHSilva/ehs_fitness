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
    )

    fun add(drafts: List<ExerciseDraft>, item: ExerciseCatalogItem): List<ExerciseDraft> =
        if (drafts.any { it.exerciseId == item.id }) drafts else drafts + fromCatalog(item)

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
        return null
    }

    fun toExercise(draft: ExerciseDraft): WorkoutExercise {
        val cardio = isCardio(draft.bodyPart)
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
        )
    }

    /** Regra compartilhada com o envio: cardio nunca envia séries/repetições/carga. */
    fun normalize(exercise: WorkoutExercise): WorkoutExercise =
        if (isCardio(exercise.bodyPart)) {
            exercise.copy(series = 1, repetitions = 0, load = null)
        } else {
            exercise.copy(durationSeconds = null)
        }

    private fun String.toDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()

    private val PT_BR = Locale.forLanguageTag("pt-BR")

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase(PT_BR)
            .trim()
}
