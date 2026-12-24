package com.ehs.fitness.domain.subscription

import com.ehs.fitness.data.model.SubscriptionOverview
import com.ehs.fitness.data.model.SubscriptionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class SubscriptionFormatTest {
    private val free = SubscriptionOverview(
        appPlan = "FREE",
        activeStudentsLimit = 10,
        workoutTemplatesLimit = 5,
        mealTemplatesLimit = 5,
    )

    private val paid = SubscriptionOverview(
        appPlan = "PAY",
        subscription = SubscriptionSummary(
            planCode = "FITNESS",
            planName = "Fitness",
            cycle = "MONTHLY",
            status = "ACTIVE",
            currentPeriodEnd = "2027-01-24T15:00:00Z",
        ),
        unlimitedStudents = true,
        unlimitedLibrary = true,
    )

    @Test
    fun `plano gratuito usa os limites padrao`() {
        assertFalse(SubscriptionFormat.isPaid(free))
        assertEquals("Plano gratuito", SubscriptionFormat.statusLabel(free))
        assertEquals("Gratuito", SubscriptionFormat.statusTag(free))
        assertEquals(10, SubscriptionFormat.activeStudentsLimit(free))
        assertEquals(5, SubscriptionFormat.workoutTemplatesLimit(free))
        assertEquals(5, SubscriptionFormat.mealTemplatesLimit(free))
        assertTrue(SubscriptionFormat.limitsSummary(free).contains("Até 10 alunos ativos"))
        assertTrue(SubscriptionFormat.limitsSummary(free).contains("5 modelos de treino"))
    }

    @Test
    fun `plano profissional remove os limites`() {
        assertTrue(SubscriptionFormat.isPaid(paid))
        assertEquals("Plano profissional ativo", SubscriptionFormat.statusLabel(paid))
        assertNull(SubscriptionFormat.activeStudentsLimit(paid))
        assertNull(SubscriptionFormat.workoutTemplatesLimit(paid))
        assertNull(SubscriptionFormat.mealTemplatesLimit(paid))
        assertEquals(
            "Alunos ativos, modelos de treino e modelos de refeição ilimitados.",
            SubscriptionFormat.limitsSummary(paid),
        )
    }

    private val expectedEndDate = Instant.parse("2027-01-24T15:00:00Z")
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

    @Test
    fun `detalhe do plano pago inclui status e periodo`() {
        val detail = SubscriptionFormat.detailLabel(paid)
        assertTrue(detail.startsWith("Fitness · Ativa"))
        assertTrue(detail.contains("renova/expira em $expectedEndDate"))
        assertEquals("Renova/expira em $expectedEndDate", SubscriptionFormat.periodLabel(paid))
    }

    @Test
    fun `cancelamento agendado altera o rotulo do periodo`() {
        val canceledAtEnd = paid.copy(
            subscription = paid.subscription?.copy(cancelAtPeriodEnd = true),
        )
        assertEquals("Cancelamento em $expectedEndDate", SubscriptionFormat.periodLabel(canceledAtEnd))
        assertTrue(SubscriptionFormat.detailLabel(canceledAtEnd).contains("cancelamento em $expectedEndDate"))
    }

    @Test
    fun `admin e ilimitado mesmo sem assinatura`() {
        val admin = SubscriptionOverview(admin = true, appPlan = "FREE")
        assertTrue(SubscriptionFormat.isPaid(admin))
        assertEquals("Acesso ADMIN ilimitado", SubscriptionFormat.statusLabel(admin))
        assertEquals("ADMIN", SubscriptionFormat.statusTag(admin))
        assertNull(SubscriptionFormat.activeStudentsLimit(admin))
        assertNull(SubscriptionFormat.periodLabel(admin))
    }

    @Test
    fun `rotulos de status e de limite desconhecido`() {
        assertEquals("Em teste grátis", SubscriptionFormat.subscriptionStatusLabel("TRIALING"))
        assertEquals("Cancelada", SubscriptionFormat.subscriptionStatusLabel("canceled"))
        assertEquals("Sem assinatura", SubscriptionFormat.subscriptionStatusLabel(""))
        assertEquals("Alunos ativos", SubscriptionFormat.limitFeatureLabel("activeStudents"))
        assertNull(SubscriptionFormat.limitFeatureLabel("outro"))
        assertEquals("Uso atual: 10 de 10", SubscriptionFormat.limitUsageLabel(10, 10))
        assertNull(SubscriptionFormat.limitUsageLabel(null, null))
    }
}
