package com.ehs.fitness.feature.plans

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.EmptyNote
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.FieldLabel
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.PickerField
import com.ehs.fitness.core.ui.components.PrimaryButton
import com.ehs.fitness.core.ui.components.SectionHeading
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.PlanPhaseType
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.domain.plans.MAX_LOAD_ADJUSTMENT
import com.ehs.fitness.domain.plans.MIN_LOAD_ADJUSTMENT
import com.ehs.fitness.domain.plans.Periodization
import com.ehs.fitness.domain.plans.PlanPhaseDraft
import com.ehs.fitness.ui.appViewModel
import java.time.Instant
import java.time.ZoneOffset

private val LOAD_OPTIONS: List<Int> = (MIN_LOAD_ADJUSTMENT..MAX_LOAD_ADJUSTMENT step 5).toList()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanFormScreen(planId: Int?, onClose: () -> Unit) {
    val vm: PlanFormViewModel = appViewModel {
        PlanFormViewModel(
            it.planRepository,
            it.workoutRepository,
            it.studentRepository,
            it.sessionManager.session.value?.user?.roles.orEmpty(),
            planId,
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var pickerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) {
        if (state.saved) onClose()
    }

    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingScreen("Carregando formulário...")
        }
        state.readOnly -> Box(Modifier.fillMaxSize().padding(20.dp)) {
            PageState(
                title = "Plano gerenciado",
                description = state.error.orEmpty(),
                icon = Icons.Filled.Layers,
            )
        }
        state.error != null -> Box(Modifier.fillMaxSize().padding(20.dp)) {
            PageState(
                title = "Não foi possível abrir",
                description = state.error!!,
                icon = Icons.Filled.Layers,
                actionLabel = "Tentar novamente",
                onAction = vm::load,
                isError = true,
            )
        }
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            if (planId == null) "NOVO PLANO" else "EDITAR PLANO",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitnessTheme.colors.secondary,
                        )
                        Text(
                            if (planId == null) "Monte sua periodização" else "Ajuste o plano",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Defina a duração e encadeie as fases. Cada fase reaproveita os treinos cadastrados.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = vm::onNameChange,
                        label = { Text("Nome do plano") },
                        placeholder = { Text("Ex.: Hipertrofia 90 dias") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FieldLabel("Início")
                        OutlinedButton(
                            onClick = { pickerOpen = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                Periodization.formatDateBr(state.startDate),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NumberField(
                            value = state.durationWeeks,
                            onValueChange = vm::onDurationWeeksChange,
                            label = "Duração (semanas)",
                        )
                        Text(
                            "${state.durationDays} dias · fases somam ${state.phaseWeeks} semanas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (state.durationMismatch) {
                            TextButton(onClick = vm::syncDuration) {
                                Text("Usar a soma das fases (${state.phaseWeeks})")
                            }
                        }
                    }
                }

                item {
                    SectionHeading(title = "Fases (${state.phases.size})")
                }

                if (state.phases.isEmpty()) {
                    item { EmptyNote("Adicione pelo menos uma fase ao plano.") }
                } else {
                    itemsIndexed(state.phases) { index, phase ->
                        PhaseEditor(
                            index = index,
                            phase = phase,
                            workouts = state.workouts,
                            first = index == 0,
                            last = index == state.phases.lastIndex,
                            onType = { vm.changePhaseType(index, it) },
                            onWeeks = { vm.setPhaseWeeks(index, it) },
                            onLoad = { vm.setPhaseLoad(index, it) },
                            onNotes = { vm.setPhaseNotes(index, it) },
                            onToggleWorkout = { vm.toggleWorkout(index, it) },
                            onMoveUp = { vm.movePhase(index, -1) },
                            onMoveDown = { vm.movePhase(index, 1) },
                            onRemove = { vm.removePhase(index) },
                        )
                    }
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Periodization.phaseTypeOptions.size) { position ->
                            val type = Periodization.phaseTypeOptions[position]
                            OutlinedButton(
                                onClick = { vm.addPhase(type) },
                                enabled = state.phases.size < 12,
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    Periodization.phaseTypeLabel(type),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                if (state.timeline.isNotEmpty()) {
                    item { SectionHeading(title = "Linha do tempo") }
                    items(state.timeline.size, key = { "preview-$it" }) { index ->
                        val item = state.timeline[index]
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, FitnessTheme.colors.border),
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${item.position}. ${Periodization.phaseTypeLabel(item.phase.type)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    Periodization.dateRange(item.startDate, item.endDate) +
                                        " · ${item.phase.durationWeeks} sem · " +
                                        Periodization.loadAdjustmentLabel(item.phase.loadAdjustmentPercent),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    if (item.phase.workouts.isEmpty()) {
                                        "Nenhum treino vinculado"
                                    } else {
                                        item.phase.workouts.joinToString(", ") { it.name }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FitnessTheme.colors.subtle,
                                )
                            }
                        }
                    }
                }

                state.workoutsError?.let { message ->
                    item { ErrorBanner(message) }
                }

                state.formError?.let { message ->
                    item { ErrorBanner(message) }
                }

                item {
                    PrimaryButton(
                        text = if (planId == null) "Criar plano" else "Salvar alterações",
                        onClick = vm::save,
                        loading = state.saving,
                    )
                }
            }

            if (pickerOpen) {
                val initial = Periodization.parseIsoDate(state.startDate)
                    ?.atStartOfDay(ZoneOffset.UTC)
                    ?.toInstant()
                    ?.toEpochMilli()
                val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
                DatePickerDialog(
                    onDismissRequest = { pickerOpen = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pickerState.selectedDateMillis?.let { millis ->
                                    val date = Instant.ofEpochMilli(millis)
                                        .atZone(ZoneOffset.UTC)
                                        .toLocalDate()
                                    vm.onStartDateChange(date.toString())
                                }
                                pickerOpen = false
                            },
                        ) { Text("Confirmar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { pickerOpen = false }) { Text("Cancelar") }
                    },
                ) {
                    DatePicker(state = pickerState)
                }
            }
        }
    }
}

