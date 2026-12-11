package com.ehs.fitness.domain.shopping

import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import java.text.Collator
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.round
import kotlin.math.roundToInt

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Período de compras: a dieta é diária, então a lista multiplica pelos dias. */
enum class ShoppingPeriod(val days: Int) {
    WEEK(7),
    MONTH(30);

    val label: String
        get() = when (this) {
            WEEK -> "Semanal"
            MONTH -> "Mensal"
        }

    val hint: String get() = "$days dias"
}

/** Item agregado da lista de compras (soma do dia × dias do período). */
data class ShoppingItem(
    val key: String,
    val foodId: Int,
    val name: String,
    val grams: Double,
    val portions: Int? = null,
    val portionLabel: String = "",
    val portionText: String = "",
)

/**
 * Porte das regras puras de `web/app/features/shopping/shopping.ts`: agrega os
 * alimentos das refeições do plano, multiplica pelos dias do período e formata
 * o peso. Nada de HTTP ou estado de tela aqui.
 */
object ShoppingList {
    /**
     * Lista agregada por alimento. Quantidades não positivas são ignoradas; a
     * ordem alfabética usa o collator pt-BR (sem diferenciar acento/caixa).
     */
    fun build(meals: List<Meal>, days: Int): List<ShoppingItem> {
        val daily = LinkedHashMap<String, Accumulator>()
        for (meal in meals) {
            for (food in meal.foods) {
                val quantity = food.quantity
                if (quantity <= 0) continue

                val id = food.foodId
                val name = food.name.ifBlank { "Alimento" }
                val key = if (id > 0) "food:$id" else "name:${name.lowercase(PT_BR)}"
                val portion = hasPortion(food)
                val current = daily[key] ?: Accumulator(
                    foodId = id,
                    name = name,
                    portionLabel = if (portion) food.portionLabel else "",
                    portionGrams = if (portion) food.portionGrams else 0.0,
                )
                current.gramsPerDay += quantity
                daily[key] = current
            }
        }

        val safeDays = days.coerceAtLeast(1)
        val items = daily.map { (key, food) ->
            val grams = round(food.gramsPerDay * safeDays * 10.0) / 10.0
            val portions = food.portionGrams.takeIf { it > 0.0 }
                ?.let { grams / it }
                ?.let { ceil(it).toInt() }
            ShoppingItem(
                key = key,
                foodId = food.foodId,
                name = food.name,
                grams = grams,
                portions = portions,
                portionLabel = food.portionLabel,
                portionText = if (portions != null && food.portionLabel.isNotBlank()) {
                    portionAmountLabel(portions, food.portionLabel)
                } else {
                    ""
                },
            )
        }

        val collator = Collator.getInstance(PT_BR).apply { strength = Collator.PRIMARY }
        return items.sortedWith { a, b -> collator.compare(a.name, b.name) }
    }

    fun totalGrams(items: List<ShoppingItem>): Double = items.sumOf { it.grams }

    fun checkedCount(items: List<ShoppingItem>, checked: Set<String>): Int =
        items.count { it.key in checked }

    /** "1,2 kg" acima de 1 kg; "750 g" abaixo (mesmo formato do web). */
    fun formatWeight(grams: Double): String {
        val safe = if (grams.isFinite()) grams.coerceAtLeast(0.0) else 0.0
        return if (safe >= 1000.0) {
            val kg = String.format(PT_BR, "%.1f", safe / 1000.0)
                .removeSuffix(",0")
            "$kg kg"
        } else {
            "${String.format(PT_BR, "%,d", safe.roundToInt())} g"
        }
    }

    /** "1 fatia", "3 fatias", "2 colheres de sopa": plural simples em pt-BR. */
    fun portionAmountLabel(count: Int, label: String): String {
        val safeCount = count.coerceAtLeast(1)
        return if (safeCount == 1) "1 $label" else "$safeCount ${pluralLabel(label)}"
    }

    private fun pluralLabel(label: String): String {
        val parts = label.split(" de ")
        val head = parts.firstOrNull().orEmpty()
        val last = head.lastOrNull()?.lowercaseChar()
        val pluralHead = if (last == 'r' || last == 'z' || last == 's') {
            "${head}es"
        } else {
            "${head}s"
        }
        return listOf(pluralHead).plus(parts.drop(1)).joinToString(" de ")
    }

    private fun hasPortion(food: MealFood): Boolean =
        food.portionLabel.isNotBlank() && food.portionGrams > 0.0

    private class Accumulator(
        val foodId: Int,
        val name: String,
        val portionLabel: String,
        val portionGrams: Double,
        var gramsPerDay: Int = 0,
    )
}
