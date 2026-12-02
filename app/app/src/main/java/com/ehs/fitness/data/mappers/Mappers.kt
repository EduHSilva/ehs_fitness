package com.ehs.fitness.data.mappers

import com.ehs.fitness.data.model.DailyTracking
import com.ehs.fitness.data.model.ExerciseCatalogItem
import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.data.model.ManagedLink
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import com.ehs.fitness.data.model.Professional
import com.ehs.fitness.data.model.TrackingConfig
import com.ehs.fitness.data.model.TrackingDay
import com.ehs.fitness.data.model.WeekDay
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.data.model.WorkoutExercise
import com.ehs.fitness.data.remote.ExerciseDto
import com.ehs.fitness.data.remote.FoodDto
import com.ehs.fitness.data.remote.HistoryDto
import com.ehs.fitness.data.remote.MealDto
import com.ehs.fitness.data.remote.MealFoodDto
import com.ehs.fitness.data.remote.MyLinkDto
import com.ehs.fitness.data.remote.ProfessionalDto
import com.ehs.fitness.data.remote.UserConfigDto
import com.ehs.fitness.data.remote.WorkoutDto
import com.ehs.fitness.data.remote.WorkoutWeekDayDto
import java.time.LocalDate

object Mappers {
    fun workoutExercise(dto: ExerciseDto): WorkoutExercise? {
        val id = dto.id ?: return null
        val cardio = dto.bodyPart?.trim()?.equals("cardio", ignoreCase = true) == true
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

    fun dailyTracking(dto: HistoryDto) = DailyTracking(
        creatine = dto.creatine,
        trained = dto.trained,
        cardio = dto.cardio.coerceAtLeast(0.0),
    )

    fun trackingDay(dto: HistoryDto): TrackingDay? {
        val raw = dto.eventDate ?: return null
        val date = runCatching { LocalDate.parse(raw) }.getOrNull() ?: return null
        return TrackingDay(
            date = date,
            creatine = dto.creatine,
            trained = dto.trained,
            cardio = dto.cardio.coerceAtLeast(0.0),
        )
    }
}
