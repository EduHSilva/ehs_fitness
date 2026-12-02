package com.ehs.fitness.domain.students

import com.ehs.fitness.data.model.ManagedLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagedPlanTest {
    private val links = listOf(
        ManagedLink(domain = "PERSONAL", professionalName = "Ana Personal"),
        ManagedLink(domain = "NUTRITIONIST", professionalName = "Bruno Nutri"),
    )
    private val personalLink = ManagedLink(domain = "PERSONAL", professionalName = "Ana")

    @Test
    fun `encontra o profissional do dominio`() {
        assertEquals("Ana Personal", ManagedPlan.manager(links, ManagedPlan.PERSONAL))
        assertEquals("Bruno Nutri", ManagedPlan.manager(links, ManagedPlan.NUTRITIONIST))
    }

    @Test
    fun `sem vinculo no dominio nao ha gerenciador`() {
        assertNull(ManagedPlan.manager(listOf(links[0]), ManagedPlan.NUTRITIONIST))
        assertNull(ManagedPlan.manager(emptyList(), ManagedPlan.PERSONAL))
    }

    @Test
    fun `nome em branco nao conta como gerenciador`() {
        assertNull(ManagedPlan.manager(listOf(ManagedLink("PERSONAL", "  ")), ManagedPlan.PERSONAL))
    }

    @Test
    fun `profissional gerencia o proprio plano mesmo sem consultar vinculos`() {
        assertTrue(ManagedPlan.canManage(listOf("HEALTH_PERSONAL"), null, ManagedPlan.PERSONAL))
        assertTrue(ManagedPlan.canManage(listOf("HEALTH_NUTRITIONIST"), null, ManagedPlan.NUTRITIONIST))
    }

    @Test
    fun `aluno com profissional ativo fica somente leitura`() {
        assertFalse(ManagedPlan.canManage(emptyList(), listOf(personalLink), ManagedPlan.PERSONAL))
        assertFalse(ManagedPlan.canManage(listOf("HEALTH_PERSONAL"), listOf(personalLink), ManagedPlan.PERSONAL))
    }

    @Test
    fun `aluno sem profissional gerencia o proprio plano`() {
        assertTrue(ManagedPlan.canManage(emptyList(), emptyList(), ManagedPlan.PERSONAL))
    }

    @Test
    fun `aluno sem consulta de vinculos permanece somente leitura`() {
        assertFalse(ManagedPlan.canManage(emptyList(), null, ManagedPlan.PERSONAL))
    }

    @Test
    fun `dominios sao independentes`() {
        assertTrue(ManagedPlan.canManage(emptyList(), listOf(personalLink), ManagedPlan.NUTRITIONIST))
        assertFalse(ManagedPlan.canManage(emptyList(), listOf(personalLink), ManagedPlan.PERSONAL))
    }
}
