package com.ehs.fitness.feature.professionals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.ui.components.EmptyNote
import com.ehs.fitness.core.ui.components.InitialAvatar
import com.ehs.fitness.core.ui.components.IntroBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.PageState
import com.ehs.fitness.core.ui.components.RefreshableLazyColumn
import com.ehs.fitness.core.ui.components.Tag
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.Professional
import com.ehs.fitness.domain.professionals.ProfessionalDirectory
import com.ehs.fitness.ui.appViewModel

@Composable
fun ProfessionalsScreen() {
    val vm: ProfessionalsViewModel = appViewModel { ProfessionalsViewModel(it.professionalRepository) }
    val state by vm.state.collectAsStateWithLifecycle()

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
                eyebrow = "Diretório",
                title = "Profissionais",
                description = "Conheça personal trainers e nutricionistas da plataforma.",
                icon = Icons.Filled.PersonSearch,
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
            }
        }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::onQueryChange,
                placeholder = { Text("Buscar por nome") },
                leadingIcon = { Icon(Icons.Filled.PersonSearch, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.domain == ProfessionalDirectory.ALL,
                        onClick = { vm.onDomainChange(ProfessionalDirectory.ALL) },
                        label = { Text("Todos") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.domain == ProfessionalDirectory.PERSONAL,
                        onClick = { vm.onDomainChange(ProfessionalDirectory.PERSONAL) },
                        label = { Text("Personal trainer") },
                    )
                }
                item {
                    FilterChip(
                        selected = state.domain == ProfessionalDirectory.NUTRITIONIST,
                        onClick = { vm.onDomainChange(ProfessionalDirectory.NUTRITIONIST) },
                        label = { Text("Nutricionista") },
                    )
                }
            }
        }

        item {
            EmptyNote("Em breve você poderá convidar profissionais por aqui.")
        }

        when {
            state.loading -> item { LoadingScreen("Carregando profissionais...") }
            state.error != null -> item {
                PageState(
                    title = "Não foi possível carregar",
                    description = state.error!!,
                    icon = Icons.Filled.PersonSearch,
                    actionLabel = "Tentar novamente",
                    onAction = { vm.load() },
                    isError = true,
                )
            }
            state.filtered.isEmpty() -> item {
                PageState(
                    title = "Nenhum profissional encontrado",
                    description = "Ajuste a busca ou o filtro de especialidade.",
                    icon = Icons.Filled.PersonSearch,
                )
            }
            else -> items(state.filtered, key = { it.id }) { professional ->
                ProfessionalCard(professional)
            }
        }
    }
}

@Composable
private fun ProfessionalCard(professional: Professional) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FitnessTheme.colors.border),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            InitialAvatar(name = professional.name, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(professional.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    ProfessionalDirectory.labels(professional),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (professional.domains.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        professional.domains.forEach { domain ->
                            Tag(text = ProfessionalDirectory.domainShortLabel(domain))
                        }
                    }
                }
            }
        }
    }
}
