package com.ehs.fitness.navigation

object Routes {
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val WEEK = "week"
    const val DIET = "diet"
    const val PROFESSIONALS = "professionals"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val TRAINING = "training/{workoutId}"
    const val TRAINING_WORKOUT_ARG = "workoutId"

    const val WORKOUT_FORM = "workout-form?workoutId={workoutId}"
    const val WORKOUT_FORM_ID_ARG = "workoutId"
    const val MEAL_FORM = "meal-form?mealId={mealId}"
    const val MEAL_FORM_ID_ARG = "mealId"

    fun training(workoutId: Int): String = "training/$workoutId"

    fun workoutForm(workoutId: Int? = null): String = "workout-form?workoutId=${workoutId ?: -1}"

    fun mealForm(mealId: Int? = null): String = "meal-form?mealId=${mealId ?: -1}"
}
