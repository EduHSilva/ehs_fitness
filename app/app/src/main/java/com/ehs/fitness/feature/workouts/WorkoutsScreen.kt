package com.ehs.fitness.feature.workouts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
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
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.TrainingPlan
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.domain.plans.Periodization
import com.ehs.fitness.domain.workouts.WorkoutFormat
import com.ehs.fitness.ui.appViewModel

@Composable
fun WorkoutsScreen(
    onStartWorkout: (Int) -> Unit,
    onCreateWorkout: () -> Unit,
    onEditWorkout: (Int) -> Unit,
) {
    val vm: WorkoutsViewModel = appViewModel {
        WorkoutsViewModel(
            it.workoutRepository,
            it.trainingRepository,
            it.studentRepository,
            it.loadOverrides,
            it.planRepository,
            it.sessionManager.session.value?.user?.roles.orEmpty(),
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Workout?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshTrainingState()
        vm.refreshOnResume()
    }

    RefreshableLazyColumn(
        isRefreshing = state.refreshing,
        onRefresh = { vm.load(silent = true) },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IntroBanner(
                eyebrow = "Sua biblioteca",
                title = "Seus treinos",
                description = "Revise os exercícios e acompanhe sua rotina.",
                icon = Icons.Filled.FitnessCenter,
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
                    Button(
                        onClick = onCreateWorkout,
                        shape = RoundedCornerShape(9.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Novo treino")
                    }
                }
            }
        }

        item {
            val manager = state.managedBy
            EmptyNote(
                when {
                    manager != null -> "Gerenciado por $manager."
                    state.canManage -> "Crie, edite e organize seus treinos por aqui."
                    else -> "Para criar ou editar treinos, acesse a versão web do EHS Fitness."
                },
            )
        }

        state.activePlan?.let { plan ->
            item { ActivePlanNote(plan) }
        }

        state.actionError?.let { message ->
            item { ErrorBanner(message) }
        }

        when {
            state.loading -> item { LoadingScreen("Carregando treinos...") }
            state.error != null -> item {
                PageState(
                    title = "Não foi possível carregar",
                    description = state.error!!,
                    icon = Icons.Filled.FitnessCenter,
                    actionLabel = "Tentar novamente",
                    onAction = { vm.load() },
                    isError = true,
                )
            }
            state.workouts.isEmpty() -> item {
                PageState(
                    title = "Nenhum treino cadastrado",
                    description = if (state.canManage) {
                        "Crie seu primeiro treino para começar."
                    } else {
                        "O profissional responsável ainda não cadastrou treinos para você."
                    },
                    icon = Icons.Filled.FitnessCenter,
                )
            }
            else -> items(state.workouts, key = { it.id }) { workout ->
                WorkoutCard(
                    workout = workout,
                    expanded = state.expandedId == workout.id,
                    active = state.activeWorkoutId == workout.id,
                    canManage = state.canManage,
                    deleting = state.deletingId == workout.id,
                    onToggle = { vm.toggleExpanded(workout.id) },
                    onStart = { onStartWorkout(workout.id) },
                    onEdit = { onEditWorkout(workout.id) },
                    onDelete = { pendingDelete = workout },
                )
            }
        }
    }

    pendingDelete?.let { workout ->
        ConfirmDialog(
            title = "Excluir treino",
            message = "O treino \"${workout.name}\" será removido da sua biblioteca.",
            confirmLabel = "Excluir",
            destructive = true,
            onConfirm = {
                vm.delete(workout.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun ActivePlanNote(plan: TrainingPlan) {
    val phase = Periodization.currentPhase(plan)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = FitnessTheme.colors.primarySoft,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Filled.Layers,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    "Plano ativo · ${plan.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    listOfNotNull(
                        if (plan.currentWeek > 0) {
                            "Semana ${plan.currentWeek} de ${plan.durationWeeks}"
                        } else {
                            null
                        },
                        phase?.let(Periodization::phaseLabel),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WorkoutCard(
    workout: Workout,
    expanded: Boolean,
    active: Boolean,
    canManage: Boolean,
    deleting: Boolean,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(FitnessTheme.colors.primarySoft, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(workout.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        WorkoutFormat.exerciseCountLabel(workout.exercises.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onStart,
                    enabled = workout.exercises.isNotEmpty(),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(
                        if (active) "Continuar" else "Treinar",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Recolher" else "Expandir",
                    tint = FitnessTheme.colors.subtle,
                    modifier = Modifier.size(20.dp),
                )
            }

            if (expanded) {
                HorizontalDivider(color = FitnessTheme.colors.border)
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    workout.exercises.forEachIndexed { index, exercise ->
                        if (index > 0) HorizontalDivider(color = FitnessTheme.colors.border.copy(alpha = 0.6f))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                exercise.name,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                WorkoutFormat.exerciseDetail(exercise),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        OutlinedButton(
                            onClick = onEdit,
                            enabled = !deleting,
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
                            enabled = !deleting,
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
}
