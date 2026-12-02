package com.aborsato.swimtrack.data

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Interceptor
import okhttp3.Response as OkHttpResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.POST
import retrofit2.http.Query

data class DataEnvelope<T>(val data: T)
data class ErrorEnvelope(val error: ApiError? = null)
data class ApiError(val code: String = "", val message: String = "")
data class SaveEnvelope(val data: SaveDto? = null, val error: ApiError? = null)
data class SaveDto(val status: String = "saved", val id: String = "")
data class SummaryDto(val daysTracked: Int, val avgSleepHours: Double?, val avgSoreness: Double?, val best25ySeconds: Double?)
data class WellnessDto(val date: String, val soreness: Double?, val academicStress: Double?, val nutrition: Double?)
data class EffortDto(val date: String, val sessionLabel: String, val rpe: Double?, val fatigue: Double?)
data class TeamWeekDto(val weekStart: String, val stroke: String, val mondayTimeSeconds: Double?, val fridayTimeSeconds: Double?)
data class AthleteWeekDto(val weekStart: String, val stroke: String, val fridayMinusMondaySeconds: Double?)
data class Weekly25yDto(val teamWeeks: List<TeamWeekDto> = emptyList(), val athleteWeeks: List<AthleteWeekDto> = emptyList())
data class DashboardDto(val summary: SummaryDto, val wellness: List<WellnessDto> = emptyList(), val effort: List<EffortDto> = emptyList(), val weekly25y: Weekly25yDto = Weekly25yDto())
data class ReactionDto(val clientSessionId: String, val activityDate: String, val completedAt: String, val medianCorrectReactionMs: Int?, val correctTrials: Int, val trialCount: Int, val accuracy: Double, val incorrectResponses: Int)

interface SwimTrackApi {
    @GET("api/native/v1/bootstrap") suspend fun bootstrap(): DataEnvelope<BootstrapData>
    @GET("api/native/v1/schedule") suspend fun schedule(@Query("from") from: String, @Query("to") to: String, @Query("include_cancelled") includeCancelled: Boolean = false): DataEnvelope<List<PracticeOccurrence>>
    @POST("api/native/v1/schedule") suspend fun createPractice(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @PATCH("api/native/v1/schedule") suspend fun setPracticeStatus(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @GET("api/native/v1/logs") suspend fun logs(@Query("from") from: String, @Query("to") to: String, @Query("athlete_id") athleteId: String? = null): DataEnvelope<List<AthleteLog>>
    @POST("api/native/v1/logs") suspend fun saveLog(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @GET("api/native/v1/analytics/dashboard") suspend fun dashboard(@Query("athlete_id") athleteId: String? = null, @Query("window_weeks") weeks: Int = 4): DataEnvelope<DashboardDto>
    @GET("api/native/v1/reaction-sessions") suspend fun reactionSessions(): DataEnvelope<List<ReactionDto>>
    @POST("api/native/v1/reaction-sessions") suspend fun saveReaction(@Body input: ReactionSubmission): Response<DataEnvelope<ReactionDto>>
    @GET("api/native/v1/athletes") suspend fun athletes(): DataEnvelope<AthleteDirectory>
    @GET("api/native/v1/profile") suspend fun profile(@Query("athlete_id") athleteId: String? = null): DataEnvelope<AthleteProfileDetail>
    @PATCH("api/native/v1/profile") suspend fun updateProfile(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @GET("api/native/v1/exercises") suspend fun exercises(@Query("include_archived") includeArchived: Boolean = true): DataEnvelope<List<ExerciseItem>>
    @POST("api/native/v1/exercises") suspend fun createExercise(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @PATCH("api/native/v1/exercises/{id}") suspend fun updateExercise(@Path("id") id: String, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @GET("api/native/v1/lifts/{id}") suspend fun lift(@Path("id") id: String): DataEnvelope<LiftDetail>
    @POST("api/native/v1/lifts/{id}") suspend fun saveLift(@Path("id") id: String, @Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
}

class FirebaseTokenInterceptor(private val auth: FirebaseAuth) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): OkHttpResponse {
        val user = auth.currentUser ?: return chain.proceed(chain.request())
        val token = Tasks.await(user.getIdToken(false)).token
        val first = chain.proceed(chain.request().newBuilder().apply { if (token != null) header("Authorization", "Bearer $token") }.build())
        if (first.code != 401) return first
        first.close()
        val refreshed = Tasks.await(user.getIdToken(true)).token
        return chain.proceed(chain.request().newBuilder().apply { if (refreshed != null) header("Authorization", "Bearer $refreshed") }.build())
    }
}
