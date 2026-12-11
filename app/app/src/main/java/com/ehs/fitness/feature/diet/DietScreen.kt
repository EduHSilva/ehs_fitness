package com.ehs.fitness.feature.diet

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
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
import com.ehs.fitness.data.model.Meal
import com.ehs.fitness.domain.diet.MealDraft
import com.ehs.fitness.domain.diet.NutritionFormat
import com.ehs.fitness.ui.appViewModel

@Composable
fun DietScreen(
    onCreateMeal: () -> Unit,
    onEditMeal: (Int) -> Unit,
    onOpenShoppingList: () -> Unit,
) {
    val vm: DietViewModel = appViewModel {
        DietViewModel(
            it.dietRepository,
            it.studentRepository,
            it.sessionManager.session.value?.user?.roles.orEmpty(),
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    var pendingDelete by remember { mutableStateOf<Meal?>(null) }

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
                eyebrow = "Seu plano alimentar",
                title = "Alimentação",
                description = "Consulte e organize as refeições da sua rotina.",
                icon = Icons.Filled.Restaurant,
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
                OutlinedButton(
                    onClick = onOpenShoppingList,
                    enabled = !state.loading,
                    shape = RoundedCornerShape(9.dp),
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Lista de compras")
                }
                if (state.canManage) {
                    Button(onClick = onCreateMeal, shape = RoundedCornerShape(9.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Nova refeição")
                    }
                }
            }
        }

        item {
            val manager = state.managedBy
            EmptyNote(
                when {
                    manager != null -> "Gerenciado por $manager."
                    state.canManage -> "Crie, edite e organize suas refeições por aqui."
                    else -> "Para alterar a dieta, acesse a versão web do EHS Fitness."
                },
            )
        }

        state.actionError?.let { message ->
            item { ErrorBanner(message) }
        }

        when {
            state.loading -> item { LoadingScreen("Carregando refeições...") }
            state.error != null -> item {
                PageState(
                    title = "Não foi possível carregar",
                    description = state.error!!,
                    icon = Icons.Filled.Restaurant,
                    actionLabel = "Tentar novamente",
                    onAction = { vm.load() },
                    isError = true,
                )
            }
            state.meals.isEmpty() -> item {
                PageState(
                    title = "Nenhuma refeição cadastrada",
                    description = if (state.canManage) {
                        "Crie sua primeira refeição para começar."
                    } else {
                        "O profissional responsável ainda não cadastrou refeições para você."
                    },
                    icon = Icons.Filled.Restaurant,
                )
            }
            else -> items(state.meals, key = { it.id }) { meal ->
                MealCard(
                    meal = meal,
                    canManage = state.canManage,
                    deleting = state.deletingId == meal.id,
                    onEdit = { onEditMeal(meal.id) },
                    onDelete = { pendingDelete = meal },
                )
            }
        }
    }

    pendingDelete?.let { meal ->
        ConfirmDialog(
            title = "Excluir refeição",
            message = "A refeição \"${meal.name}\" será removida do seu plano.",
            confirmLabel = "Excluir",
            destructive = true,
            onConfirm = {
                vm.delete(meal.id)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun MealCard(
    meal: Meal,
    canManage: Boolean,
    deleting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .size(42.dp)
                        .background(FitnessTheme.colors.secondarySoft, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = FitnessTheme.colors.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(meal.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${meal.hour.ifBlank { "Sem horário" }} · ${MealDraft.itemsLabel(meal.foods.size)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val totals = NutritionFormat.totals(meal)
                    if (totals.isNotEmpty()) {
                        Text(
                            "Total: $totals",
                            style = MaterialTheme.typography.bodySmall,
                            color = FitnessTheme.colors.subtle,
                        )
                    }
                }
                Tag(text = meal.hour.ifBlank { "--:--" })
            }

            if (meal.foods.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = FitnessTheme.colors.border)
                meal.foods.forEach { food ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                food.name.ifBlank { "Alimento" },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                listOfNotNull(
                                    food.quantity.takeIf { it > 0 }?.let(MealDraft::formatQuantity),
                                    food.observation.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val macros = NutritionFormat.macros(food)
                        if (macros.isNotEmpty()) {
                            Text(
                                macros,
                                style = MaterialTheme.typography.bodySmall,
                                color = FitnessTheme.colors.subtle,
                            )
                        }
                    }
                }
            }

            if (canManage) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = FitnessTheme.colors.border)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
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
