package com.ehs.fitness.data.repository

import com.ehs.fitness.core.network.unwrap
import com.ehs.fitness.core.network.unwrapList
import com.ehs.fitness.data.mappers.Mappers
import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import com.ehs.fitness.data.remote.DietApi
import com.ehs.fitness.data.remote.MealFoodRequest
import com.ehs.fitness.data.remote.SaveMealRequest

class DietRepository(private val api: DietApi) {
    suspend fun meals(): List<Meal> =
        api.meals().unwrapList().mapNotNull(Mappers::meal)

    suspend fun searchFoods(query: String): List<FoodOption> =
        api.searchFoods(query.trim()).unwrapList().mapNotNull(Mappers::foodOption)

    suspend fun createMeal(name: String, hour: String, foods: List<MealFood>) {
        api.create(payload(name, hour, foods)).unwrap()
    }

    suspend fun updateMeal(id: Int, name: String, hour: String, foods: List<MealFood>) {
        api.update(id, payload(name, hour, foods)).unwrap()
    }

    suspend fun deleteMeal(id: Int) {
        api.delete(id).unwrap()
    }

    private fun payload(name: String, hour: String, foods: List<MealFood>) = SaveMealRequest(
        name = name.trim(),
        hour = hour.trim(),
        foods = foods.map { food ->
            MealFoodRequest(
                foodId = food.foodId,
                quantity = food.quantity,
                observation = food.observation.trim(),
            )
        },
    )
}
