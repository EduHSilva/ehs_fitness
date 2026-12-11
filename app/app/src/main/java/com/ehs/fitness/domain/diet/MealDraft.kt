package com.ehs.fitness.domain.diet

import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import java.util.Locale

/** Alimento no formulário de refeição; a quantidade é texto em gramas. */
data class MealFoodDraft(
    val food: FoodOption,
    val quantity: String = "100",
    val observation: String = "",
)

object MealDraft {
    private val HOUR_PATTERN = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun formatQuantity(quantity: Int): String = "$quantity g"

    fun itemsLabel(count: Int): String = if (count == 1) "1 item" else "$count itens"

    fun isValidHour(hour: String): Boolean = HOUR_PATTERN.matches(hour.trim())

    fun add(drafts: List<MealFoodDraft>, food: FoodOption): List<MealFoodDraft> =
        if (drafts.any { it.food.id == food.id }) drafts else drafts + MealFoodDraft(food)

    fun remove(drafts: List<MealFoodDraft>, foodId: Int): List<MealFoodDraft> =
        drafts.filterNot { it.food.id == foodId }

    /** Mensagem do primeiro impedimento; `null` quando a refeição pode ser salva. */
    fun validate(name: String, hour: String, foods: List<MealFoodDraft>): String? {
        if (name.isBlank()) return "Informe o nome da refeição."
        if (!isValidHour(hour)) return "Informe o horário no formato HH:mm."
        if (foods.isEmpty()) return "Adicione pelo menos um alimento."
        if (foods.any { (it.quantity.toIntOrNull() ?: 0) <= 0 }) {
            return "A quantidade deve ser maior que zero."
        }
        return null
    }

    fun toMealFood(draft: MealFoodDraft): MealFood {
        val food = draft.food
        return MealFood(
            foodId = food.id,
            name = food.name,
            quantity = draft.quantity.toIntOrNull()?.takeIf { it > 0 } ?: 0,
            observation = draft.observation.trim(),
            calories = food.calories,
            protein = food.protein,
            carbs = food.carbs,
            fat = food.fat,
            fiber = food.fiber,
            portionLabel = food.portionLabel,
            portionGrams = food.portionGrams,
        )
    }

    /** Reabre a refeição para edição com os alimentos já escolhidos. */
    fun drafts(meal: Meal): List<MealFoodDraft> = meal.foods.map { food ->
        MealFoodDraft(
            food = FoodOption(
                id = food.foodId,
                name = food.name,
                calories = food.calories,
                protein = food.protein,
                carbs = food.carbs,
                fat = food.fat,
                fiber = food.fiber,
                portionLabel = food.portionLabel,
                portionGrams = food.portionGrams,
            ),
            quantity = food.quantity.toString(),
            observation = food.observation,
        )
    }

    /** "1 fatia ≈ 25 g": medida caseira de referência do catálogo. */
    fun portionHint(food: FoodOption): String {
        if (food.portionLabel.isBlank() || food.portionGrams <= 0.0) return ""
        return "1 ${food.portionLabel} ≈ ${grams(food.portionGrams)} g"
    }

    /** Macros por 100 g, como no catálogo. */
    fun foodMacros(food: FoodOption): String =
        NutritionFormat.macros(food.calories, food.protein, food.carbs, food.fat, quantity = 100)

    /** Macros já escalados pela quantidade digitada. */
    fun portionMacros(draft: MealFoodDraft): String =
        NutritionFormat.macros(
            draft.food.calories,
            draft.food.protein,
            draft.food.carbs,
            draft.food.fat,
            draft.quantity.toIntOrNull() ?: 0,
        )

    /** Soma dos alimentos escolhidos, no mesmo formato do cartão da refeição. */
    fun totals(drafts: List<MealFoodDraft>): String {
        val quantities = drafts.map { it.quantity.toIntOrNull() ?: 0 }
        if (drafts.isEmpty() || quantities.all { it <= 0 }) return ""
        return NutritionFormat.macros(
            calories = drafts.mapIndexed { index, draft ->
                NutritionFormat.scaled(draft.food.calories, quantities[index])
            }.sum(),
            protein = drafts.mapIndexed { index, draft ->
                NutritionFormat.scaled(draft.food.protein, quantities[index])
            }.sum(),
            carbs = drafts.mapIndexed { index, draft ->
                NutritionFormat.scaled(draft.food.carbs, quantities[index])
            }.sum(),
            fat = drafts.mapIndexed { index, draft ->
                NutritionFormat.scaled(draft.food.fat, quantities[index])
            }.sum(),
            quantity = 100,
        )
    }

    private fun grams(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(Locale.forLanguageTag("pt-BR"), "%.1f", value)
}
