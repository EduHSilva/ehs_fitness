package com.ehs.fitness.feature.shopping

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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.IntroBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.ProgressBar
import com.ehs.fitness.core.ui.components.RefreshableLazyColumn
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.domain.shopping.ShoppingItem
import com.ehs.fitness.domain.shopping.ShoppingList
import com.ehs.fitness.domain.shopping.ShoppingPeriod
import com.ehs.fitness.ui.appViewModel

@Composable
fun ShoppingListScreen(onOpenDiet: () -> Unit) {
    val vm: ShoppingListViewModel = appViewModel { ShoppingListViewModel(it.dietRepository) }
    val state by vm.state.collectAsStateWithLifecycle()

    RefreshableLazyColumn(
        isRefreshing = state.refreshing,
        onRefresh = { vm.load(silent = true) },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IntroBanner(
                eyebrow = "Planejamento de compras",
                title = "Lista de compras",
                description = "As quantidades somam os alimentos das refeições e multiplicam pelos dias do período.",
                icon = Icons.Filled.ShoppingCart,
            )
        }

        item {
            PeriodSelector(
                selected = state.period,
                enabled = !state.loading,
                onSelect = vm::selectPeriod,
            )
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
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
            }
        }

        when {
            state.loading -> item { LoadingScreen("Montando a lista de compras...") }
            state.error != null -> item {
                PageState(
                    title = "Não foi possível carregar",
                    description = state.error!!,
                    icon = Icons.Filled.ShoppingCart,
                    actionLabel = "Tentar novamente",
                    onAction = { vm.load() },
                    isError = true,
                )
            }
            else -> {
                val items = state.items
                if (items.isEmpty()) {
                    item {
                        PageState(
                            title = "Nenhum alimento no plano",
                            description = "Cadastre refeições na alimentação para gerar a lista de compras.",
                            icon = Icons.Filled.ShoppingCart,
                            actionLabel = "Ir para alimentação",
                            onAction = onOpenDiet,
                        )
                    }
                } else {
                    item {
                        ShoppingSummary(state = state)
                    }
                    item {
                        HorizontalDivider(color = FitnessTheme.colors.border)
                    }
                    items(items, key = { it.key }) { item ->
                        ShoppingRow(
                            item = item,
                            checked = item.key in state.checked,
                            onToggle = { vm.toggle(item.key) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodSelector(
    selected: ShoppingPeriod,
    enabled: Boolean,
    onSelect: (ShoppingPeriod) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ShoppingPeriod.entries.forEach { period ->
            FilterChip(
                selected = period == selected,
                onClick = { onSelect(period) },
                enabled = enabled,
                label = { Text("${period.label} · ${period.hint}") },
            )
        }
    }
}

@Composable
private fun ShoppingSummary(state: ShoppingListUiState) {
    val total = state.items.size
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = FitnessTheme.colors.primarySoft,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "TOTAL PARA ${state.period.days} DIAS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                state.totalLabel,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "${if (total == 1) "1 item" else "$total itens"} · ${state.checkedCount}/$total comprados",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            ProgressBar(fraction = if (total == 0) 0f else state.checkedCount.toFloat() / total)
        }
    }
}

@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                item.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (checked) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (checked) FitnessTheme.colors.subtle else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                listOfNotNull(
                    ShoppingList.formatWeight(item.grams),
                    item.portionText.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (checked) {
            Box(
                Modifier
                    .size(6.dp)
                    .background(FitnessTheme.colors.success, RoundedCornerShape(3.dp)),
            )
        }
    }
}
