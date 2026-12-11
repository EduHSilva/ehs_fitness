package com.ehs.fitness.navigation

object Routes {
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val WEEK = "week"
    const val PLANS = "plans"
    const val DIET = "diet"
    const val SHOPPING = "shopping"
    const val PROFESSIONALS = "professionals"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val TRAINING = "training/{workoutId}"
    const val TRAINING_WORKOUT_ARG = "workoutId"

    const val WORKOUT_FORM = "workout-form?workoutId={workoutId}"
    const val WORKOUT_FORM_ID_ARG = "workoutId"
    const val MEAL_FORM = "meal-form?mealId={mealId}"
    const val MEAL_FORM_ID_ARG = "mealId"
    const val PLAN_FORM = "plan-form?planId={planId}"
    const val PLAN_FORM_ID_ARG = "planId"

    fun training(workoutId: Int): String = "training/$workoutId"

    fun workoutForm(workoutId: Int? = null): String = "workout-form?workoutId=${workoutId ?: -1}"

    fun mealForm(mealId: Int? = null): String = "meal-form?mealId=${mealId ?: -1}"

    fun planForm(planId: Int? = null): String = "plan-form?planId=${planId ?: -1}"
}
