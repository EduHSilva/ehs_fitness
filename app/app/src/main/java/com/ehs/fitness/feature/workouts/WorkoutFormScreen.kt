package com.ehs.fitness.feature.workouts

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.EmptyNote
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.PickerField
import com.ehs.fitness.core.ui.components.PrimaryButton
import com.ehs.fitness.core.ui.components.SectionHeading
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.domain.workouts.ExerciseDraft
import com.ehs.fitness.domain.workouts.Techniques
import com.ehs.fitness.domain.workouts.WorkoutDraft
import com.ehs.fitness.domain.workouts.WorkoutFormat
import com.ehs.fitness.ui.appViewModel

@Composable
fun WorkoutFormScreen(workoutId: Int?, onClose: () -> Unit) {
    val vm: WorkoutFormViewModel = appViewModel {
        WorkoutFormViewModel(
            repository = it.workoutRepository,
            students = it.studentRepository,
            roles = it.sessionManager.session.value?.user?.roles.orEmpty(),
            workoutId = workoutId,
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
                icon = Icons.Filled.FitnessCenter,
            )
        }
        state.error != null -> Box(Modifier.fillMaxSize().padding(20.dp)) {
            PageState(
                title = "Não foi possível abrir",
                description = state.error!!,
                icon = Icons.Filled.FitnessCenter,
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
                            if (workoutId == null) "NOVO TREINO" else "EDITAR TREINO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            if (workoutId == null) "Monte seu treino" else "Ajuste seu treino",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Escolha os exercícios, séries e repetições. Cardio é medido em minutos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = vm::onNameChange,
                        label = { Text("Nome do treino") },
                        placeholder = { Text("Ex.: Treino A — Peito e tríceps") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    )
                }

                item {
                    SectionHeading(
                        title = "Exercícios (${state.exercises.size})",
                        action = {
                            TextButton(onClick = { pickerOpen = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Adicionar")
                            }
                        },
                    )
                }

                if (state.exercises.isEmpty()) {
                    item {
                        EmptyNote("Adicione exercícios do catálogo para montar o treino.")
                    }
                } else {
                    items(state.exercises, key = { it.exerciseId }) { draft ->
                        val index = state.exercises.indexOfFirst { it.exerciseId == draft.exerciseId }
                        val partnerId = WorkoutDraft.biSetPartnerId(state.exercises, draft.exerciseId)
                        ExerciseEditor(
                            draft = draft,
                            partner = state.exercises.firstOrNull { it.exerciseId == partnerId },
                            biSetCandidates = WorkoutDraft.biSetCandidates(state.exercises, draft.exerciseId),
                            first = index == 0,
                            last = index == state.exercises.lastIndex,
                            onSeries = { vm.setSeries(draft.exerciseId, it) },
                            onRepetitions = { vm.setRepetitions(draft.exerciseId, it) },
                            onLoad = { vm.setLoad(draft.exerciseId, it) },
                            onRest = { vm.setRest(draft.exerciseId, it) },
                            onMinutes = { vm.setMinutes(draft.exerciseId, it) },
                            onNotes = { vm.setNotes(draft.exerciseId, it) },
                            onTechnique = { vm.setTechnique(draft.exerciseId, it) },
                            onTechniqueSets = { vm.setTechniqueSets(draft.exerciseId, it) },
                            onDropPercent = { vm.setDropPercent(draft.exerciseId, it) },
                            onRestPauseSeconds = { vm.setRestPauseSeconds(draft.exerciseId, it) },
                            onRestPauseReps = { vm.setRestPauseReps(draft.exerciseId, it) },
                            onPair = { vm.pairBiSet(draft.exerciseId, it) },
                            onMoveUp = { vm.moveExercise(draft.exerciseId, -1) },
                            onMoveDown = { vm.moveExercise(draft.exerciseId, 1) },
                            onRemove = { vm.removeExercise(draft.exerciseId) },
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = { pickerOpen = true },
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Buscar exercício no catálogo")
                    }
                }

                item {
                    TextButton(onClick = vm::openExerciseForm, modifier = Modifier.fillMaxWidth()) {
                        Text("Criar exercício próprio")
                    }
                }

                state.formError?.let { message ->
                    item { ErrorBanner(message) }
                }

                item {
                    PrimaryButton(
                        text = if (workoutId == null) "Criar treino" else "Salvar alterações",
                        onClick = vm::save,
                        loading = state.saving,
                    )
                }
            }

            if (pickerOpen) {
                ExercisePickerDialog(
                    state = state,
                    onQuery = vm::onCatalogQueryChange,
                    onBodyPart = vm::onCatalogBodyPartChange,
                    onPick = { item ->
                        vm.addExercise(item)
                        pickerOpen = false
                    },
                    onCreateCustom = {
                        pickerOpen = false
                        vm.openExerciseForm()
                    },
                    onDismiss = { pickerOpen = false },
                )
            }

            if (state.exerciseFormOpen) {
                CustomExerciseDialog(
                    name = state.exerciseName,
                    bodyPart = state.exerciseBodyPart,
                    options = state.bodyPartOptions,
                    error = state.exerciseFormError,
                    saving = state.savingExercise,
                    onName = vm::onExerciseNameChange,
                    onBodyPart = vm::onExerciseBodyPartChange,
                    onSave = vm::saveExercise,
                    onDismiss = vm::closeExerciseForm,
                )
            }
        }
    }
}

