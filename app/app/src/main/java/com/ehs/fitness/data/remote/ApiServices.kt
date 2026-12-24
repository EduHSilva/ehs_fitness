package com.ehs.fitness.data.remote

import com.ehs.fitness.core.network.Envelope
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("users/auth/login")
    suspend fun login(@Body body: LoginRequest): Envelope<LoginDto>

    @GET("users/auth/me")
    suspend fun me(): Envelope<LoginDto>

    @POST("users/auth/register")
    suspend fun register(@Body body: RegisterRequest): Envelope<RegisterDto>

    @POST("users/auth/google/link")
    suspend fun linkGoogle(@Body body: GoogleLinkRequest): Envelope<Unit>

    @DELETE("users/auth/google/unlink")
    suspend fun unlinkGoogle(): Envelope<Unit>

    @PUT("users/{id}")
    suspend fun updateUser(@Path("id") id: String, @Body body: UpdateUserRequest): Envelope<RegisterDto>
}

interface WorkoutApi {
    @GET("fitness/workouts")
    suspend fun list(): Envelope<List<WorkoutDto>>

    @GET("fitness/workouts/week")
    suspend fun week(): Envelope<List<WorkoutWeekDayDto>>

    @GET("fitness/workout/exercises")
    suspend fun exercises(): Envelope<List<ExerciseDto>>

    @POST("fitness/workout")
    suspend fun create(@Body body: SaveWorkoutRequest): Envelope<WorkoutDto>

    @PUT("fitness/workout")
    suspend fun update(@Query("id") id: Int, @Body body: SaveWorkoutRequest): Envelope<WorkoutDto>

    @DELETE("fitness/workout")
    suspend fun delete(@Query("id") id: Int): Envelope<WorkoutDto>

    @POST("fitness/workout/exercises")
    suspend fun createExercise(@Body body: ExerciseRequest): Envelope<ExerciseDto>

    @PUT("fitness/workout/exercises")
    suspend fun updateExercise(@Query("id") id: Int, @Body body: ExerciseRequest): Envelope<ExerciseDto>

    @PUT("fitness/workout/load")
    suspend fun updateLoad(@Body body: UpdateWorkoutLoadRequest): Envelope<WorkoutDto>

    @PUT("fitness/workout/log")
    suspend fun upsertLog(@Body body: UpsertWorkoutLogRequest): Envelope<WorkoutLogDto>

    @POST("fitness/workout/log/load")
    suspend fun createLoadChange(@Body body: CreateLoadChangeRequest): Envelope<LoadChangeDto>
}

interface DietApi {
    @GET("fitness/diet/meals")
    suspend fun meals(): Envelope<List<MealDto>>

    @GET("fitness/diet/meal/food")
    suspend fun searchFoods(@Query("query") query: String): Envelope<List<FoodDto>>

    @POST("fitness/diet/meal")
    suspend fun create(@Body body: SaveMealRequest): Envelope<MealDto>

    @PUT("fitness/diet/meal")
    suspend fun update(@Query("id") id: Int, @Body body: SaveMealRequest): Envelope<MealDto>

    @DELETE("fitness/diet/meal")
    suspend fun delete(@Query("id") id: Int): Envelope<MealDto>
}

interface StudentApi {
    @GET("fitness/students/links")
    suspend fun links(): Envelope<List<MyLinkDto>>
}

interface PlanApi {
    @GET("fitness/plans")
    suspend fun list(): Envelope<List<PlanDto>>

    @GET("fitness/plans/{id}")
    suspend fun get(@Path("id") id: Int): Envelope<PlanDto>

    @POST("fitness/plans")
    suspend fun create(@Body body: SavePlanRequest): Envelope<PlanDto>

    @PUT("fitness/plans/{id}")
    suspend fun update(@Path("id") id: Int, @Body body: SavePlanRequest): Envelope<PlanDto>

    @DELETE("fitness/plans/{id}")
    suspend fun delete(@Path("id") id: Int): Envelope<PlanDto>

    @POST("fitness/plans/{id}/activate")
    suspend fun activate(@Path("id") id: Int): Envelope<PlanDto>
}

interface ProfessionalApi {
    @GET("fitness/professionals")
    suspend fun list(): Envelope<List<ProfessionalDto>>
}

interface TrackingApi {
    @GET("fitness/config/user")
    suspend fun config(): Envelope<UserConfigDto>

    @GET("fitness/config/history")
    suspend fun today(): Envelope<HistoryDto>

    @GET("fitness/config/history")
    suspend fun history(
        @Query("from") from: String,
        @Query("to") to: String,
    ): Envelope<List<HistoryDto>>

    @PUT("fitness/config/history")
    suspend fun updateToday(@Body body: UpdateHistoryRequest): Envelope<HistoryDto>
}

interface StravaApi {
    @GET("fitness/strava/status")
    suspend fun status(): Envelope<StravaStatusDto>

    @POST("fitness/strava/connect")
    suspend fun connect(): Envelope<StravaConnectDto>

    @POST("fitness/strava/sync")
    suspend fun sync(): Envelope<StravaSyncDto>

    @DELETE("fitness/strava/disconnect")
    suspend fun disconnect(): Envelope<StravaDisconnectDto>
}

interface SubscriptionApi {
    @GET("payments/subscriptions/me")
    suspend fun me(): SubscriptionMeDto
}
