package com.aborsato.swimtrack.data

data class AppProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val role: String,
    val teamCategory: String? = null,
    val groupIds: List<String> = emptyList(),
)

data class BootstrapData(
    val apiVersion: Int,
    val profile: AppProfile,
    val currentDate: String,
    val scheduleTimezone: String,
    val liftSignupDays: List<LiftSignupDay> = emptyList(),
)

data class PracticeTarget(
    val id: String = "",
    val kind: String = "all",
    val teamCategory: String? = null,
    val groupId: String? = null,
    val groupName: String? = null,
)

data class LiftSetPrescription(
    val setIndex: Int,
    val prescribedLoad: Double? = null,
    val prescribedReps: Double? = null,
    val loadLabel: String = "Weight",
    val repsLabel: String = "Reps",
    val restSeconds: Int? = null,
)

data class LiftExercise(
    val exerciseId: String? = null,
    val externalId: String? = null,
    val name: String,
    val position: Int,
    val groupLabel: String? = null,
    val groupColor: String? = null,
    val instructions: String? = null,
    val prescriptionLabel: String? = null,
    val tempo: String? = null,
    val trackingType: String? = null,
    val sets: List<LiftSetPrescription> = emptyList(),
)

data class LiftBlock(
    val id: String,
    val name: String,
    val position: Int,
    val targets: List<PracticeTarget> = emptyList(),
    val exercises: List<LiftExercise> = emptyList(),
)

data class PracticeOccurrence(
    val id: String,
    val seriesId: String? = null,
    val label: String,
    val logType: String,
    val legacySessionKey: String? = null,
    val activityDate: String,
    val startsAt: String,
    val endsAt: String = "",
    val timezone: String = "America/New_York",
    val status: String = "scheduled",
    val isOverride: Boolean = false,
    val sessionKind: String,
    val publicationStatus: String = "published",
    val liftBlocks: List<LiftBlock> = emptyList(),
    val liftPlan: List<LiftExercise> = emptyList(),
    val targets: List<PracticeTarget> = emptyList(),
    val logCount: Int = 0,
    val liftSubmissionCount: Int = 0,
)

data class AthleteLog(
    val id: String,
    val athleteId: String = "",
    val athleteName: String = "Athlete",
    val logType: String,
    val sessionLabel: String = "Session",
    val activityDate: String,
    val practiceOccurrenceId: String?,
    val soreness: Int? = null,
    val academicStress: Int? = null,
    val nutrition: Int? = null,
    val restingHr: Int? = null,
    val sleepHours: Double? = null,
    val rpe: Int? = null,
    val fatigue: Int? = null,
    val time25ySeconds: Double? = null,
    val strokeCount: Int? = null,
    val kickCount: Int? = null,
    val createdAt: String = "",
)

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
data class ReactionSubmission(val clientSessionId: String, val activityDate: String, val completedAt: String, val medianCorrectReactionMs: Int?, val correctTrials: Int, val trialCount: Int = 20)

data class LiftSignupSlot(val seriesId: String, val startLocalTime: String, val endLocalTime: String)
data class LiftSignupDay(val weekday: Int, val dayLabel: String, val selectedSeriesId: String?, val slots: List<LiftSignupSlot>)

data class AthleteSummary(
    val id: String,
    val displayName: String,
    val username: String,
    val teamCategory: String,
    val active: Boolean,
)

data class TrainingGroup(
    val id: String,
    val name: String,
    val color: String,
    val purpose: String,
    val athleteIds: List<String> = emptyList(),
)

data class AthleteDirectory(val athletes: List<AthleteSummary>, val groups: List<TrainingGroup>)

data class AthleteProfileDetail(
    val id: String,
    val displayName: String,
    val username: String,
    val active: Boolean,
    val teamCategory: String,
    val groupIds: List<String> = emptyList(),
    val liftSignupDays: List<LiftSignupDay> = emptyList(),
    val groups: List<TrainingGroup> = emptyList(),
)

data class ExerciseItem(
    val id: String,
    val source: String,
    val externalId: String,
    val name: String,
    val description: String? = null,
    val trackingType: String? = null,
    val mediaUrl: String? = null,
    val thumbnailUrl: String? = null,
    val archived: Boolean = false,
)

data class LiftSetResult(
    val exercisePosition: Int,
    val setIndex: Int,
    val actualLoad: Double?,
    val actualReps: Double?,
    val completed: Boolean,
)

data class LiftSubmission(
    val id: String,
    val occurrenceId: String,
    val athleteId: String,
    val athleteName: String,
    val rpe: Int,
    val fatigue: Int,
    val note: String?,
    val completedAt: String,
    val results: List<LiftSetResult>,
)

data class LiftDetail(val occurrence: PracticeOccurrence, val submissions: List<LiftSubmission>)

interface AthleteRepository {
    suspend fun schedule(date: String): Result<List<PracticeOccurrence>>
    suspend fun logs(date: String): Result<List<AthleteLog>>
    suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult
    suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult
    suspend fun progress(): Result<ProgressData>
    suspend fun reactionHistory(): Result<List<ReactionSession>>
    suspend fun saveReaction(input: ReactionSubmission): SaveResult
}

interface SwimTrackRepository : AthleteRepository {
    suspend fun bootstrap(): Result<BootstrapData>
    suspend fun schedule(from: String, to: String, includeCancelled: Boolean = false): Result<List<PracticeOccurrence>>
    suspend fun logs(from: String, to: String, athleteId: String? = null): Result<List<AthleteLog>>
    suspend fun dashboard(athleteId: String? = null, weeks: Int = 4): Result<ProgressData>
    suspend fun athletes(): Result<AthleteDirectory>
    suspend fun profile(athleteId: String? = null): Result<AthleteProfileDetail>
    suspend fun updateProfile(detail: AthleteProfileDetail, selectedLiftSeriesIds: List<String>): SaveResult
    suspend fun exercises(includeArchived: Boolean = true): Result<List<ExerciseItem>>
    suspend fun createExercise(name: String, description: String?, trackingType: String?): SaveResult
    suspend fun updateExercise(item: ExerciseItem): SaveResult
    suspend fun lift(id: String): Result<LiftDetail>
    suspend fun saveLift(id: String, rpe: Int, fatigue: Int, note: String?, results: List<LiftSetResult>): SaveResult
    suspend fun createPractice(body: Map<String, Any?>): SaveResult
    suspend fun setPracticeStatus(id: String, status: String, future: Boolean): SaveResult
}
