package com.ehs.fitness.domain.subscription

import com.ehs.fitness.data.model.SubscriptionOverview
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Rótulos e limites exibidos no Perfil e no diálogo de 402 do plano gratuito. */
object SubscriptionFormat {
    const val FREE_ACTIVE_STUDENTS = 10
    const val FREE_WORKOUT_TEMPLATES = 5
    const val FREE_MEAL_TEMPLATES = 5

    fun isPaid(overview: SubscriptionOverview): Boolean =
        overview.admin ||
            overview.appPlan.equals("PAY", ignoreCase = true) ||
            overview.unlimitedStudents ||
            overview.unlimitedLibrary

    fun statusLabel(overview: SubscriptionOverview): String = when {
        overview.admin -> "Acesso ADMIN ilimitado"
        isPaid(overview) -> "Plano profissional ativo"
        else -> "Plano gratuito"
    }

    fun statusTag(overview: SubscriptionOverview): String = when {
        overview.admin -> "ADMIN"
        isPaid(overview) -> "Profissional"
        else -> "Gratuito"
    }

    fun subscriptionStatusLabel(status: String?): String = when (status.orEmpty().trim().uppercase()) {
        "PENDING" -> "Pagamento pendente"
        "TRIALING" -> "Em teste grátis"
        "ACTIVE" -> "Ativa"
        "GRACE" -> "Em carência"
        "CANCELED" -> "Cancelada"
        else -> "Sem assinatura"
    }

    fun detailLabel(overview: SubscriptionOverview): String = when {
        overview.admin -> "Contas ADMIN têm todos os recursos liberados, sem assinatura."
        !isPaid(overview) -> "No plano gratuito você acompanha até $FREE_ACTIVE_STUDENTS alunos ativos e salva até $FREE_WORKOUT_TEMPLATES modelos de treino e $FREE_MEAL_TEMPLATES modelos de refeição."
        else -> paidDetail(overview)
    }

    private fun paidDetail(overview: SubscriptionOverview): String {
        val subscription = overview.subscription ?: return "Seu plano profissional está ativo."
        val parts = mutableListOf<String>()
        val planName = subscription.planName.ifBlank { "Plano profissional" }
        parts.add(planName)
        parts.add(subscriptionStatusLabel(subscription.status))
        formatDate(subscription.currentPeriodEnd)?.let { date ->
            parts.add(if (subscription.cancelAtPeriodEnd) "cancelamento em $date" else "renova/expira em $date")
        }
        if (subscription.cancelAtPeriodEnd && subscription.currentPeriodEnd == null) {
            parts.add("cancelamento agendado para o fim do período")
        }
        return parts.joinToString(" · ")
    }

    fun periodLabel(overview: SubscriptionOverview): String? {
        if (!isPaid(overview) || overview.admin) return null
        val subscription = overview.subscription ?: return null
        val date = formatDate(subscription.currentPeriodEnd) ?: return null
        return if (subscription.cancelAtPeriodEnd) "Cancelamento em $date" else "Renova/expira em $date"
    }

    fun activeStudentsLimit(overview: SubscriptionOverview): Int? = when {
        isPaid(overview) || overview.unlimitedStudents -> null
        overview.activeStudentsLimit != null -> overview.activeStudentsLimit
        else -> FREE_ACTIVE_STUDENTS
    }

    fun workoutTemplatesLimit(overview: SubscriptionOverview): Int? = when {
        isPaid(overview) || overview.unlimitedLibrary -> null
        overview.workoutTemplatesLimit != null -> overview.workoutTemplatesLimit
        else -> FREE_WORKOUT_TEMPLATES
    }

    fun mealTemplatesLimit(overview: SubscriptionOverview): Int? = when {
        isPaid(overview) || overview.unlimitedLibrary -> null
        overview.mealTemplatesLimit != null -> overview.mealTemplatesLimit
        else -> FREE_MEAL_TEMPLATES
    }

    fun limitsSummary(overview: SubscriptionOverview): String {
        if (isPaid(overview)) {
            return "Alunos ativos, modelos de treino e modelos de refeição ilimitados."
        }
        val students = activeStudentsLimit(overview) ?: FREE_ACTIVE_STUDENTS
        val workouts = workoutTemplatesLimit(overview) ?: FREE_WORKOUT_TEMPLATES
        val meals = mealTemplatesLimit(overview) ?: FREE_MEAL_TEMPLATES
        return "Até $students alunos ativos, $workouts modelos de treino e $meals modelos de refeição."
    }

    fun formatDate(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        val date = runCatching {
            OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
        }.recoverCatching {
            Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
        }.getOrNull() ?: return null
        return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }

    fun limitFeatureLabel(feature: String?): String? = when (feature.orEmpty().trim()) {
        "activeStudents" -> "Alunos ativos"
        "workoutTemplates" -> "Modelos de treino"
        "mealTemplates" -> "Modelos de refeição"
        else -> null
    }

    fun limitUsageLabel(limit: Int?, current: Int?): String? = when {
        limit != null && current != null -> "Uso atual: $current de $limit"
        limit != null -> "Limite de $limit"
        else -> null
    }
}
