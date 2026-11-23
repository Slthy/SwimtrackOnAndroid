package com.aborsato.swimtrack.ui.athlete

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aborsato.swimtrack.data.*
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AthleteUiState(
    val date: String = LocalDate.now().toString(),
    val loading: Boolean = true,
    val schedule: List<PracticeOccurrence> = emptyList(),
    val logs: List<AthleteLog> = emptyList(),
    val error: String? = null,
    val duplicate: PendingSave? = null,
    val progress: ProgressData? = null,
    val reactions: List<ReactionSession> = emptyList(),
)
sealed interface PendingSave { data class Wellness(val input: WellnessInput) : PendingSave; data class Session(val input: SessionInput) : PendingSave }

class AthleteViewModel(private val repository: AthleteRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(AthleteUiState())
    val state: StateFlow<AthleteUiState> = mutableState.asStateFlow()
    init { refresh() }
    fun refresh() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val date = mutableState.value.date
        val schedule = repository.schedule(date); val logs = repository.logs(date)
        mutableState.value = mutableState.value.copy(
            loading = false,
            schedule = schedule.getOrDefault(emptyList()).filter { it.sessionKind != "lift" },
            logs = logs.getOrDefault(emptyList()),
            error = schedule.exceptionOrNull()?.message ?: logs.exceptionOrNull()?.message,
        )
    }
    fun saveWellness(input: WellnessInput, overwrite: Boolean = false, done: () -> Unit) = save(PendingSave.Wellness(input), overwrite, done)
    fun saveSession(input: SessionInput, overwrite: Boolean = false, done: () -> Unit) = save(PendingSave.Session(input), overwrite, done)
    private fun save(pending: PendingSave, overwrite: Boolean, done: () -> Unit) = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val result = when (pending) {
            is PendingSave.Wellness -> repository.saveWellness(pending.input, overwrite)
            is PendingSave.Session -> repository.saveSession(pending.input, overwrite)
        }
        when (result) {
            SaveResult.Saved -> { mutableState.value = mutableState.value.copy(duplicate = null); refresh().join(); done() }
            SaveResult.Duplicate -> mutableState.value = mutableState.value.copy(loading = false, duplicate = pending)
            is SaveResult.Error -> mutableState.value = mutableState.value.copy(loading = false, error = result.message)
        }
    }
    fun confirmOverwrite(done: () -> Unit) { state.value.duplicate?.let { save(it, true, done) } }
    fun dismissDuplicate() { mutableState.value = mutableState.value.copy(duplicate = null) }
    fun loadProgress() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val progress = repository.progress(); val reactions = repository.reactionHistory()
        mutableState.value = mutableState.value.copy(
            loading = false,
            progress = progress.getOrNull(),
            reactions = reactions.getOrDefault(emptyList()),
            error = progress.exceptionOrNull()?.message ?: reactions.exceptionOrNull()?.message,
        )
    }
    class Factory(private val repository: AthleteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = AthleteViewModel(repository) as T
    }
}
