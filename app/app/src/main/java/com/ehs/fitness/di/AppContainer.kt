package com.ehs.fitness.di

import android.content.Context
import com.ehs.fitness.BuildConfig
import com.ehs.fitness.core.device.RestVibrator
import com.ehs.fitness.core.network.ApiClient
import com.ehs.fitness.core.prefs.AppPreferences
import com.ehs.fitness.core.session.SessionManager
import com.ehs.fitness.core.settings.AppSettings
import com.ehs.fitness.data.remote.AuthApi
import com.ehs.fitness.data.remote.DietApi
import com.ehs.fitness.data.remote.PlanApi
import com.ehs.fitness.data.remote.ProfessionalApi
import com.ehs.fitness.data.remote.StudentApi
import com.ehs.fitness.data.remote.StravaApi
import com.ehs.fitness.data.remote.SubscriptionApi
import com.ehs.fitness.data.remote.TrackingApi
import com.ehs.fitness.data.remote.WorkoutApi
import com.ehs.fitness.data.repository.AuthRepository
import com.ehs.fitness.data.repository.DietRepository
import com.ehs.fitness.data.repository.LoadChangeQueueRepository
import com.ehs.fitness.data.repository.LoadOverrideRepository
import com.ehs.fitness.data.repository.PlanRepository
import com.ehs.fitness.data.repository.ProfessionalRepository
import com.ehs.fitness.data.repository.StravaRepository
import com.ehs.fitness.data.repository.SubscriptionRepository
import com.ehs.fitness.data.repository.StudentRepository
import com.ehs.fitness.data.repository.TrackingRepository
import com.ehs.fitness.data.repository.TrainingSessionRepository
import com.ehs.fitness.data.repository.WorkoutLogRepository
import com.ehs.fitness.data.repository.WorkoutRepository
import kotlinx.serialization.json.Json

/** Injeção manual (sem framework): a aplicação cria e expõe as dependências. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = AppPreferences(appContext)
    private val json = Json { ignoreUnknownKeys = true }

    val settings = AppSettings(prefs)
    val sessionManager = SessionManager(
        prefs = prefs,
        json = json,
    )

    private val apiClient = ApiClient(sessionManager)
    private val retrofit = apiClient.retrofit

    val authRepository = AuthRepository(retrofit.create(AuthApi::class.java), sessionManager)
    val workoutRepository = WorkoutRepository(retrofit.create(WorkoutApi::class.java))
    val dietRepository = DietRepository(retrofit.create(DietApi::class.java))
    val studentRepository = StudentRepository(retrofit.create(StudentApi::class.java))
    val planRepository = PlanRepository(retrofit.create(PlanApi::class.java))
    val professionalRepository = ProfessionalRepository(retrofit.create(ProfessionalApi::class.java))
    val trackingRepository = TrackingRepository(retrofit.create(TrackingApi::class.java))
    val stravaRepository = StravaRepository(retrofit.create(StravaApi::class.java))
    val subscriptionRepository = SubscriptionRepository(retrofit.create(SubscriptionApi::class.java))
    val trainingRepository = TrainingSessionRepository(prefs, json)
    val loadOverrides = LoadOverrideRepository(prefs, sessionManager, json)
    val loadChangeQueue = LoadChangeQueueRepository(prefs, sessionManager, json)
    val workoutLogRepository = WorkoutLogRepository(
        retrofit.create(WorkoutApi::class.java),
        loadChangeQueue,
    )
    val restVibrator = RestVibrator(appContext)

    val googleWebClientId: String = BuildConfig.GOOGLE_WEB_CLIENT_ID
    val googleLoginEnabled: Boolean get() = googleWebClientId.isNotBlank()
    val appVersion: String = BuildConfig.VERSION_NAME
}
