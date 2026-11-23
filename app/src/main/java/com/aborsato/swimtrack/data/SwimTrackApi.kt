package com.aborsato.swimtrack.data

import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import okhttp3.Interceptor
import okhttp3.Response as OkHttpResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class DataEnvelope<T>(val data: T)
data class ErrorEnvelope(val error: ApiError? = null)
data class ApiError(val code: String = "", val message: String = "")
data class PracticeDto(val id: String, val label: String, val logType: String, val activityDate: String, val startsAt: String, val sessionKind: String)
data class LogDto(val id: String, val logType: String, val activityDate: String, val practiceOccurrenceId: String?)
data class SaveEnvelope(val data: SaveDto? = null, val error: ApiError? = null)
data class SaveDto(val status: String, val id: String)
data class SummaryDto(val daysTracked: Int, val avgSleepHours: Double?, val avgSoreness: Double?, val best25ySeconds: Double?)
data class WellnessDto(val date: String, val soreness: Double?, val academicStress: Double?, val nutrition: Double?)
data class EffortDto(val date: String, val sessionLabel: String, val rpe: Double?, val fatigue: Double?)
data class TeamWeekDto(val weekStart: String, val stroke: String, val mondayTimeSeconds: Double?, val fridayTimeSeconds: Double?)
data class AthleteWeekDto(val weekStart: String, val stroke: String, val fridayMinusMondaySeconds: Double?)
data class Weekly25yDto(val teamWeeks: List<TeamWeekDto> = emptyList(), val athleteWeeks: List<AthleteWeekDto> = emptyList())
data class DashboardDto(val summary: SummaryDto, val wellness: List<WellnessDto> = emptyList(), val effort: List<EffortDto> = emptyList(), val weekly25y: Weekly25yDto = Weekly25yDto())
data class ReactionDto(val clientSessionId: String, val activityDate: String, val completedAt: String, val medianCorrectReactionMs: Int?, val correctTrials: Int, val trialCount: Int, val accuracy: Double, val incorrectResponses: Int)

interface SwimTrackApi {
    @GET("api/native/v1/schedule") suspend fun schedule(@Query("from") from: String, @Query("to") to: String): DataEnvelope<List<PracticeDto>>
    @GET("api/native/v1/logs") suspend fun logs(@Query("from") from: String, @Query("to") to: String): DataEnvelope<List<LogDto>>
    @POST("api/native/v1/logs") suspend fun saveLog(@Body body: Map<String, @JvmSuppressWildcards Any?>): Response<SaveEnvelope>
    @GET("api/native/v1/analytics/dashboard") suspend fun dashboard(): DataEnvelope<DashboardDto>
    @GET("api/native/v1/reaction-sessions") suspend fun reactionSessions(): DataEnvelope<List<ReactionDto>>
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
