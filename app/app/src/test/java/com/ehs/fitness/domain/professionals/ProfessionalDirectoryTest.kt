package com.ehs.fitness.domain.professionals

import com.ehs.fitness.data.model.Professional
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfessionalDirectoryTest {
    private val ana = Professional(id = "1", name = "Ana Souza", domains = listOf("PERSONAL"))
    private val joao = Professional(id = "2", name = "João Nóbrega", domains = listOf("NUTRITIONIST"))
    private val clara = Professional(id = "3", name = "Clara", domains = listOf("PERSONAL", "NUTRITIONIST"))

    @Test
    fun `filtra pelo dominio escolhido`() {
        val onlyNutritionists = ProfessionalDirectory.filter(listOf(ana, joao, clara), "", ProfessionalDirectory.NUTRITIONIST)

        assertEquals(listOf(joao, clara), onlyNutritionists)
    }

    @Test
    fun `busca ignora acento e caixa`() {
        val result = ProfessionalDirectory.filter(listOf(ana, joao, clara), "joao", ProfessionalDirectory.ALL)

        assertEquals(listOf(joao), result)
    }

    @Test
    fun `rotulo lista os dominios com personal primeiro`() {
        assertEquals("Personal trainer · Nutricionista", ProfessionalDirectory.labels(clara))
        assertEquals("Profissional", ProfessionalDirectory.labels(Professional(id = "4", name = "Sem papel")))
    }

    @Test
    fun `sem filtros devolve todos`() {
        assertTrue(ProfessionalDirectory.filter(listOf(ana, joao, clara), " ", "").containsAll(listOf(ana, joao, clara)))
    }
}