@Composable
private fun ExerciseEditor(
    draft: ExerciseDraft,
    partner: ExerciseDraft?,
    biSetCandidates: List<ExerciseDraft>,
    first: Boolean,
    last: Boolean,
    onSeries: (String) -> Unit,
    onRepetitions: (String) -> Unit,
    onLoad: (String) -> Unit,
    onRest: (String) -> Unit,
    onMinutes: (String) -> Unit,
    onNotes: (String) -> Unit,
    onTechnique: (String) -> Unit,
    onTechniqueSets: (String) -> Unit,
    onDropPercent: (String) -> Unit,
    onRestPauseSeconds: (String) -> Unit,
    onRestPauseReps: (String) -> Unit,
    onPair: (Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val cardio = WorkoutDraft.isCardio(draft.bodyPart)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        draft.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val label = WorkoutFormat.bodyPartLabel(draft.bodyPart)
                    if (label.isNotBlank()) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onMoveUp, enabled = !first, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.ArrowUpward,
                        contentDescription = "Mover para cima",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = !last, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.ArrowDownward,
                        contentDescription = "Mover para baixo",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remover exercício",
                        tint = FitnessTheme.colors.danger,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (cardio) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(
                        value = draft.minutes,
                        onValueChange = onMinutes,
                        label = "Minutos",
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = draft.rest,
                        onValueChange = onRest,
                        label = "Descanso (s)",
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(
                        value = draft.series,
                        onValueChange = onSeries,
                        label = "Séries",
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = draft.repetitions,
                        onValueChange = onRepetitions,
                        label = "Repetições",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumberField(
                        value = draft.load,
                        onValueChange = onLoad,
                        label = "Carga (kg)",
                        modifier = Modifier.weight(1f),
                        decimal = true,
                    )
                    NumberField(
                        value = draft.rest,
                        onValueChange = onRest,
                        label = "Descanso (s)",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (!cardio) {
                PickerField(
                    label = "Técnica avançada",
                    value = Techniques.label(draft.technique),
                    options = Techniques.options.map { it.second },
                    onSelect = { index ->
                        Techniques.options.getOrNull(index)?.let { onTechnique(it.first) }
                    },
                )
                when (draft.technique) {
                    Techniques.DROP_SET -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumberField(
                            value = draft.techniqueSets,
                            onValueChange = onTechniqueSets,
                            label = "Mini-séries",
                            modifier = Modifier.weight(1f),
                        )
                        NumberField(
                            value = draft.dropPercent,
                            onValueChange = onDropPercent,
                            label = "Redução (%)",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Techniques.REST_PAUSE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NumberField(
                                value = draft.techniqueSets,
                                onValueChange = onTechniqueSets,
                                label = "Mini-séries",
                                modifier = Modifier.weight(1f),
                            )
                            NumberField(
                                value = draft.restPauseSeconds,
                                onValueChange = onRestPauseSeconds,
                                label = "Descanso curto (s)",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NumberField(
                            value = draft.restPauseReps,
                            onValueChange = onRestPauseReps,
                            label = "Reps extras",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Techniques.BI_SET -> PickerField(
                        label = "Par do bi-set",
                        value = partner?.name ?: "Selecione o par",
                        options = biSetCandidates.map { it.name },
                        onSelect = { index ->
                            biSetCandidates.getOrNull(index)?.let { onPair(it.exerciseId) }
                        },
                        enabled = biSetCandidates.isNotEmpty(),
                    )
                }
                if (draft.technique != Techniques.NONE) {
                    Text(
                        Techniques.summary(
                            draft.technique,
                            draft.techniqueSets.toIntOrNull() ?: 0,
                            draft.dropPercent.toIntOrNull() ?: 0,
                            draft.restPauseSeconds.toIntOrNull() ?: 0,
                            draft.restPauseReps.toIntOrNull() ?: 0,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = FitnessTheme.colors.subtle,
                    )
                }
            }

            OutlinedTextField(
                value = draft.notes,
                onValueChange = onNotes,
                label = { Text("Observações (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
            )
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
        ),
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
    )
}

@Composable
private fun ExercisePickerDialog(
    state: WorkoutFormUiState,
    onQuery: (String) -> Unit,
    onBodyPart: (String) -> Unit,
    onPick: (com.ehs.fitness.data.model.ExerciseCatalogItem) -> Unit,
    onCreateCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, FitnessTheme.colors.border),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Adicionar exercício", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = state.catalogQuery,
                    onValueChange = onQuery,
                    placeholder = { Text("Buscar pelo nome") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.catalogBodyPart.isBlank(),
                            onClick = { onBodyPart("") },
                            label = { Text("Todos") },
                        )
                    }
                    items(state.bodyPartOptions, key = { it.first }) { (value, label) ->
                        FilterChip(
                            selected = state.catalogBodyPart == value,
                            onClick = { onBodyPart(value) },
                            label = { Text(label) },
                        )
                    }
                }

                val results = state.filteredCatalog
                if (results.isEmpty()) {
                    EmptyNote("Nenhum exercício encontrado nesse filtro.")
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(results, key = { it.id }) { item ->
                            val added = state.exercises.any { it.exerciseId == item.id }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !added) { onPick(item) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        WorkoutFormat.bodyPartLabel(item.bodyPart),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (added) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Adicionado",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Adicionar",
                                        tint = FitnessTheme.colors.subtle,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onCreateCustom) { Text("Criar exercício") }
                    Button(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) { Text("Fechar") }
                }
            }
        }
    }
}

@Composable
private fun CustomExerciseDialog(
    name: String,
    bodyPart: String,
    options: List<Pair<String, String>>,
    error: String?,
    saving: Boolean,
    onName: (String) -> Unit,
    onBodyPart: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = options.map { it.second }
    val selected = options.indexOfFirst { it.first == bodyPart }.takeIf { it >= 0 } ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo exercício") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onName,
                    label = { Text("Nome do exercício") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                )
                PickerField(
                    label = "Grupo muscular",
                    value = labels.getOrElse(selected) { "Peito" },
                    options = labels,
                    onSelect = { index -> options.getOrNull(index)?.let { onBodyPart(it.first) } },
                    enabled = !saving,
                )
                if (error != null) {
                    ErrorBanner(error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !saving) {
                Text(if (saving) "Criando..." else "Criar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancelar") }
        },
    )
}
