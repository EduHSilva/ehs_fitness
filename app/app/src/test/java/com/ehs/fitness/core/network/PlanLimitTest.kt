package com.ehs.fitness.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanLimitTest {
    @Test
    fun `extrai o 402 de limite do plano`() {
        val error = parsePlanLimit(
            """{"code":"PLAN_LIMIT_EXCEEDED","feature":"activeStudents","limit":10,"current":10,"message":"Limite de alunos ativos do plano gratuito atingido."}""",
        )
        assertNotNull(error)
        assertEquals("activeStudents", error!!.feature)
        assertEquals(10, error.limit)
        assertEquals(10, error.current)
        assertEquals("Limite de alunos ativos do plano gratuito atingido.", error.message)
    }

    @Test
    fun `usa mensagem padrao quando o corpo nao traz texto`() {
        val error = parsePlanLimit("""{"code":"PLAN_LIMIT_EXCEEDED","feature":"workoutTemplates","limit":5}""")
        assertNotNull(error)
        assertEquals("workoutTemplates", error!!.feature)
        assertEquals(5, error.limit)
        assertNull(error.current)
        assertEquals("Você atingiu um limite do plano gratuito.", error.message)
    }

    @Test
    fun `ignora corpos que nao sao 402 de limite`() {
        assertNull(parsePlanLimit(null))
        assertNull(parsePlanLimit(""))
        assertNull(parsePlanLimit("""{"message":"Erro qualquer","data":null}"""))
        assertNull(parsePlanLimit("texto puro"))
    }

    @Test
    fun `userMessage preserva a mensagem do limite e mantem fallback nos demais erros`() {
        val limit = PlanLimitExceededException("Limite atingido", feature = "mealTemplates", limit = 5)
        assertEquals("Limite atingido", limit.userMessage("Fallback"))
        assertEquals("Fallback", IllegalStateException().userMessage("Fallback"))
        assertTrue(com.ehs.fitness.feature.subscription.PlanLimitCenter.handle(limit))
        assertFalse(com.ehs.fitness.feature.subscription.PlanLimitCenter.handle(IllegalStateException()))
        com.ehs.fitness.feature.subscription.PlanLimitCenter.dismiss()
    }
}
