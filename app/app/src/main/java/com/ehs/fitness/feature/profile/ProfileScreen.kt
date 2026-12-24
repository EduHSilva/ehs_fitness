package com.ehs.fitness.feature.profile

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.fitness.core.links.fitnessPlanUrl
import com.ehs.fitness.core.links.openExternal
import com.ehs.fitness.core.links.privacyPolicyUrl
import com.ehs.fitness.core.settings.AppTheme
import com.ehs.fitness.core.settings.LocalAppSettings
import com.ehs.fitness.core.ui.components.ConfirmDialog
import com.ehs.fitness.core.ui.components.ContentCard
import com.ehs.fitness.core.ui.components.ErrorBanner
import com.ehs.fitness.core.ui.components.FieldLabel
import com.ehs.fitness.core.ui.components.InitialAvatar
import com.ehs.fitness.core.ui.components.IntroBanner
import com.ehs.fitness.core.ui.components.PrimaryButton
import com.ehs.fitness.core.ui.components.ScreenDivider
import com.ehs.fitness.core.ui.components.Tag
import com.ehs.fitness.core.ui.theme.FitnessTheme
import com.ehs.fitness.domain.strava.StravaFormat
import com.ehs.fitness.feature.auth.GoogleSignIn
import com.ehs.fitness.feature.subscription.SubscriptionCard
import com.ehs.fitness.feature.subscription.SubscriptionViewModel
import com.ehs.fitness.ui.LocalContainer
import com.ehs.fitness.ui.appViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(onLogout: () -> Unit) {
    val container = LocalContainer.current
    val vm: ProfileViewModel = appViewModel {
        ProfileViewModel(it.authRepository, it.stravaRepository)
    }
    val subscriptionVm: SubscriptionViewModel = appViewModel {
        SubscriptionViewModel(it.subscriptionRepository)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val subscription by subscriptionVm.state.collectAsStateWithLifecycle()
    val google by vm.google.collectAsStateWithLifecycle()
    val strava by vm.strava.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    val theme by settings.theme.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val user = session?.user
    val googleLinked = user?.googleLinked == true
    var confirmUnlinkGoogle by remember { mutableStateOf(false) }
    var name by rememberSaveable(user?.name) { mutableStateOf(user?.name.orEmpty()) }
    val dark = theme == AppTheme.DARK

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshStrava()
        subscriptionVm.refresh()
    }
    LaunchedEffect(strava.authorizeUrl) {
        val url = strava.authorizeUrl ?: return@LaunchedEffect
        openExternal(context, url)
        vm.onAuthorizeUrlOpened()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IntroBanner(
                eyebrow = "Sua conta",
                title = "Perfil",
                description = "Ajuste seus dados e as preferências do aplicativo.",
                icon = Icons.Filled.Person,
            )
        }

        item {
            ContentCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    InitialAvatar(name = user?.name.orEmpty(), size = 64.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(user?.name.orEmpty(), style = MaterialTheme.typography.titleLarge)
                        Text(
                            user?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Tag(text = user?.roleLabel.orEmpty())
                    }
                }
            }
        }

        item {
            ContentCard {
                FieldLabel("Nome")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (state.error != null || state.saved) vm.clearFeedback()
                    },
                    placeholder = { Text("Como podemos chamar você?") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(14.dp))
                FieldLabel("E-mail")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = user?.email.orEmpty(),
                    onValueChange = {},
                    enabled = false,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                state.error?.let { message ->
                    Spacer(Modifier.height(14.dp))
                    ErrorBanner(message = message)
                }
                if (state.saved) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Nome atualizado com sucesso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FitnessTheme.colors.success,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FitnessTheme.colors.successSoft, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }

                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    text = if (state.pending) "Salvando..." else "Salvar alterações",
                    onClick = { vm.updateName(name) },
                    loading = state.pending,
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
                    Text("Conta Google", style = MaterialTheme.typography.titleMedium)
                    Tag(
                        text = if (googleLinked) "Vinculada" else "Não vinculada",
                        color = if (googleLinked) {
                            FitnessTheme.colors.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        background = if (googleLinked) {
                            FitnessTheme.colors.successSoft
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (googleLinked) {
                    Text(
                        user?.googleEmail?.takeIf { it.isNotBlank() } ?: "Conta Google vinculada",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Use esta conta Google para entrar no aplicativo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "Nenhuma conta Google vinculada.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(12.dp))
                if (!googleLinked) {
                    val available = container.googleLoginEnabled && activity != null
                    OutlinedButton(
                        onClick = {
                            if (activity != null && container.googleLoginEnabled) {
                                scope.launch {
                                    val token = try {
                                        GoogleSignIn.requestIdToken(activity, container.googleWebClientId)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        vm.reportGoogleLinkFailure()
                                        null
                                    }
                                    if (token != null) vm.linkGoogle(token)
                                }
                            }
                        },
                        enabled = available && !google.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        if (google.linking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Text("G", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (google.linking) "Vinculando..." else "Vincular Google",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (!available) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Vínculo com Google indisponível nesta instalação.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { confirmUnlinkGoogle = true },
                        enabled = !google.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, FitnessTheme.colors.danger.copy(alpha = 0.4f)),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = FitnessTheme.colors.danger,
                            disabledContentColor = FitnessTheme.colors.danger.copy(alpha = 0.5f),
                        ),
                    ) {
                        if (google.unlinking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = FitnessTheme.colors.danger,
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (google.unlinking) "Desvinculando..." else "Desvincular",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                google.feedback?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = FitnessTheme.colors.success,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FitnessTheme.colors.successSoft, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
                google.error?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    ErrorBanner(message = message)
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "O Google só entra em contas já vinculadas e não cria uma conta nova. O desvínculo exige uma senha local cadastrada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            SubscriptionCard(
                state = subscription,
                onRetry = subscriptionVm::refresh,
                onOpenPlan = { openExternal(context, fitnessPlanUrl) },
            )
        }

        item {
            ContentCard {
                Text("Preferências", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            if (dark) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text("Aparência", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (dark) "Tema escuro" else "Tema claro",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = settings::toggleTheme,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("Alternar", style = MaterialTheme.typography.labelMedium)
                    }
                }

                if (strava.statusAvailable && StravaFormat.sectionVisible(strava.configured, strava.connected)) {
                    Spacer(Modifier.height(12.dp))
                    ScreenDivider()
                    Spacer(Modifier.height(12.dp))
                    Text("Integrações", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    StravaSection(
                        state = strava,
                        onConnect = vm::connectStrava,
                        onSync = vm::syncStrava,
                        onDisconnect = vm::disconnectStrava,
                        onRetry = vm::refreshStrava,
                    )
                }

                Spacer(Modifier.height(12.dp))
                ScreenDivider()
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { openExternal(context, privacyPolicyUrl) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Política de Privacidade", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(1.dp, FitnessTheme.colors.danger.copy(alpha = 0.4f)),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = FitnessTheme.colors.danger,
                ),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sair da conta", fontWeight = FontWeight.SemiBold)
            }
        }

        item {
            Text(
                "Fitness v${container.appVersion} · Desenvolvido por EHS Solutions",
                style = MaterialTheme.typography.labelSmall,
                color = FitnessTheme.colors.subtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }

    if (confirmUnlinkGoogle) {
        ConfirmDialog(
            title = "Desvincular Google",
            message = "Você deixará de entrar nesta conta com o Google. Se sua conta tiver senha local, continue entrando com e-mail e senha.",
            confirmLabel = "Desvincular",
            onConfirm = {
                confirmUnlinkGoogle = false
                vm.unlinkGoogle()
            },
            onDismiss = { confirmUnlinkGoogle = false },
            destructive = true,
        )
    }
}

@Composable
private fun StravaSection(
    state: StravaUiState,
    onConnect: () -> Unit,
    onSync: () -> Unit,
    onDisconnect: () -> Unit,
    onRetry: () -> Unit,
) {
    var confirmDisconnect by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Strava", style = MaterialTheme.typography.bodyMedium)
        Tag(
            text = when {
                state.loading -> "Carregando"
                !state.statusAvailable -> "Indisponível"
                state.connected -> "Conectado"
                state.configured -> "Não conectado"
                else -> "Indisponível"
            },
            color = if (state.connected) FitnessTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
            background = if (state.connected) {
                FitnessTheme.colors.successSoft
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
            },
        )
    }
    Spacer(Modifier.height(10.dp))
    when {
        state.loading -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    "Carregando status do Strava...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        !state.statusAvailable -> {
            ErrorBanner(
                message = state.error ?: "Não foi possível carregar o status do Strava.",
                onRetry = onRetry,
            )
        }
        else -> {
            if (state.connected) {
                Text(state.athleteLabel, style = MaterialTheme.typography.bodyMedium)
                StravaFormat.dateTime(state.connectedAt)?.let { connectedAt ->
                    Text(
                        "Conectado desde $connectedAt",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    StravaFormat.dateTime(state.lastSyncedAt)?.let { "Última sincronização em $it" }
                        ?: "Ainda não sincronizado",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSync,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    if (state.syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.syncing) "Sincronizando..." else "Sincronizar agora",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmDisconnect = true },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, FitnessTheme.colors.danger.copy(alpha = 0.4f)),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = FitnessTheme.colors.danger,
                        disabledContentColor = FitnessTheme.colors.danger.copy(alpha = 0.5f),
                    ),
                ) {
                    if (state.disconnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = FitnessTheme.colors.danger,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.disconnecting) "Desconectando..." else "Desconectar",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            } else if (state.configured) {
                OutlinedButton(
                    onClick = onConnect,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    if (state.connecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        if (state.connecting) "Abrindo Strava..." else "Conectar com Strava",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Você será direcionado ao Strava para autorizar a importação do cardio. Ao voltar, sincronize suas atividades.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.feedback?.let { message ->
                Spacer(Modifier.height(10.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = FitnessTheme.colors.success,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FitnessTheme.colors.successSoft, RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
            state.error?.let { message ->
                Spacer(Modifier.height(10.dp))
                ErrorBanner(message = message)
            }
        }
    }
    if (confirmDisconnect) {
        ConfirmDialog(
            title = "Desconectar do Strava",
            message = "As atividades importadas do Strava serão removidas do acompanhamento. O cardio manual será preservado.",
            confirmLabel = "Desconectar",
            onConfirm = {
                confirmDisconnect = false
                onDisconnect()
            },
            onDismiss = { confirmDisconnect = false },
            destructive = true,
        )
    }
}
