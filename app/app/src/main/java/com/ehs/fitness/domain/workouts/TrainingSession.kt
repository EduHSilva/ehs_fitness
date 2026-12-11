package com.ehs.fitness.domain.workouts

import com.ehs.fitness.data.model.Workout
import kotlinx.serialization.Serializable

/** Cópia do exercício do plano feita no início do treino, para sobreviver sem rede. */
@Serializable
data class TrainingExercise(
    val exerciseId: Int,
    val name: String,
    val bodyPart: String = "",
    val series: Int = 3,
    val repetitions: Int = 12,
    val load: Double? = null,
    val restSeconds: Int? = null,
    val durationSeconds: Int? = null,
    val notes: String = "",
    /** Técnica avançada prescrita; vazio = séries normais. */
    val technique: String = "",
    val techniqueSets: Int = 0,
    val dropPercent: Int = 0,
    val restPauseSeconds: Int = 0,
    val restPauseReps: Int = 0,
    val techniqueGroup: Int = 0,
) {
    val rest: Int get() = restSeconds?.coerceAtLeast(0) ?: 0

    /** Cardio é uma etapa única por tempo, nunca séries de repetições. */
    val isCardio: Boolean get() = WorkoutFormat.isCardio(bodyPart)

    val normalSeries: Int get() = series.coerceAtLeast(1)

    /** Mini-séries extras do drop set / rest-pause. */
    val extraSets: Int get() = if (isCardio) 0 else Techniques.extraSets(technique, techniqueSets)

    val totalSeries: Int get() = if (isCardio) 1 else normalSeries + extraSets

    val isBiSet: Boolean get() = technique == Techniques.BI_SET && techniqueGroup > 0

    val techniqueSummary: String
        get() = Techniques.summary(technique, techniqueSets, dropPercent, restPauseSeconds, restPauseReps)

    fun isExtraStep(step: Int): Boolean = !isCardio && extraSets > 0 && step > normalSeries

    /** Número da mini-série (1..extraSets) para o passo informado. */
    fun extraStepNumber(step: Int): Int = (step - normalSeries).coerceIn(1, extraSets.coerceAtLeast(1))

    /** Carga efetiva do passo: drop set reduz a cada mini-série; rest-pause mantém a carga. */
    fun loadForStep(step: Int): Double? =
        if (technique == Techniques.DROP_SET && isExtraStep(step)) {
            Techniques.dropLoad(load, dropPercent, step - normalSeries)
        } else {
            load
        }
}

/**
 * Progresso local de uma execução. O descanso usa o relógio de parede
 * (`restEndsAtMillis`) para continuar contando mesmo se o app for encerrado.
 */
