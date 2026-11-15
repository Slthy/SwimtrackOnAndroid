package com.aborsato.swimtrack.data

data class PracticeOccurrence(
    val id: String,
    val label: String,
    val logType: String,
    val activityDate: String,
    val startsAt: String,
    val sessionKind: String,
)

data class AthleteLog(val id: String, val logType: String, val activityDate: String, val practiceOccurrenceId: String?)

data class WellnessInput(
    val activityDate: String,
    val soreness: Int,
    val academicStress: Int,
    val nutrition: Int,
    val sleepHours: Double?,
    val restingHr: Int?,
)

data class SessionInput(
    val occurrence: PracticeOccurrence,
    val rpe: Int,
    val fatigue: Int,
    val stroke: String?,
    val time25ySeconds: Double?,
    val strokeCount: Int?,
    val kickCount: Int?,
)

sealed interface SaveResult { data object Saved : SaveResult; data object Duplicate : SaveResult; data class Error(val message: String) : SaveResult }

interface AthleteRepository {
    suspend fun schedule(date: String): Result<List<PracticeOccurrence>>
    suspend fun logs(date: String): Result<List<AthleteLog>>
    suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult
    suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult
}
