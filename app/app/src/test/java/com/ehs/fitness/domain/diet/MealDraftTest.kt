package com.ehs.fitness.domain.diet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealDraftTest {
    private val arroz = com.ehs.fitness.data.model.FoodOption(
        id = 1,
        name = "Arroz",
        calories = 128.0,
        protein = 2.5,
        carbs = 28.0,
        fat = 0.2,
        portionLabel = "colher de sopa",
        portionGrams = 25.0,
    )

    @Test
    fun `formata quantidade e itens`() {
        assertEquals("120 g", MealDraft.formatQuantity(120))
        assertEquals("1 item", MealDraft.itemsLabel(1))
        assertEquals("3 itens", MealDraft.itemsLabel(3))
    }

    @Test
    fun `valida horario no formato HH mm`() {
        assertTrue(MealDraft.isValidHour("08:30"))
        assertTrue(MealDraft.isValidHour("23:59"))
        assertFalse(MealDraft.isValidHour("24:00"))
        assertFalse(MealDraft.isValidHour("8:30"))
        assertFalse(MealDraft.isValidHour(""))
    }

    @Test
    fun `valida nome horario e alimentos`() {
        val draft = MealFoodDraft(arroz)

        assertEquals("Informe o nome da refeição.", MealDraft.validate(" ", "08:00", listOf(draft)))
        assertEquals("Informe o horário no formato HH:mm.", MealDraft.validate("Almoço", "8:00", listOf(draft)))
        assertEquals("Adicione pelo menos um alimento.", MealDraft.validate("Almoço", "12:00", emptyList()))
        assertEquals(
            "A quantidade deve ser maior que zero.",
            MealDraft.validate("Almoço", "12:00", listOf(draft.copy(quantity = "0"))),
        )
        assertNull(MealDraft.validate("Almoço", "12:00", listOf(draft)))
    }

    @Test
    fun `converte rascunho para alimento da refeicao`() {
        val food = MealDraft.toMealFood(MealFoodDraft(arroz, quantity = "150", observation = " cozido "))

        assertEquals(1, food.foodId)
        assertEquals(150, food.quantity)
        assertEquals("cozido", food.observation)
        assertEquals(128.0, food.calories, 0.0)
    }

    @Test
    fun `nao duplica alimento e remove pelo id`() {
        val once = MealDraft.add(emptyList(), arroz)
        val stillOnce = MealDraft.add(once, arroz)

        assertEquals(1, stillOnce.size)
        assertTrue(MealDraft.remove(stillOnce, arroz.id).isEmpty())
    }

    @Test
    fun `reconstroi alimentos ao editar`() {
        val meal = com.ehs.fitness.data.model.Meal(
            id = 5,
            name = "Almoço",
            hour = "12:00",
            foods = listOf(
                com.ehs.fitness.data.model.MealFood(foodId = 1, name = "Arroz", quantity = 150),
            ),
        )

        val drafts = MealDraft.drafts(meal)

        assertEquals(1, drafts.size)
        assertEquals("150", drafts.first().quantity)
    }

    @Test
    fun `soma os macros dos alimentos escolhidos`() {
        val draft = MealFoodDraft(arroz, quantity = "200")

        assertEquals("256 kcal · P 5 g · C 56 g · G 0,4 g", MealDraft.totals(listOf(draft)))
        assertEquals("", MealDraft.totals(emptyList()))
    }

    @Test
    fun `mostra a porcao caseira como atalho`() {
        assertEquals("1 colher de sopa ≈ 25 g", MealDraft.portionHint(arroz))
        assertEquals("", MealDraft.portionHint(arroz.copy(portionGrams = 0.0)))
    }
}
