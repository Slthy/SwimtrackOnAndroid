package com.aborsato.swimtrack.data

import com.aborsato.swimtrack.auth.NativeSessionStore
import com.google.gson.GsonBuilder
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class LiveAthleteRepository(baseUrl: String, sessions: NativeSessionStore) : SwimTrackRepository {
    private val gson = GsonBuilder().serializeNulls().create()
    private val configurationError = when {
        baseUrl.isBlank() -> "The SwimTrack API URL is not configured."
        else -> null
    }
    private val api: SwimTrackApi? = if (configurationError == null) Retrofit.Builder()
        .baseUrl(if (baseUrl.endsWith('/')) baseUrl else "$baseUrl/")
        .client(OkHttpClient.Builder().addInterceptor(NativeTokenInterceptor(baseUrl, sessions)).build())
        .addConverterFactory(GsonConverterFactory.create(gson)).build().create(SwimTrackApi::class.java) else null

    override suspend fun bootstrap() = call { api!!.bootstrap().data }
    override suspend fun schedule(date: String) = schedule(date, date)
    override suspend fun schedule(from: String, to: String, includeCancelled: Boolean) = call { api!!.schedule(from, to, includeCancelled).data }
    override suspend fun logs(date: String) = logs(date, date)
    override suspend fun logs(from: String, to: String, athleteId: String?) = call { api!!.logs(from, to, athleteId).data }
    override suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult = save(logBody(input), overwrite)
    override suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult = save(logBody(input), overwrite)
    override suspend fun progress() = dashboard()
    override suspend fun dashboard(athleteId: String?, weeks: Int) = call {
        val dto = api!!.dashboard(athleteId, weeks).data
        val changes = dto.weekly25y.teamWeeks.map { SwimChange(it.weekStart, it.stroke, it.mondayTimeSeconds, it.fridayTimeSeconds, if (it.mondayTimeSeconds != null && it.fridayTimeSeconds != null) it.fridayTimeSeconds - it.mondayTimeSeconds else null) } +
            dto.weekly25y.athleteWeeks.map { SwimChange(it.weekStart, it.stroke, null, null, it.fridayMinusMondaySeconds) }
        ProgressData(DashboardSummary(dto.summary.daysTracked, dto.summary.avgSleepHours, dto.summary.avgSoreness, dto.summary.best25ySeconds), dto.wellness.map { WellnessPoint(it.date, it.soreness, it.academicStress, it.nutrition) }, dto.effort.map { EffortPoint(it.date, it.sessionLabel, it.rpe, it.fatigue) }, changes)
    }
    override suspend fun athletes() = call { api!!.athletes().data }
    override suspend fun profile(athleteId: String?) = call { api!!.profile(athleteId).data }
    override suspend fun updateProfile(detail: AthleteProfileDetail, selectedLiftSeriesIds: List<String>): SaveResult = request {
        api!!.updateProfile(mapOf(
            "athleteId" to detail.id,
            "displayName" to detail.displayName,
            "teamCategory" to detail.teamCategory,
            "groupIds" to detail.groupIds,
            "liftSeriesIds" to selectedLiftSeriesIds,
        ))
    }
    override suspend fun exercises(includeArchived: Boolean) = call { api!!.exercises(includeArchived).data }
    override suspend fun createExercise(name: String, description: String?, trackingType: String?): SaveResult = request {
        api!!.createExercise(mapOf("name" to name, "description" to description, "trackingType" to trackingType))
    }
    override suspend fun updateExercise(item: ExerciseItem): SaveResult = request {
        api!!.updateExercise(item.id, mapOf(
            "name" to item.name,
            "description" to item.description,
            "trackingType" to item.trackingType,
            "mediaUrl" to item.mediaUrl,
            "thumbnailUrl" to item.thumbnailUrl,
            "archived" to item.archived,
        ))
    }
    override suspend fun lift(id: String) = call { api!!.lift(id).data }
    override suspend fun saveLift(id: String, rpe: Int, fatigue: Int, note: String?, results: List<LiftSetResult>): SaveResult = request {
        api!!.saveLift(id, mapOf("rpe" to rpe, "fatigue" to fatigue, "note" to note, "results" to results.map { result -> mapOf(
            "exercisePosition" to result.exercisePosition,
            "setIndex" to result.setIndex,
            "actualLoad" to result.actualLoad,
            "actualReps" to result.actualReps,
            "completed" to result.completed,
        ) }))
    }
    override suspend fun createPractice(body: Map<String, Any?>): SaveResult = request { api!!.createPractice(body) }
    override suspend fun setPracticeStatus(id: String, status: String, future: Boolean): SaveResult = request {
        api!!.setPracticeStatus(mapOf("occurrenceId" to id, "status" to status, "scope" to if (future) "future" else "occurrence"))
    }
    override suspend fun reactionHistory() = call { api!!.reactionSessions().data.map { ReactionSession(it.clientSessionId, it.activityDate, it.completedAt, it.medianCorrectReactionMs, it.correctTrials, it.trialCount, it.accuracy, it.incorrectResponses) } }
    override suspend fun saveReaction(input: ReactionSubmission): SaveResult = try {
        configurationError?.let { return SaveResult.Error(it) }
        val response = api!!.saveReaction(input)
        if (response.isSuccessful) SaveResult.Saved else SaveResult.Error("Could not save the reaction round (${response.code()}).")
    } catch (error: Exception) { SaveResult.Error(error.localizedMessage ?: "Could not save the reaction round.") }

    private suspend fun request(block: suspend () -> retrofit2.Response<SaveEnvelope>): SaveResult = try {
        configurationError?.let { return SaveResult.Error(it) }
        val response = block()
        when {
            response.isSuccessful -> SaveResult.Saved
            response.code() == 409 -> SaveResult.Duplicate
            else -> SaveResult.Error(response.errorBody()?.string()?.take(240) ?: "The server rejected this change (${response.code()}).")
        }
    } catch (error: Exception) { SaveResult.Error(error.localizedMessage ?: "Network request failed.") }

    private suspend fun save(log: Map<String, Any?>, overwrite: Boolean): SaveResult = try {
        configurationError?.let { return SaveResult.Error(it) }
        val response = api!!.saveLog(mapOf("log" to log, "confirmOverwrite" to overwrite))
        when {
            response.isSuccessful -> SaveResult.Saved
            response.code() == 409 -> SaveResult.Duplicate
            else -> {
                val detail = runCatching { gson.fromJson(response.errorBody()?.string(), ErrorEnvelope::class.java).error }.getOrNull()
                SaveResult.Error(detail?.fields?.values?.firstNotNullOfOrNull { it.firstOrNull() }
                    ?: detail?.message ?: "The server rejected this entry (${response.code()}).")
            }
        }
    } catch (error: Exception) { SaveResult.Error(error.localizedMessage ?: "Network request failed.") }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = configurationError?.let { Result.failure(IllegalStateException(it)) }
        ?: runCatching { block() }

    private fun common(date: String, occurrenceId: String?) = mutableMapOf<String, Any?>(
        "activityDate" to date, "dateSource" to "device", "deviceRecordedAt" to deviceRecordedAt(),
        "deviceTimezone" to ZoneId.systemDefault().id, "deviceUtcOffsetMinutes" to ZonedDateTime.now().offset.totalSeconds / 60,
        "practiceOccurrenceId" to occurrenceId,
    )
    private fun logBody(input: WellnessInput) = common(input.activityDate, null).apply {
        put("logType", "wellness"); put("sessionKey", "daily_wellness"); put("soreness", input.soreness); put("academicStress", input.academicStress)
        put("nutrition", input.nutrition); put("sleepHours", input.sleepHours); put("restingHr", input.restingHr)
    }
    private fun logBody(input: SessionInput) = common(input.occurrence.activityDate, input.occurrence.id).apply {
        put("logType", input.occurrence.logType); put("sessionKey", input.occurrence.legacySessionKey); put("rpe", input.rpe); put("fatigue", input.fatigue)
        if (input.occurrence.logType.endsWith("_test")) {
            put("time25y${input.stroke?.replaceFirstChar { it.uppercase() }}Seconds", input.time25ySeconds)
            put("strokeCount", input.strokeCount); put("kickCount", input.kickCount)
            put("pace3x100Seconds", null)
        } else (1..5).forEach { put("zone${it}Minutes", null) }
    }
}

fun deviceRecordedAt(now: Instant = Instant.now()): String = now.toString()