@Composable
private fun PhaseEditor(
    index: Int,
    phase: PlanPhaseDraft,
    workouts: List<Workout>,
    first: Boolean,
    last: Boolean,
    onType: (PlanPhaseType) -> Unit,
    onWeeks: (String) -> Unit,
    onLoad: (Int) -> Unit,
    onNotes: (String) -> Unit,
    onToggleWorkout: (Workout) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${index + 1}ª fase · ${Periodization.phaseTypeLabel(phase.type)}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onMoveUp, enabled = !first, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = "Mover fase para cima",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = !last, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.ArrowDownward,
                        contentDescription = "Mover fase para baixo",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remover fase",
                        tint = FitnessTheme.colors.danger,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            PickerField(
                label = "Tipo da fase",
                value = Periodization.phaseTypeLabel(phase.type),
                options = Periodization.phaseTypeOptions.map(Periodization::phaseTypeLabel),
                onSelect = { position ->
                    Periodization.phaseTypeOptions.getOrNull(position)?.let(onType)
                },
            )

            NumberField(
                value = phase.durationWeeks.toString(),
                onValueChange = onWeeks,
                label = "Semanas da fase",
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Ajuste de carga · ${Periodization.loadAdjustmentLabel(phase.loadAdjustmentPercent)}")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LOAD_OPTIONS.size) { position ->
                        val option = LOAD_OPTIONS[position]
                        FilterChip(
                            selected = option == phase.loadAdjustmentPercent,
                            onClick = { onLoad(option) },
                            label = { Text(if (option > 0) "+$option%" else "$option%") },
                        )
                    }
                }
            }

            Text(
                Periodization.phaseTypeHint(phase.type),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = phase.notes,
                onValueChange = onNotes,
                label = { Text("Observação da fase") },
                placeholder = { Text("Ex.: foco em técnica e amplitude") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Treinos da fase")
                if (workouts.isEmpty()) {
                    Text(
                        "Cadastre treinos para vinculá-los às fases.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(workouts.size, key = { workouts[it].id }) { position ->
                            val workout = workouts[position]
                            FilterChip(
                                selected = phase.workouts.any { it.id == workout.id },
                                onClick = { onToggleWorkout(workout) },
                                label = {
                                    Text(
                                        workout.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
    )
}
