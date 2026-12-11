package com.ehs.fitness.feature.plans

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.ConfirmDialog
import com.ehs.fitness.core.ui.components.EmptyNote
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.IntroBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.RefreshableLazyColumn
import com.ehs.fitness.core.ui.components.Tag
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.PlanPhase
import com.ehs.fitness.data.model.PlanStatus
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.domain.plans.Periodization
import com.ehs.fitness.ui.appViewModel

@Composable
fun PlansScreen(
    onCreatePlan: () -> Unit,
    onEditPlan: (Int) -> Unit,
) {
    val vm: PlansViewModel = appViewModel {
        PlansViewModel(
            it.planRepository,
            it.studentRepository,
            it.sessionManager.session.value?.user?.roles.orEmpty(),
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<TrainingPlan?>(null) }
    var pendingActivate by remember { mutableStateOf<TrainingPlan?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshOnResume() }

    RefreshableLazyColumn(
        isRefreshing = state.refreshing,
        onRefresh = { vm.load(silent = true) },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IntroBanner(
                eyebrow = "Sua programação",
                title = "Planos de treino",
                description = "Encadeie adaptação, progressão de carga e deload reaproveitando os treinos cadastrados.",
                icon = Icons.Filled.Layers,
            )
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { vm.load() },
                    enabled = !state.loading,
                    shape = RoundedCornerShape(9.dp),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Atualizar", modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Atualizar")
                }
                if (state.canManage) {
                    Button(onClick = onCreatePlan, shape = RoundedCornerShape(9.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Novo plano")
                    }
                }
            }
        }

        item {
            val manager = state.managedBy
            EmptyNote(
                when {
                    manager != null -> "Gerenciado por $manager."
                    state.canManage -> "Crie o plano, defina a duração e encadeie as fases."
                    else -> "Para criar ou editar planos, acesse a versão web do EHS Fitness."
                },
            )
        }

        state.actionError?.let { message ->
            item { ErrorBanner(message) }
        }

        when {
            state.loading -> item { LoadingScreen("Carregando planos...") }
            state.error != null -> item {
                PageState(
                    title = "Não foi possível carregar",
                    description = state.error!!,
                    icon = Icons.Filled.Layers,
                    actionLabel = "Tentar novamente",
                    onAction = { vm.load() },
                    isError = true,
                )
            }
            state.plans.isEmpty() -> item {
                PageState(
                    title = "Nenhum plano cadastrado",
                    description = if (state.canManage) {
                        "Crie o primeiro plano para organizar sua periodização."
                    } else {
                        "O profissional responsável ainda não cadastrou um plano de periodização."
                    },
                    icon = Icons.Filled.Layers,
                )
            }
            else -> items(state.plans, key = { it.id }) { plan ->
                PlanCard(
                    plan = plan,
                    canManage = state.canManage,
                    activating = state.activatingId == plan.id,
                    deleting = state.deletingId == plan.id,
                    onActivate = { pendingActivate = plan },
                    onEdit = { onEditPlan(plan.id) },
                    onDelete = { pendingDelete = plan },
                )
            }
        }
    }

    pendingActivate?.let { plan ->
        ConfirmDialog(
            title = "Ativar plano",
            message = "\"${plan.name}\" passa a ser o plano ativo. O plano ativo atual é encerrado.",
            confirmLabel = "Ativar",
            onConfirm = {
                vm.activate(plan.id)
                pendingActivate = null
            },
            onDismiss = { pendingActivate = null },
        )
    }

    pendingDelete?.let { plan ->
        ConfirmDialog(
            title = "Excluir plano",
            message = "Deseja excluir \"${plan.name}\"? As fases e os vínculos com treinos são removidos.",
            confirmLabel = "Excluir",
            destructive = true,
            onConfirm = {
                vm.delete(plan.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun PlanCard(
    plan: TrainingPlan,
    canManage: Boolean,
    activating: Boolean,
    deleting: Boolean,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val currentPhase = Periodization.currentPhase(plan)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(plan.name, style = MaterialTheme.typography.titleMedium)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusTag(plan.status)
                            if (plan.status == PlanStatus.ACTIVE && plan.currentWeek > 0) {
                                Text(
                                    "Semana ${plan.currentWeek} de ${plan.durationWeeks}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        "${plan.durationWeeks} sem",
                        style = MaterialTheme.typography.labelSmall,
                        color = FitnessTheme.colors.subtle,
                    )
                }
                Text(
                    Periodization.dateRange(plan.startDate, Periodization.planEndDate(plan)) +
                        " · ${Periodization.planDays(plan.durationWeeks)} dias",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                currentPhase?.let { phase ->
                    Text(
                        "Fase atual: ${Periodization.phaseLabel(phase)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (plan.phases.isNotEmpty()) {
                HorizontalDivider(color = FitnessTheme.colors.border)
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    plan.phases.forEachIndexed { index, phase ->
                        if (index > 0) HorizontalDivider(color = FitnessTheme.colors.border.copy(alpha = 0.6f))
                        PhaseRow(
                            phase = phase,
                            current = currentPhase != null && phase.position == currentPhase.position,
                        )
                    }
                }
            }

            if (canManage) {
                HorizontalDivider(color = FitnessTheme.colors.border)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (plan.status != PlanStatus.ACTIVE) {
                        OutlinedButton(
                            onClick = onActivate,
                            enabled = !activating && !deleting,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = FitnessTheme.colors.success,
                            ),
                        ) {
                            if (activating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = FitnessTheme.colors.success,
                                )
                            } else {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.size(6.dp))
                            Text("Ativar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onEdit,
                        enabled = !activating && !deleting,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Editar", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        enabled = !activating && !deleting,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = FitnessTheme.colors.danger,
                        ),
                    ) {
                        if (deleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = FitnessTheme.colors.danger,
                            )
                        } else {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(Modifier.size(6.dp))
                        Text("Excluir", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseRow(phase: PlanPhase, current: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                Periodization.phaseLabel(phase),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f),
            )
            if (current) {
                Box(
                    Modifier
                        .background(FitnessTheme.colors.successSoft, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        "Atual",
                        style = MaterialTheme.typography.labelSmall,
                        color = FitnessTheme.colors.success,
                    )
                }
            }
        }
        Text(
            listOfNotNull(
                Periodization.dateRange(phase.startDate, phase.endDate).takeIf { it.isNotBlank() },
                "${phase.durationWeeks} sem",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (phase.notes.isNotBlank()) {
            Text(
                phase.notes,
                style = MaterialTheme.typography.bodySmall,
                color = FitnessTheme.colors.subtle,
            )
        }
        Text(
            if (phase.workouts.isEmpty()) {
                "Nenhum treino vinculado"
            } else {
                phase.workouts.joinToString(", ") { it.name }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusTag(status: PlanStatus) {
    val (color, background) = when (status) {
        PlanStatus.ACTIVE -> FitnessTheme.colors.success to FitnessTheme.colors.successSoft
        PlanStatus.DRAFT -> FitnessTheme.colors.warning to FitnessTheme.colors.warningSoft
        PlanStatus.ENDED -> FitnessTheme.colors.subtle to MaterialTheme.colorScheme.surfaceVariant
    }
    Tag(text = Periodization.statusLabel(status), color = color, background = background)
}
