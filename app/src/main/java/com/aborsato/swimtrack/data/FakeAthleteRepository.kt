package com.aborsato.swimtrack.data

class FakeAthleteRepository : AthleteRepository {
    private val entries = mutableListOf<AthleteLog>()
    override suspend fun schedule(date: String) = Result.success(listOf(
        PracticeOccurrence("test-1", "Morning 25-yard test", "monday_test", date, "${date}T07:00:00-05:00", "test"),
        PracticeOccurrence("swim-1", "Afternoon swim", "practice", date, "${date}T16:00:00-05:00", "practice"),
    ))
    override suspend fun logs(date: String) = Result.success(entries.filter { it.activityDate == date })
    override suspend fun saveWellness(input: WellnessInput, overwrite: Boolean): SaveResult {
        val existing = entries.indexOfFirst { it.logType == "wellness" && it.activityDate == input.activityDate }
        if (existing >= 0 && !overwrite) return SaveResult.Duplicate
        if (existing >= 0) entries.removeAt(existing)
        entries += AthleteLog("wellness-${input.activityDate}", "wellness", input.activityDate, null)
        return SaveResult.Saved
    }
    override suspend fun saveSession(input: SessionInput, overwrite: Boolean): SaveResult {
        val existing = entries.indexOfFirst { it.practiceOccurrenceId == input.occurrence.id }
        if (existing >= 0 && !overwrite) return SaveResult.Duplicate
        if (existing >= 0) entries.removeAt(existing)
        entries += AthleteLog("log-${input.occurrence.id}", input.occurrence.logType, input.occurrence.activityDate, input.occurrence.id)
        return SaveResult.Saved
    }
    override suspend fun progress() = Result.success(ProgressData(DashboardSummary(3, 7.8, 4.2, 11.54), emptyList(), emptyList(), emptyList()))
    override suspend fun reactionHistory() = Result.success(emptyList<ReactionSession>())
}
