package com.ehs.fitness.feature.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.session.AuthUser
import com.ehs.fitness.core.ui.components.ContentCard
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.LoadingScreen
import com.ehs.fitness.core.ui.components.ProgressBar
import com.ehs.fitness.core.ui.components.RefreshableLazyColumn
import com.ehs.fitness.core.ui.components.ScreenDivider
import com.ehs.fitness.core.ui.components.Tag
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.data.model.DailyTracking
import com.ehs.fitness.data.model.TrackingConfig
import com.ehs.fitness.data.model.Workout
import com.ehs.fitness.domain.workouts.WeekPlan
import com.ehs.fitness.domain.workouts.WorkoutFormat
import com.ehs.fitness.ui.appViewModel
import com.ehs.fitness.core.time.AppClock
import java.util.Locale

@Composable
fun HomeScreen(
    user: AuthUser,
    onOpenWorkouts: () -> Unit,
    onStartWorkout: (Int) -> Unit,
    onOpenPlans: () -> Unit,
    onOpenDiet: () -> Unit,
    onOpenWeek: () -> Unit,
    onOpenProfessionals: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val vm: HomeViewModel = appViewModel {
        HomeViewModel(
            it.workoutRepository,
            it.dietRepository,
            it.trackingRepository,
            it.workoutLogRepository,
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshTracking() }

    val today = AppClock.today().dayOfWeek.value
    val firstName = user.name.trim().substringBefore(' ').ifBlank { "atleta" }
    val todayWorkout = WeekPlan.todayWorkout(state.workouts, today)
    val next = WeekPlan.nextWorkout(state.workouts, today)
    val plannedDays = state.workouts.count { it.dayOfWeek in 1..7 }
    val todayDone = state.trackingToday.trained

    RefreshableLazyColumn(
        isRefreshing = state.refreshing,
        onRefresh = { vm.load(silent = true) },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "SEU PAINEL DE BEM-ESTAR",
                    style = MaterialTheme.typography.labelSmall,
                    color = FitnessTheme.colors.subtle,
                )
                Text(
                    "Olá, $firstName 👋",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "Pequenos passos também levam longe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (state.loading) {
            item { LoadingScreen("Carregando seu painel...") }
        } else {
            if (state.error != null) {
                item { ErrorBanner(state.error!!, onRetry = { vm.load() }) }
            }

            item {
                FocusCard(
                    todayWorkout = todayWorkout?.name,
                    next = next?.let { (day, workout) -> "${WeekPlan.dayLabel(day)} · ${workout.name}" },
                    todayDone = todayDone,
                    onStartToday = todayWorkout?.let { workout -> { onStartWorkout(workout.id) } },
                    onOpenWorkouts = onOpenWorkouts,
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard(
                        value = state.workouts.size.toString(),
                        label = "Treinos",
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        value = state.meals.size.toString(),
                        label = "Refeições",
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        value = "$plannedDays/7",
                        label = "Dias ativos",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val tracking = state.tracking
            if (tracking != null && tracking.enabled) {
                item {
                    DailyTrackingCard(
                        config = tracking,
                        today = state.trackingToday,
                        saving = state.trackingSaving,
                        error = state.trackingError,
                        onCreatine = vm::setCreatine,
                        onCardio = vm::setCardio,
                        onOpenHistory = onOpenHistory,
                    )
                }
            }

            item {
                ContentCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                "SUA SEMANA",
                                style = MaterialTheme.typography.labelSmall,
                                color = FitnessTheme.colors.subtle,
                            )
                            Text("Constância é tudo", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "$plannedDays ${if (plannedDays == 1) "dia" else "dias"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WeekPlan.days.forEach { (day, label) ->
                            val planned = state.workouts.any { it.dayOfWeek == day }
                            val isToday = day == today
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(32.dp)
                                        .background(
                                            when {
                                                planned -> MaterialTheme.colorScheme.primary
                                                isToday -> FitnessTheme.colors.primarySoft
                                                else -> MaterialTheme.colorScheme.background
                                            },
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label.take(1),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            planned -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                if (isToday) {
                                    Text(
                                        "hoje",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    ProgressBar(fraction = plannedDays / 7f)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        when {
                            plannedDays == 0 -> "Defina seus treinos na agenda para acompanhar a semana."
                            plannedDays == 7 -> "Semana completa! Só falta seguir o plano."
                            else -> "Você está indo muito bem. Continue assim!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                val upcoming: Pair<Int, Workout>? = todayWorkout?.let { today to it } ?: next
                if (upcoming != null) {
                    val isToday = upcoming.first == today
                    ContentCard {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (isToday) "TREINO DE HOJE" else "PRÓXIMO TREINO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Tag(WeekPlan.dayLabel(upcoming.first))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(upcoming.second.name, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                WorkoutFormat.exerciseCountLabel(upcoming.second.exercises.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        if (isToday) {
                            Button(
                                onClick = { onStartWorkout(upcoming.second.id) },
                                enabled = !todayDone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(9.dp),
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle.takeIf { todayDone } ?: Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (todayDone) "Treino concluído" else "Iniciar treino")
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onOpenWorkouts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                                shape = RoundedCornerShape(9.dp),
                            ) {
                                Text("Ver treinos")
                            }
                        } else {
                            Button(
                                onClick = onOpenWorkouts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(9.dp),
                            ) {
                                Text("Ver treinos")
                            }
                        }
                    }
                } else {
                    ContentCard {
                        Text("Nenhum treino planejado", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Seu profissional ainda não distribuiu treinos na agenda semanal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onOpenWeek,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = RoundedCornerShape(9.dp),
                        ) {
                            Text("Abrir agenda")
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "ACESSO RÁPIDO",
                        style = MaterialTheme.typography.labelSmall,
                        color = FitnessTheme.colors.subtle,
                    )
                    val shortcuts = listOf(
                        Triple(Icons.Filled.FitnessCenter, "Treinos", onOpenWorkouts),
                        Triple(Icons.Filled.Layers, "Planos", onOpenPlans),
                        Triple(Icons.Filled.CalendarMonth, "Agenda", onOpenWeek),
                        Triple(Icons.Filled.Restaurant, "Alimentação", onOpenDiet),
                        Triple(Icons.Filled.PersonSearch, "Profissionais", onOpenProfessionals),
                        Triple(Icons.Filled.EventAvailable, "Registros", onOpenHistory),
                        Triple(Icons.Filled.ShoppingCart, "Compras", onOpenShopping),
                        Triple(Icons.Filled.Person, "Perfil", onOpenProfile),
                    )
                    shortcuts.chunked(2).forEach { line ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            line.forEach { (icon, label, action) ->
                                QuickAction(
                                    icon = icon,
                                    label = label,
                                    onClick = action,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (line.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (state.meals.isNotEmpty()) {
                item {
                    ContentCard {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Refeições de hoje", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onOpenDiet) {
                                Text("Ver todas", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        state.meals.sortedBy { it.hour }.take(3).forEach { meal ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(34.dp)
                                        .background(FitnessTheme.colors.secondarySoft, RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = FitnessTheme.colors.secondary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(meal.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${meal.hour.ifBlank { "sem horário" }} · ${meal.foods.size} ${if (meal.foods.size == 1) "item" else "itens"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusCard(
    todayWorkout: String?,
    next: String?,
    todayDone: Boolean,
    onStartToday: (() -> Unit)?,
    onOpenWorkouts: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    listOf(
                        FitnessTheme.colors.primaryStrong,
                        MaterialTheme.colorScheme.primary,
                        FitnessTheme.colors.secondary,
                    ),
                ),
                RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 22.dp, vertical = 24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "SEU FOCO DE HOJE",
                style = MaterialTheme.typography.labelSmall,
                color = FitnessTheme.colors.primarySoft,
            )
            Text(
                when {
                    todayWorkout != null -> todayWorkout
                    next != null -> next
                    else -> "Sua evolução começa agora."
                },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    todayWorkout != null && todayDone -> "Treino de hoje concluído. Bom trabalho!"
                    todayWorkout != null -> "O treino de hoje já está definido. Vamos?"
                    next != null -> "Seu próximo treino da semana está pronto."
                    else -> "Cadastre um treino e comece a acompanhar sua rotina."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(4.dp))
            if (onStartToday != null) {
                Button(
                    onClick = onStartToday,
                    enabled = !todayDone,
                    shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f),
                        disabledContentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    ),
                ) {
                    Icon(
                        if (todayDone) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (todayDone) "Treino concluído" else "Iniciar treino", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onOpenWorkouts,
                    shape = RoundedCornerShape(10.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.onPrimary,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    Text("Abrir treinos", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DailyTrackingCard(
    config: TrackingConfig,
    today: DailyTracking,
    saving: Boolean,
    error: String?,
    onCreatine: (Boolean) -> Unit,
    onCardio: (Double) -> Unit,
    onOpenHistory: () -> Unit,
) {
    ContentCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "ACOMPANHAMENTO DE HOJE",
                    style = MaterialTheme.typography.labelSmall,
                    color = FitnessTheme.colors.subtle,
                )
                Text(trackingTitle(config), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onOpenHistory) {
                Text("Ver registros", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            trackingHint(config),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (config.showCreatine) {
            Spacer(Modifier.height(12.dp))
            TrackingSwitchRow(
                title = "Creatina",
                status = if (today.creatine) "Registrada hoje" else "Ainda não registrada",
                checked = today.creatine,
                enabled = !saving,
                onCheckedChange = onCreatine,
            )
        }

        if (config.showWorkout) {
            if (config.showCreatine) TrackingSectionDivider() else Spacer(Modifier.height(12.dp))
            TrackingStatusRow(
                title = "Treino",
                status = if (today.trained) "Registrado hoje" else "Aguardando a conclusão de um treino",
                done = today.trained,
            )
        }

        if (config.cardioEnabled) {
            if (config.showCreatine || config.showWorkout) {
                TrackingSectionDivider()
            } else {
                Spacer(Modifier.height(12.dp))
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Cardio do dia", style = MaterialTheme.typography.titleSmall)
                    val summary = buildString {
                        append("${trackingMinutes(today.cardio)} de ${trackingMinutes(config.dailyCardio)} min")
                        if (today.stravaMinutes > 0.0) {
                            val parts = buildList {
                                if (today.manualMinutes > 0.0) {
                                    add("${trackingMinutes(today.manualMinutes)} manual")
                                }
                                add("${trackingMinutes(today.stravaMinutes)} Strava")
                            }
                            append(" · ${parts.joinToString(" + ")}")
                        }
                    }
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (today.cardio > 0.0) Icons.Filled.CheckCircle else Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = if (today.cardio > 0.0) FitnessTheme.colors.success else FitnessTheme.colors.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(fraction = (today.cardio / config.dailyCardio).toFloat())
            Spacer(Modifier.height(10.dp))
            var cardioInput by rememberSaveable(today.manualMinutes) {
                mutableStateOf(editableMinutes(today.manualMinutes))
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = cardioInput,
                    onValueChange = { value ->
                        if (value.isEmpty() || value.all(Char::isDigit)) cardioInput = value.take(4)
                    },
                    label = { Text("Minutos manuais") },
                    singleLine = true,
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onCardio((cardioInput.toDoubleOrNull() ?: 0.0).coerceAtMost(1440.0)) },
                    enabled = !saving,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Salvar")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Registre manualmente, conclua um treino com cardio ou sincronize o Strava no perfil.",
                style = MaterialTheme.typography.labelSmall,
                color = FitnessTheme.colors.subtle,
            )
        }

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            ErrorBanner(error)
        }
    }
}

@Composable
private fun TrackingSwitchRow(
    title: String,
    status: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) FitnessTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Status somente leitura: treino e cardio entram sozinhos ao concluir um treino. */
@Composable
private fun TrackingStatusRow(title: String, status: String, done: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (done) FitnessTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            if (done) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
            contentDescription = null,
            tint = if (done) FitnessTheme.colors.success else FitnessTheme.colors.subtle,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun TrackingSectionDivider() {
    Spacer(Modifier.height(10.dp))
    ScreenDivider()
    Spacer(Modifier.height(12.dp))
}

private fun trackingHint(config: TrackingConfig): String = when {
    config.showWorkout && config.cardioEnabled ->
        "Treino entra ao concluir um treino; cardio pode ser manual ou automático."
    config.showWorkout -> "O treino é registrado ao concluir um treino."
    config.cardioEnabled -> "Registre o cardio manualmente ou ao concluir um treino com cardio."
    else -> "Solicitado pelo seu profissional no web."
}

private fun trackingTitle(config: TrackingConfig): String {
    val labels = buildList {
        if (config.showCreatine) add("Creatina")
        if (config.showWorkout) add("Treino")
        if (config.cardioEnabled) add("Cardio")
    }
    return when (labels.size) {
        0, 1 -> labels.firstOrNull().orEmpty()
        2 -> "${labels[0]} e ${labels[1]}"
        else -> labels.dropLast(1).joinToString(", ") + " e " + labels.last()
    }
}

private fun trackingMinutes(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString()
    else String.format(Locale.forLanguageTag("pt-BR"), "%.1f", value)

private fun editableMinutes(value: Double): String =
    if (value <= 0.0) "" else if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(9.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
