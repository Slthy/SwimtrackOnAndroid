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

data class WellnessPoint(val date: String, val soreness: Double?, val academicStress: Double?, val nutrition: Double?)
data class EffortPoint(val date: String, val sessionLabel: String, val rpe: Double?, val fatigue: Double?)
data class SwimChange(val weekStart: String, val stroke: String, val mondaySeconds: Double?, val fridaySeconds: Double?, val changeSeconds: Double?)
data class DashboardSummary(val daysTracked: Int, val avgSleepHours: Double?, val avgSoreness: Double?, val best25ySeconds: Double?)
data class ProgressData(val summary: DashboardSummary, val wellness: List<WellnessPoint>, val effort: List<EffortPoint>, val swimChanges: List<SwimChange>)
data class ReactionSession(
    val clientSessionId: String,
    val activityDate: String,
    val completedAt: String,
    val medianCorrectReactionMs: Int?,
    val correctTrials: Int,
    val trialCount: Int,
    val accuracy: Double,
    val incorrectResponses: Int,
)

interface AthleteRepository {
    suspend fun schedule(date: String): Result<List<PracticeOccurrence>>
    suspend fun logs(date: String): Result<List<AthleteLog>>
    suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult
    suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult
    suspend fun progress(): Result<ProgressData>
    suspend fun reactionHistory(): Result<List<ReactionSession>>
}
