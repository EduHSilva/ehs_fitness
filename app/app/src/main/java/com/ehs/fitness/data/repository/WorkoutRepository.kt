package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.core.network.unwrapList
import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.WeekDay
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.data.model.WorkoutExercise
import com.ehs.fitness.data.remote.ExerciseRequest
import com.ehs.fitness.data.remote.SaveWorkoutExerciseRequest
import com.ehs.fitness.data.remote.SaveWorkoutRequest
import com.ehs.fitness.data.remote.UpdateWorkoutLoadRequest
import com.ehs.fitness.data.remote.WorkoutApi
import com.ehs.fitness.domain.workouts.WorkoutDraft

class WorkoutRepository(private val api: WorkoutApi) {
    suspend fun workouts(): List<Workout> =
        api.list().unwrapList().mapNotNull(Mappers::workout)

    suspend fun week(): List<WeekDay> =
        api.week().unwrapList().map(Mappers::weekDay)

    suspend fun catalog(): List<ExerciseCatalogItem> =
        api.exercises().unwrapList().mapNotNull(Mappers::exerciseCatalog)

    suspend fun createWorkout(name: String, exercises: List<WorkoutExercise>) {
        api.create(payload(name, exercises)).unwrap()
    }

    suspend fun updateWorkout(id: Int, name: String, exercises: List<WorkoutExercise>) {
        api.update(id, payload(name, exercises)).unwrap()
    }

    suspend fun deleteWorkout(id: Int) {
        api.delete(id).unwrap()
    }

    suspend fun createExercise(name: String, bodyPart: String): ExerciseCatalogItem {
        val dto = api.createExercise(ExerciseRequest(name.trim(), bodyPart)).unwrap()
        return Mappers.exerciseCatalog(dto) ?: throw IllegalStateException("Exercício não retornado pela API.")
    }

    suspend fun updateExercise(id: Int, name: String, bodyPart: String): ExerciseCatalogItem {
        val dto = api.updateExercise(id, ExerciseRequest(name.trim(), bodyPart)).unwrap()
        return Mappers.exerciseCatalog(dto) ?: throw IllegalStateException("Exercício não retornado pela API.")
    }

    /** Atualiza a carga prescrita de um exercício; usado durante a execução. */
    suspend fun updateLoad(workoutId: Int, exerciseId: Int, load: Double) {
        api.updateLoad(UpdateWorkoutLoadRequest(workoutId, exerciseId, load)).unwrap()
    }

    private fun payload(name: String, exercises: List<WorkoutExercise>) = SaveWorkoutRequest(
        name = name.trim(),
        exercises = exercises.map { exercise ->
            val normalized = WorkoutDraft.normalize(exercise)
            SaveWorkoutExerciseRequest(
                exerciseId = normalized.exerciseId,
                series = normalized.series,
                repetitions = normalized.repetitions,
                load = normalized.load?.takeIf { it > 0.0 },
                restSeconds = normalized.restSeconds?.takeIf { it > 0 },
                durationSeconds = normalized.durationSeconds?.takeIf { it > 0 },
                notes = normalized.notes,
                technique = normalized.technique,
                techniqueSets = normalized.techniqueSets,
                dropPercent = normalized.dropPercent,
                restPauseSeconds = normalized.restPauseSeconds,
                restPauseReps = normalized.restPauseReps,
                techniqueGroup = normalized.techniqueGroup,
            )
        },
    )
}
