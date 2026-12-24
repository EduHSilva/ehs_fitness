package com.ehs.fitness.data.mappers

import com.ehs.fitness.data.model.DailyTracking
import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import com.ehs.fitness.data.model.PlanPhase
import com.ehs.fitness.data.model.PlanPhaseType
import com.ehs.fitness.data.model.PlanStatus
import com.ehs.fitness.data.model.PlanWorkout
import com.ehs.fitness.data.model.Professional
import com.ehs.fitness.data.model.StravaConnect
import com.ehs.fitness.data.model.StravaStatus
import com.ehs.fitness.data.model.SubscriptionOverview
import com.ehs.fitness.data.model.SubscriptionSummary
import com.ehs.fitness.data.model.StravaSyncResult
import com.ehs.fitness.data.model.TrackingConfig
import com.ehs.fitness.data.model.TrackingDay
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.data.model.WeekDay
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.data.model.WorkoutExercise
import com.ehs.fitness.data.remote.ExerciseDto
import com.ehs.fitness.data.remote.FoodDto
import com.ehs.fitness.data.remote.HistoryDto
import com.ehs.fitness.data.remote.MealDto
import com.ehs.fitness.data.remote.MealFoodDto
import com.ehs.fitness.data.remote.MyLinkDto
import com.ehs.fitness.data.remote.PlanDto
import com.ehs.fitness.data.remote.PlanPhaseDto
import com.ehs.fitness.data.remote.PlanWorkoutDto
import com.ehs.fitness.data.remote.ProfessionalDto
import com.ehs.fitness.data.remote.SavePlanPhaseRequest
import com.ehs.fitness.data.remote.SavePlanRequest
import com.ehs.fitness.data.remote.StravaConnectDto
import com.ehs.fitness.data.remote.StravaStatusDto
import com.ehs.fitness.data.remote.StravaSyncDto
import com.ehs.fitness.data.remote.SubscriptionMeDto
import com.ehs.fitness.data.remote.SubscriptionSummaryDto
import com.ehs.fitness.data.remote.UserConfigDto
import com.ehs.fitness.data.remote.WorkoutDto
import com.ehs.fitness.data.remote.WorkoutWeekDayDto
import com.ehs.fitness.domain.plans.PlanDraft
import com.ehs.fitness.domain.workouts.Techniques
import java.time.LocalDate

