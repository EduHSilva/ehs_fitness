package com.ehs.fitness.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Autenticação (serviço users)
// ---------------------------------------------------------------------------

@Serializable
data class LoginRequest(
    val email: String? = null,
    val password: String? = null,
    val tokenGmail: String? = null,
    val app: String,
)

@Serializable
data class LoginDto(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val token: String? = null,
    val roles: List<String> = emptyList(),
    val apps: List<String> = emptyList(),
    val cpf: String? = null,
    val googleLinked: Boolean = false,
    val googleEmail: String? = null,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val username: String,
    val password: String,
    val cpf: String,
    val role: String,
    val tokenGmail: String? = null,
)

@Serializable
data class GoogleLinkRequest(val tokenGmail: String)

@Serializable
data class RegisterDto(
    val id: String = "",
    val email: String = "",
    val username: String = "",
    val status: String = "",
    val roles: List<String> = emptyList(),
)

@Serializable
data class UpdateUserRequest(val username: String)

// ---------------------------------------------------------------------------
// Treinos (serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class ExerciseDto(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("body_part") val bodyPart: String? = null,
    val target: String? = null,
    val instructions: String? = null,
    val load: Double? = null,
    val series: Int? = null,
    val repetitions: Int? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    val notes: String? = null,
    val custom: Boolean? = null,
    val technique: String? = null,
    @SerialName("technique_sets") val techniqueSets: Int? = null,
    @SerialName("drop_percent") val dropPercent: Int? = null,
    @SerialName("rest_pause_seconds") val restPauseSeconds: Int? = null,
    @SerialName("rest_pause_reps") val restPauseReps: Int? = null,
    @SerialName("technique_group") val techniqueGroup: Int? = null,
)

@Serializable
data class SaveWorkoutRequest(
    val name: String,
    val exercises: List<SaveWorkoutExerciseRequest>,
)

@Serializable
data class SaveWorkoutExerciseRequest(
    @SerialName("exercise_id") val exerciseId: Int,
    val series: Int,
    val repetitions: Int,
    val load: Double? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    @SerialName("duration_seconds") val durationSeconds: Int? = null,
    val notes: String = "",
    val technique: String = "",
    @SerialName("technique_sets") val techniqueSets: Int = 0,
    @SerialName("drop_percent") val dropPercent: Int = 0,
    @SerialName("rest_pause_seconds") val restPauseSeconds: Int = 0,
    @SerialName("rest_pause_reps") val restPauseReps: Int = 0,
    @SerialName("technique_group") val techniqueGroup: Int = 0,
)

@Serializable
data class ExerciseRequest(
    val name: String,
    @SerialName("body_part") val bodyPart: String,
)

@Serializable
data class WorkoutDto(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("dayOfWeek") val dayOfWeek: Int? = null,
    val exercises: List<ExerciseDto>? = null,
)

@Serializable
data class WorkoutWeekDayDto(
    val dayOfWeek: Int = 0,
    val workoutId: Int? = null,
    val name: String? = null,
)

@Serializable
data class UpdateWorkoutLoadRequest(
    @SerialName("workout_id") val workoutId: Int,
    @SerialName("exercise_id") val exerciseId: Int,
    val load: Double,
)

// ---------------------------------------------------------------------------
// Registro de treino do dia (upsert diário + deltas de carga)
// ---------------------------------------------------------------------------

@Serializable
data class WorkoutLogDto(
    val id: Int? = null,
    @SerialName("eventDate") val eventDate: String? = null,
    @SerialName("workout_id") val workoutId: Int? = null,
    @SerialName("workout_name") val workoutName: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    @SerialName("cardio_minutes") val cardioMinutes: Double = 0.0,
    val notes: String = "",
)

@Serializable
data class UpsertWorkoutLogRequest(
    @SerialName("workout_id") val workoutId: Int,
    val date: String? = null,
    @SerialName("cardio_minutes") val cardioMinutes: Double? = null,
    val notes: String? = null,
)

@Serializable
data class LoadChangeDto(
    val id: Int? = null,
    val created: Boolean = false,
    @SerialName("eventDate") val eventDate: String? = null,
    @SerialName("workout_id") val workoutId: Int? = null,
    @SerialName("exercise_id") val exerciseId: Int? = null,
    val load: Double = 0.0,
)

@Serializable
data class CreateLoadChangeRequest(
    @SerialName("workout_id") val workoutId: Int,
    @SerialName("exercise_id") val exerciseId: Int,
    val load: Double,
    val date: String? = null,
)

// ---------------------------------------------------------------------------
// Vínculos com profissionais (serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class MyLinkDto(
    @SerialName("link_id") val linkId: Int? = null,
    val domain: String? = null,
    @SerialName("professional_id") val professionalId: String? = null,
    @SerialName("professional_name") val professionalName: String? = null,
    val goal: String? = null,
)

// ---------------------------------------------------------------------------
// Acompanhamento diário (serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class UserConfigDto(
    val id: Int? = null,
    val showCreatine: Boolean = true,
    val dailyCardio: Double = 0.0,
    val showWorkout: Boolean = false,
)

