package com.ehs.fitness.domain.shopping

import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.data.model.MealFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingListTest {
    private fun meal(id: Int, vararg foods: MealFood) = Meal(
        id = id,
        name = "Refeição $id",
        hour = "12:00",
        foods = foods.toList(),
    )

    private fun food(
        id: Int,
        name: String,
        quantity: Int,
        portionLabel: String = "",
        portionGrams: Double = 0.0,
    ) = MealFood(
        foodId = id,
        name = name,
        quantity = quantity,
        portionLabel = portionLabel,
        portionGrams = portionGrams,
    )

    @Test
    fun `soma o mesmo alimento entre refeicoes e multiplica pelos dias`() {
        val meals = listOf(
            meal(1, food(10, "Arroz", 100, "colher de sopa", 25.0)),
            meal(2, food(10, "Arroz", 50)),
        )

        val item = ShoppingList.build(meals, 7).single()

        assertEquals("food:10", item.key)
        assertEquals(1050.0, item.grams, 0.0)
        assertEquals(42, item.portions)
        assertEquals("42 colheres de sopa", item.portionText)
        assertEquals("1,1 kg", ShoppingList.formatWeight(item.grams))
    }

    @Test
    fun `arredonda o total em uma casa decimal`() {
        val meals = listOf(meal(1, food(10, "Aveia", 33)))

        val item = ShoppingList.build(meals, 7).single()

        assertEquals(231.0, item.grams, 0.0)
        assertEquals("231 g", ShoppingList.formatWeight(item.grams))
    }

    @Test
    fun `porcao caseira usa teto e plural`() {
        val meals = listOf(meal(1, food(10, "Pão", 20, "fatia", 25.0)))

        val item = ShoppingList.build(meals, 1).single()

        assertEquals(20.0, item.grams, 0.0)
        assertEquals(1, item.portions)
        assertEquals("1 fatia", item.portionText)
        assertEquals("2 fatias", ShoppingList.portionAmountLabel(2, "fatia"))
    }

    @Test
    fun `sem porcao conhecida nao calcula porcoes`() {
        val meals = listOf(meal(1, food(10, "Ovo", 100)))

        val item = ShoppingList.build(meals, 30).single()

        assertEquals(3000.0, item.grams, 0.0)
        assertEquals(null, item.portions)
        assertEquals("", item.portionText)
        assertEquals("3 kg", ShoppingList.formatWeight(item.grams))
    }

    @Test
    fun `ignora quantidades invalidas e lista vazia`() {
        assertTrue(ShoppingList.build(emptyList(), 7).isEmpty())
        assertTrue(ShoppingList.build(listOf(meal(1, food(10, "Arroz", 0))), 7).isEmpty())
        assertTrue(ShoppingList.build(listOf(meal(1, food(10, "Arroz", -5))), 30).isEmpty())
    }

    @Test
    fun `ordena por nome com collator pt-BR`() {
        val meals = listOf(
            meal(
                1,
                food(1, "Banana", 100),
                food(2, "Água", 100),
                food(3, "Aveia", 100),
            ),
        )

        val names = ShoppingList.build(meals, 7).map { it.name }

        assertEquals(listOf("Água", "Aveia", "Banana"), names)
    }

    @Test
    fun `formata peso em gramas e quilos`() {
        assertEquals("0 g", ShoppingList.formatWeight(0.0))
        assertEquals("750 g", ShoppingList.formatWeight(750.0))
        assertEquals("999 g", ShoppingList.formatWeight(999.0))
        assertEquals("1 kg", ShoppingList.formatWeight(1000.0))
        assertEquals("1,2 kg", ShoppingList.formatWeight(1234.0))
        assertEquals("9,2 kg", ShoppingList.formatWeight(9200.0))
    }

    @Test
    fun `resume total e marcados`() {
        val items = ShoppingList.build(
            listOf(meal(1, food(1, "Arroz", 100), food(2, "Feijão", 50))),
            7,
        )

        assertEquals(1050.0, ShoppingList.totalGrams(items), 0.0)
        assertEquals(1, ShoppingList.checkedCount(items, setOf("food:1")))
    }
}
