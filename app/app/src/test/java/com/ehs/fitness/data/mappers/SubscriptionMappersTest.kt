package com.ehs.fitness.data.mappers

import com.ehs.fitness.data.remote.AppEntitlementDto
import com.ehs.fitness.data.remote.SubscriptionMeDto
import com.ehs.fitness.data.remote.SubscriptionSummaryDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionMappersTest {
    private val freeDto = SubscriptionMeDto(
        userId = "u1",
        admin = false,
        subscription = null,
        apps = mapOf(
            "FITNESS" to AppEntitlementDto(
                plan = "FREE",
                features = mapOf("unlimitedStudents" to false, "unlimitedLibrary" to false),
                limits = mapOf("activeStudents" to 10, "workoutTemplates" to 5, "mealTemplates" to 5),
            ),
        ),
    )

    @Test
    fun `mapeia o entitlement gratuito do Fitness`() {
        val overview = Mappers.subscriptionOverview(freeDto)
        assertFalse(overview.admin)
        assertEquals("FREE", overview.appPlan)
        assertFalse(overview.unlimitedStudents)
        assertFalse(overview.unlimitedLibrary)
        assertEquals(10, overview.activeStudentsLimit)
        assertEquals(5, overview.workoutTemplatesLimit)
        assertEquals(5, overview.mealTemplatesLimit)
        assertNull(overview.subscription)
    }

    @Test
    fun `mapeia assinatura paga e normaliza status e ciclo`() {
        val dto = SubscriptionMeDto(
            userId = "u1",
            admin = false,
            subscription = SubscriptionSummaryDto(
                planCode = "fitness",
                planName = "Fitness",
                cycle = "monthly",
                status = "active",
                currentPeriodEnd = " 2027-01-24T15:00:00Z ",
                cancelAtPeriodEnd = true,
            ),
            apps = mapOf(
                "FITNESS" to AppEntitlementDto(
                    plan = "pay",
                    features = mapOf("unlimitedStudents" to true, "unlimitedLibrary" to true),
                    limits = mapOf("activeStudents" to null, "workoutTemplates" to null, "mealTemplates" to null),
                ),
            ),
        )
        val overview = Mappers.subscriptionOverview(dto)
        assertEquals("PAY", overview.appPlan)
        assertTrue(overview.unlimitedStudents)
        assertTrue(overview.unlimitedLibrary)
        assertNull(overview.activeStudentsLimit)
        assertEquals("FITNESS", overview.subscription?.planCode)
        assertEquals("MONTHLY", overview.subscription?.cycle)
        assertEquals("ACTIVE", overview.subscription?.status)
        assertEquals("2027-01-24T15:00:00Z", overview.subscription?.currentPeriodEnd)
        assertEquals(true, overview.subscription?.cancelAtPeriodEnd)
    }

    @Test
    fun `sem entitlement cai para free padrao`() {
        val overview = Mappers.subscriptionOverview(SubscriptionMeDto(userId = "u1", admin = true, apps = emptyMap()))
        assertTrue(overview.admin)
        assertEquals("FREE", overview.appPlan)
        assertFalse(overview.unlimitedStudents)
        assertNull(overview.activeStudentsLimit)
    }
}