@Serializable
data class HistoryDto(
    val id: Int? = null,
    val eventDate: String? = null,
    val creatine: Boolean = false,
    /** Total de cardio do dia (manual + Strava). */
    val cardio: Double = 0.0,
    val manualCardio: Double? = null,
    val stravaCardio: Double? = null,
    val trained: Boolean = false,
)

@Serializable
data class UpdateHistoryRequest(
    val creatine: Boolean? = null,
    val cardio: Double? = null,
    val trained: Boolean? = null,
)

// ---------------------------------------------------------------------------
// Strava (serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class StravaStatusDto(
    val configured: Boolean = false,
    val connected: Boolean = false,
    val athleteId: Long? = null,
    val athleteName: String? = null,
    val scope: String? = null,
    val connectedAt: String? = null,
    val lastSyncedAt: String? = null,
)

@Serializable
data class StravaConnectDto(
    val authorizeUrl: String? = null,
    val expiresAt: String? = null,
)

@Serializable
data class StravaSyncDto(
    val imported: Int = 0,
    val updated: Int = 0,
    val totalSynced: Int = 0,
    val datesAffected: List<String> = emptyList(),
    val totalStravaCardio: Double = 0.0,
)

@Serializable
data class StravaDisconnectDto(
    val disconnected: Boolean = false,
)

// ---------------------------------------------------------------------------
// Alimentação (serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class FoodDto(
    val id: Int? = null,
    val name: String? = null,
    val calories: Double? = null,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val fiber: Double? = null,
    @SerialName("portion_label") val portionLabel: String? = null,
    @SerialName("portion_grams") val portionGrams: Double? = null,
)

@Serializable
data class SaveMealRequest(
    val name: String,
    val hour: String,
    val foods: List<MealFoodRequest>,
)

@Serializable
data class MealFoodRequest(
    @SerialName("food_id") val foodId: Int,
    val quantity: Int,
    val observation: String,
)

@Serializable
data class ProfessionalDto(
    val id: String = "",
    val name: String = "",
    val domains: List<String> = emptyList(),
)

@Serializable
data class MealFoodDto(
    @SerialName("tag_id") val tagId: Int? = null,
    @SerialName("food_id") val foodId: Int? = null,
    @SerialName("food_name") val foodName: String? = null,
    val name: String? = null,
    val food: FoodDto? = null,
    val quantity: Int? = null,
    val observation: String? = null,
    val obs: String? = null,
    val calories: Double? = null,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val fiber: Double? = null,
    @SerialName("portion_label") val portionLabel: String? = null,
    @SerialName("portion_grams") val portionGrams: Double? = null,
)

@Serializable
data class MealDto(
    val id: Int? = null,
    val name: String? = null,
    val hour: String? = null,
    val foods: List<MealFoodDto>? = null,
)

// ---------------------------------------------------------------------------
// Planos de treino (periodização — serviço fitness)
// ---------------------------------------------------------------------------

@Serializable
data class PlanWorkoutDto(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("dayOfWeek") val dayOfWeek: Int? = null,
)

@Serializable
data class PlanPhaseDto(
    val id: Int? = null,
    val type: String? = null,
    val position: Int? = null,
    @SerialName("duration_weeks") val durationWeeks: Int = 0,
    @SerialName("load_adjustment_percent") val loadAdjustmentPercent: Int = 0,
    val notes: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    val workouts: List<PlanWorkoutDto>? = null,
)

@Serializable
data class PlanDto(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("student_id") val studentId: String? = null,
    @SerialName("author_id") val authorId: String? = null,
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("duration_weeks") val durationWeeks: Int = 0,
    val status: String? = null,
    @SerialName("current_week") val currentWeek: Int = 0,
    @SerialName("ended_at") val endedAt: String? = null,
    val phases: List<PlanPhaseDto>? = null,
)

@Serializable
data class SavePlanRequest(
    val name: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("duration_weeks") val durationWeeks: Int,
    val phases: List<SavePlanPhaseRequest>,
)

@Serializable
data class SavePlanPhaseRequest(
    val type: String,
    @SerialName("duration_weeks") val durationWeeks: Int,
    @SerialName("load_adjustment_percent") val loadAdjustmentPercent: Int,
    val notes: String,
    @SerialName("workout_ids") val workoutIds: List<Int>,
)

// ---------------------------------------------------------------------------
// Assinatura do Fitness (serviço payments)
// ---------------------------------------------------------------------------

@Serializable
data class AppEntitlementDto(
    val plan: String? = null,
    val features: Map<String, Boolean> = emptyMap(),
    val limits: Map<String, Int?> = emptyMap(),
)

@Serializable
data class SubscriptionSummaryDto(
    val planCode: String? = null,
    val planName: String? = null,
    val cycle: String? = null,
    val status: String? = null,
    val currentPeriodStart: String? = null,
    val currentPeriodEnd: String? = null,
    val graceUntil: String? = null,
    val cancelAtPeriodEnd: Boolean = false,
    val trialEnd: String? = null,
)

@Serializable
data class SubscriptionMeDto(
    val userId: String? = null,
    val admin: Boolean = false,
    val subscription: SubscriptionSummaryDto? = null,
    val apps: Map<String, AppEntitlementDto> = emptyMap(),
)
