package com.aborsato.swimtrack.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aborsato.swimtrack.data.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppUiState(
    val loading: Boolean = true,
    val bootstrap: BootstrapData? = null,
    val selectedDate: String = LocalDate.now().toString(),
    val schedule: List<PracticeOccurrence> = emptyList(),
    val logs: List<AthleteLog> = emptyList(),
    val progress: ProgressData? = null,
    val reactions: List<ReactionSession> = emptyList(),
    val directory: AthleteDirectory? = null,
    val profile: AthleteProfileDetail? = null,
    val exercises: List<ExerciseItem> = emptyList(),
    val selectedAthleteId: String? = null,
    val error: String? = null,
    val notice: String? = null,
) {
    val role: String? get() = bootstrap?.profile?.role
    val isStaff: Boolean get() = role == "coach" || role == "admin"
}

class AppViewModel(private val repository: SwimTrackRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = mutableState.asStateFlow()

    init { bootstrap() }

    fun bootstrap() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        repository.bootstrap().fold(
            onSuccess = { data ->
                mutableState.value = mutableState.value.copy(bootstrap = data, selectedDate = data.currentDate)
                refreshAll()
            },
            onFailure = { mutableState.value = mutableState.value.copy(loading = false, error = it.message ?: "Could not load your SwimTrack profile.") },
        )
    }

    fun refreshAll() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val state = mutableState.value
        val range = weekRange(state.selectedDate)
        val historyRange = historyRange(state.bootstrap?.currentDate ?: state.selectedDate)
        val schedule = async { repository.schedule(range.first, range.second, state.isStaff) }
        val logs = async { repository.logs(historyRange.first, historyRange.second, state.selectedAthleteId) }
        val progress = async { repository.dashboard(state.selectedAthleteId) }
        val reactions = async { if (state.isStaff) Result.success(emptyList()) else repository.reactionHistory() }
        val directory = async { if (state.isStaff) repository.athletes() else Result.success(null) }
        val profile = async {
            if (!state.isStaff || state.selectedAthleteId != null) repository.profile(state.selectedAthleteId)
            else Result.success(null)
        }
        val exercises = async { if (state.isStaff) repository.exercises() else Result.success(emptyList()) }
        val results = listOf(schedule.await(), logs.await(), progress.await(), reactions.await(), directory.await(), profile.await(), exercises.await())
        val failure = results.firstNotNullOfOrNull { it.exceptionOrNull()?.message }
        mutableState.value = mutableState.value.copy(
            loading = false,
            schedule = (results[0].getOrNull() as? List<*>)?.filterIsInstance<PracticeOccurrence>() ?: mutableState.value.schedule,
            logs = (results[1].getOrNull() as? List<*>)?.filterIsInstance<AthleteLog>() ?: mutableState.value.logs,
            progress = results[2].getOrNull() as? ProgressData ?: mutableState.value.progress,
            reactions = (results[3].getOrNull() as? List<*>)?.filterIsInstance<ReactionSession>() ?: mutableState.value.reactions,
            directory = results[4].getOrNull() as? AthleteDirectory ?: mutableState.value.directory,
            profile = results[5].getOrNull() as? AthleteProfileDetail ?: mutableState.value.profile,
            exercises = (results[6].getOrNull() as? List<*>)?.filterIsInstance<ExerciseItem>() ?: mutableState.value.exercises,
            error = failure,
        )
    }

    fun selectDate(date: String) {
        mutableState.value = mutableState.value.copy(selectedDate = date)
        refreshAll()
    }

    fun selectAthlete(id: String?) {
        mutableState.value = mutableState.value.copy(selectedAthleteId = id)
        refreshAll()
    }

    fun saveWellness(input: WellnessInput, overwrite: Boolean = false, done: () -> Unit = {}, duplicate: () -> Unit = {}) =
        mutation({ repository.saveWellness(input, overwrite) }, done, duplicate)
    fun saveSession(input: SessionInput, overwrite: Boolean = false, done: () -> Unit = {}, duplicate: () -> Unit = {}) =
        mutation({ repository.saveSession(input, overwrite) }, done, duplicate)
    fun saveLift(id: String, rpe: Int, fatigue: Int, note: String?, results: List<LiftSetResult>, done: () -> Unit = {}) = mutation({ repository.saveLift(id, rpe, fatigue, note, results) }, done)
    fun updateProfile(detail: AthleteProfileDetail, liftSeries: List<String>, done: () -> Unit = {}) = mutation({ repository.updateProfile(detail, liftSeries) }, done)
    fun createExercise(name: String, description: String?, trackingType: String?, done: () -> Unit = {}) = mutation({ repository.createExercise(name, description, trackingType) }, done)
    fun updateExercise(item: ExerciseItem, done: () -> Unit = {}) = mutation({ repository.updateExercise(item) }, done)
    fun createPractice(body: Map<String, Any?>, done: () -> Unit = {}) = mutation({ repository.createPractice(body) }, done)
    fun setPracticeStatus(id: String, status: String, future: Boolean = false, done: () -> Unit = {}) = mutation({ repository.setPracticeStatus(id, status, future) }, done)

    private fun mutation(block: suspend () -> SaveResult, done: () -> Unit, duplicate: () -> Unit = {}) = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null, notice = null)
        when (val result = block()) {
            SaveResult.Saved -> {
                mutableState.value = mutableState.value.copy(notice = "Changes saved.")
                refreshAll().join()
                done()
            }
            SaveResult.Duplicate -> {
                mutableState.value = mutableState.value.copy(loading = false)
                duplicate()
            }
            is SaveResult.Error -> mutableState.value = mutableState.value.copy(loading = false, error = result.message)
        }
    }

    fun dismissMessage() { mutableState.value = mutableState.value.copy(error = null, notice = null) }

    class Factory(private val repository: SwimTrackRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppViewModel(repository) as T
    }
}

fun weekRange(date: String): Pair<String, String> {
    val current = runCatching { LocalDate.parse(date) }.getOrElse { LocalDate.now() }
    val monday = current.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return monday.toString() to monday.plusDays(6).toString()
}

fun historyRange(currentDate: String): Pair<String, String> = "1970-01-01" to currentDate
