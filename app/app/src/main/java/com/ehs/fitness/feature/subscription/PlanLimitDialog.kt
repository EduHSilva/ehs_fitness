package com.ehs.fitness.feature.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.links.fitnessPlanUrl
import com.ehs.fitness.core.links.openExternal
import com.ehs.fitness.domain.subscription.SubscriptionFormat

/**
 * Diálogo global do 402 `PLAN_LIMIT_EXCEEDED`: mostra a mensagem do backend (ou fallback),
 * o uso atual e leva à página de planos no site, já que a assinatura não é feita no app.
 */
@Composable
fun PlanLimitDialog() {
    val prompt by PlanLimitCenter.prompt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val current = prompt ?: return

    val featureLabel = SubscriptionFormat.limitFeatureLabel(current.feature)
    val usageLabel = SubscriptionFormat.limitUsageLabel(current.limit, current.current)
    val message = current.message?.takeIf { it.isNotBlank() && !it.startsWith("Falha na API") }
        ?: "Você atingiu um limite do plano gratuito. Assine o plano profissional no site para liberar mais."

    AlertDialog(
        onDismissRequest = { PlanLimitCenter.dismiss() },
        title = { Text("Limite do plano gratuito") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (featureLabel != null) {
                    Text(
                        featureLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(message, style = MaterialTheme.typography.bodyMedium)
                if (usageLabel != null) {
                    Text(
                        usageLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "O plano profissional libera alunos ativos e biblioteca ilimitados. A contratação e o gerenciamento são feitos no site do Fitness.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    PlanLimitCenter.dismiss()
                    openExternal(context, fitnessPlanUrl)
                },
            ) {
                Text("Ver plano no site")
            }
        },
        dismissButton = {
            TextButton(onClick = { PlanLimitCenter.dismiss() }) {
                Text("Fechar")
            }
        },
    )
}