object Mappers {
    fun workoutExercise(dto: ExerciseDto): WorkoutExercise? {
        val id = dto.id ?: return null
        val cardio = dto.bodyPart?.trim()?.equals("cardio", ignoreCase = true) == true
        val technique = if (cardio) {
            Techniques.NONE
        } else {
            dto.technique.orEmpty().takeIf(Techniques::isSupported) ?: Techniques.NONE
        }
        return WorkoutExercise(
            exerciseId = id,
            name = dto.name.orEmpty().ifBlank { "Exercício $id" },
            bodyPart = dto.bodyPart.orEmpty(),
            series = if (cardio) 1 else dto.series ?: 3,
            repetitions = if (cardio) 0 else dto.repetitions ?: 12,
            load = if (cardio) null else dto.load?.takeIf { it > 0.0 },
            restSeconds = dto.restSeconds?.takeIf { it > 0 },
            durationSeconds = dto.durationSeconds?.takeIf { it > 0 },
            notes = dto.notes.orEmpty(),
            technique = technique,
            techniqueSets = when (technique) {
                Techniques.DROP_SET, Techniques.REST_PAUSE -> Techniques.setsOr(technique, dto.techniqueSets ?: 0)
                else -> 0
            },
            dropPercent = if (technique == Techniques.DROP_SET) {
                Techniques.dropPercentOr(dto.dropPercent ?: 0)
            } else {
                0
            },
            restPauseSeconds = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseSecondsOr(dto.restPauseSeconds ?: 0)
            } else {
                0
            },
            restPauseReps = if (technique == Techniques.REST_PAUSE) {
                Techniques.restPauseRepsOr(dto.restPauseReps ?: 0)
            } else {
                0
            },
            techniqueGroup = if (technique == Techniques.BI_SET) {
                (dto.techniqueGroup ?: 0).takeIf { it > 0 } ?: 0
            } else {
                0
            },
        )
    }

    fun workout(dto: WorkoutDto): Workout? {
        val id = dto.id ?: return null
        return Workout(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Treino $id" },
            dayOfWeek = dto.dayOfWeek ?: 0,
            exercises = dto.exercises.orEmpty().mapNotNull(::workoutExercise),
        )
    }

    fun weekDay(dto: WorkoutWeekDayDto): WeekDay = WeekDay(
        dayOfWeek = dto.dayOfWeek,
        workoutId = dto.workoutId,
        name = dto.name.orEmpty(),
    )

    fun exerciseCatalog(dto: ExerciseDto): ExerciseCatalogItem? {
        val id = dto.id ?: return null
        return ExerciseCatalogItem(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Exercício $id" },
            bodyPart = dto.bodyPart.orEmpty(),
            custom = dto.custom == true,
        )
    }

    fun foodOption(dto: FoodDto): FoodOption? {
        val id = dto.id ?: return null
        return FoodOption(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Alimento $id" },
            calories = dto.calories ?: 0.0,
            protein = dto.protein ?: 0.0,
            carbs = dto.carbs ?: 0.0,
            fat = dto.fat ?: 0.0,
            fiber = dto.fiber ?: 0.0,
            portionLabel = dto.portionLabel.orEmpty(),
            portionGrams = dto.portionGrams ?: 0.0,
        )
    }

    fun professional(dto: ProfessionalDto): Professional? {
        val id = dto.id.trim().takeIf { it.isNotEmpty() } ?: return null
        val domains = dto.domains
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .distinct()
        return Professional(
            id = id,
            name = dto.name.orEmpty().trim().ifBlank { "Profissional" },
            domains = domains,
        )
    }

    fun mealFood(dto: MealFoodDto): MealFood? {
        val id = dto.foodId ?: dto.tagId ?: dto.food?.id ?: return null
        val name = dto.foodName ?: dto.name ?: dto.food?.name ?: "Alimento"
        return MealFood(
            foodId = id,
            name = name,
            quantity = dto.quantity ?: 0,
            observation = dto.observation ?: dto.obs.orEmpty(),
            calories = dto.calories ?: 0.0,
            protein = dto.protein ?: 0.0,
            carbs = dto.carbs ?: 0.0,
            fat = dto.fat ?: 0.0,
            fiber = dto.fiber ?: 0.0,
            portionLabel = dto.portionLabel ?: dto.food?.portionLabel.orEmpty(),
            portionGrams = dto.portionGrams?.takeIf { it > 0.0 } ?: dto.food?.portionGrams ?: 0.0,
        )
    }

    fun meal(dto: MealDto): Meal? {
        val id = dto.id ?: return null
        return Meal(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Refeição $id" },
            hour = dto.hour.orEmpty(),
            foods = dto.foods.orEmpty().mapNotNull(::mealFood),
        )
    }

    fun config(dto: UserConfigDto) = TrackingConfig(
        showCreatine = dto.showCreatine,
        showWorkout = dto.showWorkout,
        dailyCardio = dto.dailyCardio.coerceAtLeast(0.0),
    )

    fun managedLink(dto: MyLinkDto): ManagedLink? {
        val domain = dto.domain?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return null
        return ManagedLink(
            domain = domain,
            professionalName = dto.professionalName.orEmpty().trim(),
        )
    }

    fun dailyTracking(dto: HistoryDto): DailyTracking {
        val total = dto.cardio.coerceAtLeast(0.0)
        val strava = (dto.stravaCardio ?: 0.0).coerceAtLeast(0.0)
        val manual = (dto.manualCardio ?: (total - strava).coerceAtLeast(0.0)).coerceAtLeast(0.0)
        return DailyTracking(
            creatine = dto.creatine,
            trained = dto.trained,
            cardio = total,
            manualCardio = manual,
            stravaCardio = strava,
        )
    }

    fun trackingDay(dto: HistoryDto): TrackingDay? {
        val raw = dto.eventDate ?: return null
        val date = runCatching { LocalDate.parse(raw) }.getOrNull() ?: return null
        val total = dto.cardio.coerceAtLeast(0.0)
        val strava = (dto.stravaCardio ?: 0.0).coerceAtLeast(0.0)
        val manual = (dto.manualCardio ?: (total - strava).coerceAtLeast(0.0)).coerceAtLeast(0.0)
        return TrackingDay(
            date = date,
            creatine = dto.creatine,
            trained = dto.trained,
            cardio = total,
            manualCardio = manual,
            stravaCardio = strava,
        )
    }

    fun stravaStatus(dto: StravaStatusDto) = StravaStatus(
        configured = dto.configured,
        connected = dto.connected,
        athleteId = dto.athleteId,
        athleteName = dto.athleteName.orEmpty().trim(),
        scope = dto.scope.orEmpty().trim(),
        connectedAt = dto.connectedAt?.trim()?.takeIf { it.isNotEmpty() },
        lastSyncedAt = dto.lastSyncedAt?.trim()?.takeIf { it.isNotEmpty() },
    )

    fun stravaConnect(dto: StravaConnectDto) = StravaConnect(
        authorizeUrl = dto.authorizeUrl.orEmpty().trim(),
        expiresAt = dto.expiresAt?.trim()?.takeIf { it.isNotEmpty() },
    )

    fun stravaSync(dto: StravaSyncDto) = StravaSyncResult(
        imported = dto.imported.coerceAtLeast(0),
        updated = dto.updated.coerceAtLeast(0),
        totalSynced = dto.totalSynced.coerceAtLeast(0),
        datesAffected = dto.datesAffected,
        totalStravaCardio = dto.totalStravaCardio.coerceAtLeast(0.0),
    )

    fun planWorkout(dto: PlanWorkoutDto): PlanWorkout? {
        val id = dto.id ?: return null
        return PlanWorkout(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Treino $id" },
            dayOfWeek = dto.dayOfWeek ?: 0,
        )
    }

    fun planPhase(dto: PlanPhaseDto): PlanPhase = PlanPhase(
        id = dto.id,
        type = phaseType(dto.type),
        position = dto.position ?: 0,
        durationWeeks = dto.durationWeeks.coerceAtLeast(0),
        loadAdjustmentPercent = dto.loadAdjustmentPercent,
        notes = dto.notes.orEmpty(),
        startDate = dto.startDate.orEmpty(),
        endDate = dto.endDate.orEmpty(),
        workouts = dto.workouts.orEmpty().mapNotNull(::planWorkout),
    )

    fun plan(dto: PlanDto): TrainingPlan? {
        val id = dto.id ?: return null
        return TrainingPlan(
            id = id,
            name = dto.name.orEmpty().ifBlank { "Plano $id" },
            startDate = dto.startDate.orEmpty(),
            endDate = dto.endDate.orEmpty(),
            durationWeeks = dto.durationWeeks.coerceAtLeast(0),
            status = planStatus(dto.status),
            currentWeek = dto.currentWeek.coerceAtLeast(0),
            phases = dto.phases.orEmpty().map(::planPhase),
        )
    }

    fun planRequest(draft: PlanDraft) = SavePlanRequest(
        name = draft.name.trim(),
        startDate = draft.startDate,
        durationWeeks = draft.durationWeeks,
        phases = draft.phases.map { phase ->
            SavePlanPhaseRequest(
                type = phase.type.name,
                durationWeeks = phase.durationWeeks,
                loadAdjustmentPercent = phase.loadAdjustmentPercent,
                notes = phase.notes.trim(),
                workoutIds = phase.workouts.map { it.id }.distinct(),
            )
        },
    )

    fun subscriptionSummary(dto: SubscriptionSummaryDto) = SubscriptionSummary(
        planCode = dto.planCode.orEmpty().trim().uppercase(),
        planName = dto.planName.orEmpty().trim(),
        cycle = dto.cycle.orEmpty().trim().uppercase(),
        status = dto.status.orEmpty().trim().uppercase(),
        currentPeriodStart = dto.currentPeriodStart?.trim()?.takeIf { it.isNotEmpty() },
        currentPeriodEnd = dto.currentPeriodEnd?.trim()?.takeIf { it.isNotEmpty() },
        graceUntil = dto.graceUntil?.trim()?.takeIf { it.isNotEmpty() },
        cancelAtPeriodEnd = dto.cancelAtPeriodEnd,
        trialEnd = dto.trialEnd?.trim()?.takeIf { it.isNotEmpty() },
    )

    fun subscriptionOverview(dto: SubscriptionMeDto): SubscriptionOverview {
        val fitness = dto.apps["FITNESS"]
        val features = fitness?.features.orEmpty()
        val limits = fitness?.limits.orEmpty()
        return SubscriptionOverview(
            admin = dto.admin,
            subscription = dto.subscription?.let(::subscriptionSummary),
            appPlan = fitness?.plan.orEmpty().trim().uppercase().ifEmpty { "FREE" },
            unlimitedStudents = features["unlimitedStudents"] == true,
            unlimitedLibrary = features["unlimitedLibrary"] == true,
            activeStudentsLimit = limits["activeStudents"],
            workoutTemplatesLimit = limits["workoutTemplates"],
            mealTemplatesLimit = limits["mealTemplates"],
        )
    }

    private fun phaseType(value: String?): PlanPhaseType {
        val raw = value?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return PlanPhaseType.ADAPTATION
        return PlanPhaseType.entries.firstOrNull { it.name == raw } ?: PlanPhaseType.ADAPTATION
    }

    private fun planStatus(value: String?): PlanStatus {
        val raw = value?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return PlanStatus.DRAFT
        return PlanStatus.entries.firstOrNull { it.name == raw } ?: PlanStatus.DRAFT
    }
}
