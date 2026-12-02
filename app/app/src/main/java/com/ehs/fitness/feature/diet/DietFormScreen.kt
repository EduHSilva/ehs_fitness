package com.ehs.fitness.feature.diet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.EmptyNote
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.PrimaryButton
import com.ehs.fitness.core.ui.components.SectionHeading
import com.ehs.fitness.core.ui.components.Subtitle
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.FoodOption
import com.ehs.fitness.domain.diet.MealDraft
import com.ehs.fitness.domain.diet.MealFoodDraft
import com.ehs.fitness.ui.appViewModel
import kotlin.math.roundToInt

private val HOUR_SUGGESTIONS = listOf("07:00", "10:00", "12:00", "15:00", "19:00", "22:00")

@Composable
fun DietFormScreen(mealId: Int?, onClose: () -> Unit) {
    val vm: DietFormViewModel = appViewModel {
        DietFormViewModel(
            it.dietRepository,
            it.studentRepository,
            it.sessionManager.session.value?.user?.roles.orEmpty(),
            mealId,
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()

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
                icon = Icons.Filled.Restaurant,
            )
        }
        state.error != null -> Box(Modifier.fillMaxSize().padding(20.dp)) {
            PageState(
                title = "Não foi possível abrir",
                description = state.error!!,
                icon = Icons.Filled.Restaurant,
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
                            if (mealId == null) "NOVA REFEIÇÃO" else "EDITAR REFEIÇÃO",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitnessTheme.colors.secondary,
                        )
                        Text(
                            if (mealId == null) "Monte sua refeição" else "Ajuste sua refeição",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Escolha os alimentos do catálogo e informe a quantidade em gramas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = vm::onNameChange,
                        label = { Text("Nome da refeição") },
                        placeholder = { Text("Ex.: Almoço") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.hour,
                        onValueChange = vm::onHourChange,
                        label = { Text("Horário (HH:mm)") },
                        placeholder = { Text("12:00") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HOUR_SUGGESTIONS) { hour ->
                            FilterChip(
                                selected = state.hour == hour,
                                onClick = { vm.onHourChange(hour) },
                                label = { Text(hour) },
                            )
                        }
                    }
                }

                item {
                    SectionHeading(title = "Alimentos (${state.foods.size})")
                }

                if (state.foods.isEmpty()) {
                    item { EmptyNote("Busque alimentos e adicione à refeição.") }
                } else {
                    items(state.foods, key = { it.food.id }) { draft ->
                        FoodEditor(
                            draft = draft,
                            onQuantity = { vm.setQuantity(draft.food.id, it) },
                            onObservation = { vm.setObservation(draft.food.id, it) },
                            onPortion = { count -> vm.applyPortion(draft.food.id, count) },
                            onRemove = { vm.removeFood(draft.food.id) },
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, FitnessTheme.colors.border),
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = state.query,
                                onValueChange = vm::onQueryChange,
                                placeholder = { Text("Buscar alimento (mín. 2 letras)") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (state.searching) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                            )

                            state.searchError?.let { message -> ErrorBanner(message) }

                            if (state.results.isNotEmpty()) {
                                HorizontalDivider(color = FitnessTheme.colors.border)
                                state.results.take(8).forEach { food ->
                                    FoodResultRow(
                                        food = food,
                                        added = state.foods.any { it.food.id == food.id },
                                        onAdd = { vm.addFood(food) },
                                    )
                                }
                                if (state.results.size > 8) {
                                    Subtitle("Refine a busca para ver outros ${state.results.size - 8} resultados.")
                                }
                            }
                        }
                    }
                }

                if (state.totals.isNotBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = FitnessTheme.colors.secondarySoft,
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Total da refeição", style = MaterialTheme.typography.labelMedium)
                                Text(state.totals, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                state.formError?.let { message ->
                    item { ErrorBanner(message) }
                }

                item {
                    PrimaryButton(
                        text = if (mealId == null) "Criar refeição" else "Salvar alterações",
                        onClick = vm::save,
                        loading = state.saving,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodEditor(
    draft: MealFoodDraft,
    onQuantity: (String) -> Unit,
    onObservation: (String) -> Unit,
    onPortion: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val food = draft.food
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    food.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Remover alimento",
                        tint = FitnessTheme.colors.danger,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.quantity,
                    onValueChange = onQuantity,
                    label = { Text("Qtd. (g)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                )
                OutlinedTextField(
                    value = draft.observation,
                    onValueChange = onObservation,
                    label = { Text("Observação (opcional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.6f),
                    shape = RoundedCornerShape(8.dp),
                )
            }

            val hint = MealDraft.portionHint(food)
            if (hint.isNotBlank()) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(1, 2, 3)) { count ->
                        val grams = (food.portionGrams * count).roundToInt()
                        FilterChip(
                            selected = draft.quantity.toIntOrNull() == grams,
                            onClick = { onPortion(count) },
                            label = { Text("$count · ${grams} g") },
                        )
                    }
                }
            }

            val macros = MealDraft.portionMacros(draft)
            if (macros.isNotBlank()) {
                Text(
                    macros,
                    style = MaterialTheme.typography.bodySmall,
                    color = FitnessTheme.colors.subtle,
                )
            }
        }
    }
}

@Composable
private fun FoodResultRow(food: FoodOption, added: Boolean, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !added, onClick = onAdd)
            .padding(vertical = 9.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                food.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val hint = MealDraft.portionHint(food).ifBlank { MealDraft.foodMacros(food) }
            if (hint.isNotBlank()) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.Filled.Add,
            contentDescription = if (added) "Adicionado" else "Adicionar",
            tint = if (added) FitnessTheme.colors.subtle else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}