@Serializable
data class TrainingSession(
    val workoutId: Int,
    val workoutName: String,
    val exercises: List<TrainingExercise>,
    val exerciseIndex: Int = 0,
    /** Séries concluídas por posição no plano; a ordem dos exercícios nunca muda. */
    val completedByExercise: Map<Int, Int> = emptyMap(),
    val restEndsAtMillis: Long? = null,
    val startedAtMillis: Long = 0,
    val updatedAtMillis: Long = 0,
) {
    val currentExercise: TrainingExercise? get() = exercises.getOrNull(exerciseIndex)

    val isFinished: Boolean
        get() = currentExercise == null ||
            exercises.indices.all { completedSeriesFor(it) >= exercises[it].totalSeries }

    val currentSeries: Int get() = completedSeriesFor(exerciseIndex) + 1

    val currentStepIsExtra: Boolean
        get() = currentExercise?.isExtraStep(currentSeries) ?: false

    /** Carga exibida na etapa atual (drop set reduz nas mini-séries). */
    val currentLoad: Double? get() = currentExercise?.loadForStep(currentSeries)

    val totalSeries: Int get() = exercises.sumOf { it.totalSeries }

    val completedSeriesOverall: Int
        get() = exercises.indices.sumOf { index ->
            completedSeriesFor(index).coerceAtMost(exercises[index].totalSeries)
        }

    /** Minutos de cardio já concluídos; usado no acompanhamento diário ao encerrar o treino. */
    val completedCardioMinutes: Double
        get() = exercises.indices.sumOf { index ->
            val exercise = exercises[index]
            if (exercise.isCardio && isExerciseDone(index)) {
                (exercise.durationSeconds ?: 0) / 60.0
            } else {
                0.0
            }
        }

    /** Próximo pendente depois do ativo, na ordem do plano; volta ao começo ao chegar no fim. */
    val nextPendingExercise: TrainingExercise?
        get() = nextPendingIndex(exerciseIndex)?.let { exercises[it] }

    /** Par do bi-set do exercício ativo, quando houver. */
    val currentBiSetPartner: TrainingExercise?
        get() = biSetPartnerIndex(exerciseIndex)?.let { exercises[it] }

    /** Próxima etapa: o par do bi-set ou o próximo exercício pendente. */
    val nextStepExercise: TrainingExercise?
        get() {
            val exercise = currentExercise ?: return null
            if (completedSeriesFor(exerciseIndex) >= exercise.totalSeries) return null
            val partner = biSetPartnerIndex(exerciseIndex)
            if (partner != null && !isExerciseDone(partner)) return exercises[partner]
            return nextPendingExercise
        }

    fun completedSeriesFor(index: Int): Int = completedByExercise[index] ?: 0

    fun isExerciseDone(index: Int): Boolean =
        exercises.getOrNull(index)?.let { completedSeriesFor(index) >= it.totalSeries } ?: false

    fun restRemainingMillis(nowMillis: Long): Long =
        (restEndsAtMillis?.minus(nowMillis) ?: 0L).coerceAtLeast(0L)

    fun restRemainingSeconds(nowMillis: Long): Int =
        ((restRemainingMillis(nowMillis) + 999L) / 1000L).toInt()

    fun isResting(nowMillis: Long): Boolean = restRemainingMillis(nowMillis) > 0L

    /** Troca o exercício ativo sem mover nada; o progresso de cada um é preservado. */
    fun selectExercise(index: Int, nowMillis: Long): TrainingSession {
        if (index !in exercises.indices) return this
        if (index == exerciseIndex || isExerciseDone(index)) return this
        return copy(exerciseIndex = index, updatedAtMillis = nowMillis)
    }

    /**
     * Avança uma etapa. O drop set encadeia as mini-séries sem descanso longo;
     * o rest-pause usa o descanso curto antes das repetições extras; o bi-set
     * alterna o par sem descanso e só descansa ao completar os dois.
     */
    fun completeSeries(nowMillis: Long): TrainingSession {
        val exercise = currentExercise ?: return this
        val done = completedSeriesFor(exerciseIndex)
        if (done >= exercise.totalSeries) return this
        val step = done + 1
        val completed = completedByExercise + (exerciseIndex to step)
        val exerciseFinished = step >= exercise.totalSeries
        val partnerIndex = biSetPartnerIndex(exerciseIndex)
        val partnerPending = partnerIndex?.let {
            (completed[it] ?: 0) < exercises[it].totalSeries
        } == true

        val nextIndex: Int?
        val rest: Int
        when {
            partnerIndex != null && partnerPending -> {
                // Alterna sem descanso; quem fecha a rodada do par inicia o descanso.
                nextIndex = partnerIndex
                rest = if (exerciseIndex > partnerIndex) {
                    maxOf(exercise.rest, exercises[partnerIndex].rest)
                } else {
                    0
                }
            }
            !exerciseFinished -> {
                nextIndex = exerciseIndex
                rest = stepRest(exercise, step)
            }
            else -> {
                // Ao completar o par, o descanso é o maior entre os dois exercícios.
                val anchor = if (partnerIndex != null) minOf(exerciseIndex, partnerIndex) else exerciseIndex
                nextIndex = nextPendingIndex(anchor, completed)
                rest = when {
                    nextIndex == null -> 0
                    partnerIndex != null -> maxOf(exercise.rest, exercises[partnerIndex].rest)
                    else -> exercise.rest
                }
            }
        }
        return copy(
            exerciseIndex = nextIndex ?: exerciseIndex,
            completedByExercise = completed,
            restEndsAtMillis = if (rest > 0) nowMillis + rest * 1000L else null,
            updatedAtMillis = nowMillis,
        )
    }

    fun skipRest(nowMillis: Long): TrainingSession =
        copy(restEndsAtMillis = null, updatedAtMillis = nowMillis)

    /** Ajusta a carga do exercício atual; 0 remove a carga prescrita. */
    fun updateLoad(load: Double, nowMillis: Long): TrainingSession {
        val exercise = currentExercise ?: return this
        val safe = load.takeIf { it > 0.0 }
        return copy(
            exercises = exercises.map {
                if (it.exerciseId == exercise.exerciseId) it.copy(load = safe) else it
            },
            updatedAtMillis = nowMillis,
        )
    }

    /** Limpa um descanso que já terminou enquanto o app estava fechado. */
    fun settleRest(nowMillis: Long): TrainingSession =
        if (restEndsAtMillis != null && !isResting(nowMillis)) skipRest(nowMillis) else this

    private fun stepRest(exercise: TrainingExercise, completedStep: Int): Int = when {
        exercise.technique == Techniques.DROP_SET && completedStep >= exercise.normalSeries -> 0
        exercise.technique == Techniques.REST_PAUSE && completedStep >= exercise.normalSeries ->
            Techniques.restPauseSecondsOr(exercise.restPauseSeconds)
        else -> exercise.rest
    }

    private fun biSetPartnerIndex(index: Int): Int? {
        val exercise = exercises.getOrNull(index) ?: return null
        if (!exercise.isBiSet) return null
        return exercises.indices.firstOrNull {
            it != index && exercises[it].isBiSet && exercises[it].techniqueGroup == exercise.techniqueGroup
        }
    }

    private fun nextPendingIndex(after: Int): Int? = nextPendingIndex(after, completedByExercise)

    private fun nextPendingIndex(after: Int, completed: Map<Int, Int>): Int? {
        val forward = exercises.indices.filter { it > after }
        val fromStart = exercises.indices.filter { it < after }
        return (forward + fromStart).firstOrNull { index ->
            (completed[index] ?: 0) < exercises[index].totalSeries
        }
    }

    companion object {
        fun start(workout: Workout, nowMillis: Long): TrainingSession? {
            if (workout.exercises.isEmpty()) return null
            return TrainingSession(
                workoutId = workout.id,
                workoutName = workout.name,
                exercises = workout.exercises.map {
                    TrainingExercise(
                        exerciseId = it.exerciseId,
                        name = it.name,
                        bodyPart = it.bodyPart,
                        series = it.series,
                        repetitions = it.repetitions,
                        load = it.load,
                        restSeconds = it.restSeconds,
                        durationSeconds = it.durationSeconds,
                        notes = it.notes,
                        technique = it.technique,
                        techniqueSets = it.techniqueSets,
                        dropPercent = it.dropPercent,
                        restPauseSeconds = it.restPauseSeconds,
                        restPauseReps = it.restPauseReps,
                        techniqueGroup = it.techniqueGroup,
                    )
                },
                startedAtMillis = nowMillis,
                updatedAtMillis = nowMillis,
            )
        }
    }
}
