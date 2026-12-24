package com.ehs.fitness.feature.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ehs.fitness.core.ui.components.CardTitle
import com.ehs.fitness.core.ui.components.ContentCard
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.PrimaryButton
import com.ehs.fitness.core.ui.components.Tag
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.domain.subscription.SubscriptionFormat

/** Cartão de status do plano no Perfil; compra e portal ficam no site. */
@Composable
fun SubscriptionCard(
    state: SubscriptionUiState,
    onRetry: () -> Unit,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = state.overview
    ContentCard(modifier) {
        CardTitle(
            title = "Plano e assinatura",
            action = {
                if (overview != null) {
                    val paid = SubscriptionFormat.isPaid(overview)
                    Tag(
                        text = SubscriptionFormat.statusTag(overview),
                        color = if (paid) FitnessTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        background = if (paid) FitnessTheme.colors.successSoft else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                    )
                }
            },
        )
        Spacer(Modifier.height(10.dp))

        when {
            state.loading && overview == null -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "Carregando plano e assinatura...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            overview == null -> {
                ErrorBanner(
                    message = state.error ?: "Não foi possível carregar o plano e a assinatura.",
                    onRetry = onRetry,
                )
            }
            else -> {
                val paid = SubscriptionFormat.isPaid(overview)
                Text(
                    SubscriptionFormat.statusLabel(overview),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    SubscriptionFormat.detailLabel(overview),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    SubscriptionFormat.limitsSummary(overview),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (!overview.admin) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (paid) {
                            "Para cancelar, trocar o cartão ou mudar de plano, use o site do Fitness."
                        } else {
                            "A contratação do plano profissional é feita no site do Fitness."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state.error != null) {
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(message = state.error, onRetry = onRetry)
                }

                if (!overview.admin) {
                    Spacer(Modifier.height(12.dp))
                    if (paid) {
                        OutlinedButton(
                            onClick = onOpenPlan,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text("Gerenciar assinatura no site")
                        }
                    } else {
                        PrimaryButton(
                            text = "Ver planos no site",
                            onClick = onOpenPlan,
                        )
                    }
                }
            }
        }
    }
}
