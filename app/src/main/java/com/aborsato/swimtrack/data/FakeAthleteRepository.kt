package com.aborsato.swimtrack.data

class FakeAthleteRepository : AthleteRepository {
    private val entries = mutableListOf<AthleteLog>()
    override suspend fun schedule(date: String) = Result.success(listOf(
        PracticeOccurrence(id = "test-1", label = "Morning 25-yard test", logType = "monday_test", activityDate = date, startsAt = "${date}T07:00:00-05:00", sessionKind = "test"),
        PracticeOccurrence(id = "swim-1", label = "Afternoon swim", logType = "practice", activityDate = date, startsAt = "${date}T16:00:00-05:00", sessionKind = "practice"),
    ))
    override suspend fun logs(date: String) = Result.success(entries.filter { it.activityDate == date })
    override suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult {
        val existing = entries.indexOfFirst { it.logType == "wellness" && it.activityDate == input.activityDate }
        if (existing >= 0 && !overwrite) return SaveResult.Duplicate
        if (existing >= 0) entries.removeAt(existing)
        entries += AthleteLog(id = "wellness-${input.activityDate}", logType = "wellness", activityDate = input.activityDate, practiceOccurrenceId = null)
        return SaveResult.Saved
    }
    override suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult {
        val existing = entries.indexOfFirst { it.practiceOccurrenceId == input.occurrence.id }
        if (existing >= 0 && !overwrite) return SaveResult.Duplicate
        if (existing >= 0) entries.removeAt(existing)
        entries += AthleteLog(id = "log-${input.occurrence.id}", logType = input.occurrence.logType, activityDate = input.occurrence.activityDate, practiceOccurrenceId = input.occurrence.id)
        return SaveResult.Saved
    }
    override suspend fun progress() = Result.success(ProgressData(DashboardSummary(3, 7.8, 4.2, 11.54), emptyList(), emptyList(), emptyList()))
    override suspend fun reactionHistory() = Result.success(emptyList<ReactionSession>())
    override suspend fun saveReaction(input: ReactionSubmission) = SaveResult.Saved
}
