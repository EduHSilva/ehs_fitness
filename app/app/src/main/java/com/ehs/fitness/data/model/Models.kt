package com.ehs.fitness.data.model

import java.time.LocalDate

/** Exercício já vinculado a um treino, com as séries prescritas. */
data class WorkoutExercise(
    val exerciseId: Int,
    val name: String,
    val bodyPart: String = "",
    val series: Int = 3,
    val repetitions: Int = 12,
    val load: Double? = null,
    val restSeconds: Int? = null,
    val durationSeconds: Int? = null,
    val notes: String = "",
    /** Técnica avançada prescrita (`Techniques`); vazio = séries normais. */
    val technique: String = "",
    val techniqueSets: Int = 0,
    val dropPercent: Int = 0,
    val restPauseSeconds: Int = 0,
    val restPauseReps: Int = 0,
    val techniqueGroup: Int = 0,
)

data class Workout(
    val id: Int,
    val name: String,
    val dayOfWeek: Int = 0,
    val exercises: List<WorkoutExercise> = emptyList(),
)

/** Dia da agenda semanal: `workoutId` nulo significa descanso. */
data class WeekDay(
    val dayOfWeek: Int,
    val workoutId: Int? = null,
    val name: String = "",
)

data class MealFood(
    val foodId: Int,
    val name: String,
    val quantity: Int = 100,
    val observation: String = "",
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fiber: Double = 0.0,
    /** Medida caseira de referência do catálogo (ex.: "fatia" ≈ 25 g). */
    val portionLabel: String = "",
    val portionGrams: Double = 0.0,
)

data class Meal(
    val id: Int,
    val name: String,
    val hour: String,
    val foods: List<MealFood> = emptyList(),
)

/**
 * Acompanhamento solicitado pelo profissional no web: creatina, treino e meta
 * diária de cardio (em minutos; 0 desativa o registro).
 */
data class TrackingConfig(
    val showCreatine: Boolean = true,
    val showWorkout: Boolean = false,
    val dailyCardio: Double = 0.0,
) {
    val cardioEnabled: Boolean get() = dailyCardio > 0.0
    val enabled: Boolean get() = showCreatine || showWorkout || cardioEnabled
}

/** Registro do próprio dia. */
data class DailyTracking(
    val creatine: Boolean = false,
    val trained: Boolean = false,
    val cardio: Double = 0.0,
)

/** Registro diário com a data, usado no calendário de acompanhamento. */
data class TrackingDay(
    val date: LocalDate,
    val creatine: Boolean = false,
    val trained: Boolean = false,
    val cardio: Double = 0.0,
)

/**
 * Vínculo ativo com o profissional que gerencia o plano do aluno.
 * `domain` é `PERSONAL` (treinos/agenda) ou `NUTRITIONIST` (dieta).
 */
data class ManagedLink(
    val domain: String,
    val professionalName: String,
)

/** Exercício disponível no catálogo para montar um treino. */
data class ExerciseCatalogItem(
    val id: Int,
    val name: String,
    val bodyPart: String = "",
    val custom: Boolean = false,
)

/** Alimento do catálogo (macros por 100 g) usado no formulário de refeição. */
data class FoodOption(
    val id: Int,
    val name: String,
    val calories: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val fiber: Double = 0.0,
    val portionLabel: String = "",
    val portionGrams: Double = 0.0,
)

/** Profissional listado no diretório (`domains`: PERSONAL e/ou NUTRITIONIST). */
data class Professional(
    val id: String,
    val name: String,
    val domains: List<String> = emptyList(),
)

// ---------------------------------------------------------------------------
// Planos de treino (periodização)
// ---------------------------------------------------------------------------

/** Tipo da fase sequencial do macrocliclo. */
enum class PlanPhaseType { ADAPTATION, PROGRESSION, DELOAD }

/** Situação do plano; só o `ACTIVE` vale para a execução. */
enum class PlanStatus { DRAFT, ACTIVE, ENDED }

/** Treino vinculado a uma fase (o plano referencia, não copia). */
data class PlanWorkout(
    val id: Int,
    val name: String,
    val dayOfWeek: Int = 0,
)

data class PlanPhase(
    val id: Int? = null,
    val type: PlanPhaseType,
    val position: Int = 0,
    val durationWeeks: Int = 0,
    val loadAdjustmentPercent: Int = 0,
    val notes: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val workouts: List<PlanWorkout> = emptyList(),
)

/** Plano de periodização com as datas derivadas pela API. */
data class TrainingPlan(
    val id: Int,
    val name: String,
    val startDate: String,
    val endDate: String,
    val durationWeeks: Int,
    val status: PlanStatus,
    val currentWeek: Int = 0,
    val phases: List<PlanPhase> = emptyList(),
)
