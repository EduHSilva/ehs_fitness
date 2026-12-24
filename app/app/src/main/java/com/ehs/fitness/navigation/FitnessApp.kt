package com.ehs.fitness.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ehs.fitness.core.session.AuthUser
import com.ehs.fitness.core.ui.components.InitialAvatar
import com.ehs.fitness.core.ui.components.ThemeToggleButton
import com.ehs.fitness.feature.auth.AuthScreen
import com.ehs.fitness.feature.auth.SessionViewModel
import com.ehs.fitness.feature.diet.DietFormScreen
import com.ehs.fitness.feature.diet.DietScreen
import com.ehs.fitness.feature.history.HistoryScreen
import com.ehs.fitness.feature.home.HomeScreen
import com.ehs.fitness.feature.plans.PlanFormScreen
import com.ehs.fitness.feature.plans.PlansScreen
import com.ehs.fitness.feature.professionals.ProfessionalsScreen
import com.ehs.fitness.feature.profile.ProfileScreen
import com.ehs.fitness.feature.subscription.PlanLimitDialog
import com.ehs.fitness.feature.shopping.ShoppingListScreen
import com.ehs.fitness.feature.workouts.TrainingScreen
import com.ehs.fitness.feature.workouts.WorkoutFormScreen
import com.ehs.fitness.feature.workouts.WeekPlanScreen
import com.ehs.fitness.feature.workouts.WorkoutsScreen
import com.ehs.fitness.ui.appViewModel

@Composable
fun FitnessApp() {
    val sessionVm: SessionViewModel = appViewModel { SessionViewModel(it.authRepository) }
    val session by sessionVm.session.collectAsStateWithLifecycle()
    val user = session?.user

    if (user == null) {
        AuthScreen()
    } else {
        MainScaffold(user = user, onLogout = sessionVm::logout)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScaffold(user: AuthUser, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route

    val go: (String) -> Unit = { destination ->
        navController.navigate(destination) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val formRoute = route == Routes.TRAINING ||
        route == Routes.WORKOUT_FORM ||
        route == Routes.MEAL_FORM ||
        route == Routes.PLAN_FORM ||
        route == Routes.SHOPPING

    val title = when (route) {
        Routes.WORKOUTS -> "Treinos"
        Routes.PLANS -> "Planos"
        Routes.WEEK -> "Agenda semanal"
        Routes.DIET -> "Alimentação"
        Routes.SHOPPING -> "Lista de compras"
        Routes.PROFESSIONALS -> "Profissionais"
        Routes.HISTORY -> "Registros"
        Routes.PROFILE -> "Perfil"
        Routes.TRAINING -> "Execução"
        Routes.WORKOUT_FORM -> "Treino"
        Routes.MEAL_FORM -> "Refeição"
        Routes.PLAN_FORM -> "Plano de treino"
        else -> "Início"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    when {
                        formRoute -> IconButton(onClick = { navController.navigateUp() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                        route != Routes.HOME -> IconButton(onClick = { go(Routes.HOME) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Início")
                        }
                    }
                },
                actions = {
                    ThemeToggleButton()
                    IconButton(onClick = { go(Routes.PROFILE) }) {
                        InitialAvatar(name = user.name, size = 30.dp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        user = user,
                        onOpenWorkouts = { go(Routes.WORKOUTS) },
                        onStartWorkout = { workoutId -> navController.navigate(Routes.training(workoutId)) },
                        onOpenPlans = { go(Routes.PLANS) },
                        onOpenDiet = { go(Routes.DIET) },
                        onOpenWeek = { go(Routes.WEEK) },
                        onOpenProfessionals = { go(Routes.PROFESSIONALS) },
                        onOpenHistory = { go(Routes.HISTORY) },
                        onOpenShopping = { go(Routes.SHOPPING) },
                        onOpenProfile = { go(Routes.PROFILE) },
                    )
                }
                composable(Routes.WORKOUTS) {
                    WorkoutsScreen(
                        onStartWorkout = { workoutId ->
                            navController.navigate(Routes.training(workoutId))
                        },
                        onCreateWorkout = {
                            navController.navigate(Routes.workoutForm())
                        },
                        onEditWorkout = { workoutId ->
                            navController.navigate(Routes.workoutForm(workoutId))
                        },
                    )
                }
                composable(
                    route = Routes.WORKOUT_FORM,
                    arguments = listOf(
                        navArgument(Routes.WORKOUT_FORM_ID_ARG) {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                    ),
                ) { entry ->
                    WorkoutFormScreen(
                        workoutId = entry.arguments
                            ?.getInt(Routes.WORKOUT_FORM_ID_ARG)
                            ?.takeIf { it > 0 },
                        onClose = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Routes.TRAINING,
                    arguments = listOf(
                        navArgument(Routes.TRAINING_WORKOUT_ARG) { type = NavType.IntType },
                    ),
                ) { entry ->
                    TrainingScreen(
                        workoutId = entry.arguments?.getInt(Routes.TRAINING_WORKOUT_ARG) ?: 0,
                        onClose = { navController.popBackStack() },
                    )
                }
                composable(Routes.WEEK) {
                    WeekPlanScreen()
                }
                composable(Routes.PLANS) {
                    PlansScreen(
                        onCreatePlan = { navController.navigate(Routes.planForm()) },
                        onEditPlan = { planId -> navController.navigate(Routes.planForm(planId)) },
                    )
                }
                composable(
                    route = Routes.PLAN_FORM,
                    arguments = listOf(
                        navArgument(Routes.PLAN_FORM_ID_ARG) {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                    ),
                ) { entry ->
                    PlanFormScreen(
                        planId = entry.arguments
                            ?.getInt(Routes.PLAN_FORM_ID_ARG)
                            ?.takeIf { it > 0 },
                        onClose = { navController.popBackStack() },
                    )
                }
                composable(Routes.DIET) {
                    DietScreen(
                        onCreateMeal = { navController.navigate(Routes.mealForm()) },
                        onEditMeal = { mealId -> navController.navigate(Routes.mealForm(mealId)) },
                        onOpenShoppingList = { navController.navigate(Routes.SHOPPING) },
                    )
                }
                composable(Routes.SHOPPING) {
                    ShoppingListScreen(
                        onOpenDiet = {
                            navController.popBackStack()
                            go(Routes.DIET)
                        },
                    )
                }
                composable(
                    route = Routes.MEAL_FORM,
                    arguments = listOf(
                        navArgument(Routes.MEAL_FORM_ID_ARG) {
                            type = NavType.IntType
                            defaultValue = -1
                        },
                    ),
                ) { entry ->
                    DietFormScreen(
                        mealId = entry.arguments
                            ?.getInt(Routes.MEAL_FORM_ID_ARG)
                            ?.takeIf { it > 0 },
                        onClose = { navController.popBackStack() },
                    )
                }
                composable(Routes.PROFESSIONALS) {
                    ProfessionalsScreen()
                }
                composable(Routes.HISTORY) {
                    HistoryScreen()
                }
                composable(Routes.PROFILE) {
                    ProfileScreen(onLogout = onLogout)
                }
            }
        }
    }
    PlanLimitDialog()
}
