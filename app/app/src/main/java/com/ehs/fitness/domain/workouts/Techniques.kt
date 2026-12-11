package com.ehs.fitness.domain.workouts

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Técnicas avançadas de prescrição (drop set, rest-pause e bi-set). As regras
 * ficam aqui, longe das telas e do transporte, e valem para o formulário e para
 * a execução do treino.
 */
object Techniques {
    const val NONE = ""
    const val DROP_SET = "drop_set"
    const val REST_PAUSE = "rest_pause"
    const val BI_SET = "bi_set"

    const val MIN_SETS = 1
    const val MAX_SETS = 5
    const val MIN_DROP_PERCENT = 5
    const val MAX_DROP_PERCENT = 50
    const val MIN_REST_PAUSE_SECONDS = 5
    const val MAX_REST_PAUSE_SECONDS = 60
    const val MIN_REST_PAUSE_REPS = 1
    const val MAX_REST_PAUSE_REPS = 30

    const val DEFAULT_DROP_SETS = 3
    const val DEFAULT_DROP_PERCENT = 20
    const val DEFAULT_REST_PAUSE_SETS = 2
    const val DEFAULT_REST_PAUSE_SECONDS = 15
    const val DEFAULT_REST_PAUSE_REPS = 5

    val options: List<Pair<String, String>> = listOf(
        NONE to "Nenhuma",
        DROP_SET to "Drop set",
        REST_PAUSE to "Rest-pause",
        BI_SET to "Bi-set",
    )

    fun isSupported(technique: String): Boolean = options.any { it.first == technique }

    fun label(technique: String): String = options.firstOrNull { it.first == technique }?.second ?: "Nenhuma"

    fun hasTechnique(technique: String): Boolean =
        technique != NONE && isSupported(technique)

    /** Mini-séries extras depois da última série normal (0 quando não há técnica). */
    fun extraSets(technique: String, techniqueSets: Int): Int = when (technique) {
        DROP_SET, REST_PAUSE -> techniqueSets.coerceIn(MIN_SETS, MAX_SETS)
        else -> 0
    }

    fun defaultSets(technique: String): Int = when (technique) {
        DROP_SET -> DEFAULT_DROP_SETS
        REST_PAUSE -> DEFAULT_REST_PAUSE_SETS
        else -> 0
    }

    /** Preenche os parâmetros ausentes de uma prescrição vinda da API ou do rascunho. */
    fun setsOr(technique: String, value: Int): Int =
        value.takeIf { it > 0 }?.coerceIn(MIN_SETS, MAX_SETS) ?: defaultSets(technique)

    fun dropPercentOr(value: Int): Int =
        value.takeIf { it > 0 }?.coerceIn(MIN_DROP_PERCENT, MAX_DROP_PERCENT) ?: DEFAULT_DROP_PERCENT

    fun restPauseSecondsOr(value: Int): Int =
        value.takeIf { it > 0 }?.coerceIn(MIN_REST_PAUSE_SECONDS, MAX_REST_PAUSE_SECONDS)
            ?: DEFAULT_REST_PAUSE_SECONDS

    fun restPauseRepsOr(value: Int): Int =
        value.takeIf { it > 0 }?.coerceIn(MIN_REST_PAUSE_REPS, MAX_REST_PAUSE_REPS)
            ?: DEFAULT_REST_PAUSE_REPS

    /** Carga do mini-set de drop: reduz o percentual a cada queda, arredondando em 0,5 kg. */
    fun dropLoad(baseLoad: Double?, percent: Int, dropIndex: Int): Double? {
        val base = baseLoad?.takeIf { it > 0.0 } ?: return null
        if (dropIndex <= 0) return base
        val factor = (1.0 - percent.coerceIn(MIN_DROP_PERCENT, MAX_DROP_PERCENT) / 100.0).pow(dropIndex)
        val reduced = base * factor
        return (reduced * 2.0).roundToInt() / 2.0
    }

    /** "Drop set · 3 mini-séries · -20%" usado nas listas e na execução. */
    fun summary(
        technique: String,
        techniqueSets: Int,
        dropPercent: Int,
        restPauseSeconds: Int,
        restPauseReps: Int,
    ): String = when (technique) {
        DROP_SET -> "Drop set · ${extraSets(DROP_SET, techniqueSets)} mini-séries · -${(dropPercent.takeIf { it > 0 } ?: DEFAULT_DROP_PERCENT).coerceIn(MIN_DROP_PERCENT, MAX_DROP_PERCENT)}%"
        REST_PAUSE -> "Rest-pause · ${extraSets(REST_PAUSE, techniqueSets)} mini-séries · " +
            "${(restPauseSeconds.takeIf { it > 0 } ?: DEFAULT_REST_PAUSE_SECONDS).coerceIn(MIN_REST_PAUSE_SECONDS, MAX_REST_PAUSE_SECONDS)}s · " +
            "+${(restPauseReps.takeIf { it > 0 } ?: DEFAULT_REST_PAUSE_REPS).coerceIn(MIN_REST_PAUSE_REPS, MAX_REST_PAUSE_REPS)} reps"
        BI_SET -> "Bi-set"
        else -> ""
    }

    /** Mensagem do primeiro problema da técnica; `null` quando válida. */
    fun validate(
        technique: String,
        techniqueSets: String,
        dropPercent: String,
        restPauseSeconds: String,
        restPauseReps: String,
        techniqueGroup: Int = 0,
    ): String? {
        if (technique == NONE) return null
        if (!isSupported(technique)) return "Técnica avançada inválida."
        return when (technique) {
            DROP_SET -> {
                val sets = techniqueSets.toIntOrNull() ?: return "Informe as mini-séries do drop set."
                val percent = dropPercent.toIntOrNull() ?: return "Informe a redução de carga do drop set."
                when {
                    sets !in MIN_SETS..MAX_SETS -> "O drop set aceita de 1 a 5 mini-séries."
                    percent !in MIN_DROP_PERCENT..MAX_DROP_PERCENT ->
                        "A redução do drop set deve ficar entre 5% e 50%."
                    else -> null
                }
            }
            REST_PAUSE -> {
                val sets = techniqueSets.toIntOrNull() ?: return "Informe as mini-séries do rest-pause."
                val seconds = restPauseSeconds.toIntOrNull() ?: return "Informe o descanso curto do rest-pause."
                val reps = restPauseReps.toIntOrNull() ?: return "Informe as repetições extras do rest-pause."
                when {
                    sets !in MIN_SETS..MAX_SETS -> "O rest-pause aceita de 1 a 5 mini-séries."
                    seconds !in MIN_REST_PAUSE_SECONDS..MAX_REST_PAUSE_SECONDS ->
                        "O descanso do rest-pause deve ficar entre 5 e 60 segundos."
                    reps !in MIN_REST_PAUSE_REPS..MAX_REST_PAUSE_REPS ->
                        "As repetições extras do rest-pause devem ficar entre 1 e 30."
                    else -> null
                }
            }
            BI_SET -> if (techniqueGroup <= 0) "Escolha o par do bi-set." else null
            else -> "Técnica avançada inválida."
        }
    }
}
