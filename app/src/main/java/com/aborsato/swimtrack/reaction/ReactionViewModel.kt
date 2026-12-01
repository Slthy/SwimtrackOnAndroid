package com.aborsato.swimtrack.reaction

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aborsato.swimtrack.data.AthleteRepository
import com.aborsato.swimtrack.data.ReactionSubmission
import com.aborsato.swimtrack.data.SaveResult
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

enum class ReactionPhase { READY, CALIBRATING, WAITING, CUE, COMPLETE, ERROR }
data class ReactionUiState(val phase: ReactionPhase = ReactionPhase.READY, val trial: Int = 0, val cue: Direction? = null, val score: RoundScore? = null, val message: String? = null, val saving: Boolean = false)

class ReactionViewModel(private val sensor: AccelerometerSource, private val repository: AthleteRepository, private val random: Random = Random.Default) : ViewModel() {
    private val mutableState = MutableStateFlow(ReactionUiState(message = if (sensor.available) null else "This device has no accelerometer."))
    val state: StateFlow<ReactionUiState> = mutableState.asStateFlow()
    private var round: Job? = null

    fun start() {
        if (!sensor.available || round?.isActive == true) return
        round = viewModelScope.launch {
            runCatching {
                mutableState.value = ReactionUiState(ReactionPhase.CALIBRATING)
                val neutral = withTimeout(3_000) { sensor.horizontal.take(20).toList().average().toFloat() }
                val results = mutableListOf<TrialResult>()
                balancedDirections(random).forEachIndexed { index, direction ->
                    mutableState.value = ReactionUiState(ReactionPhase.WAITING, index + 1)
                    delay(random.nextLong(1_000, 3_001))
                    val started = SystemClock.elapsedRealtime()
                    mutableState.value = ReactionUiState(ReactionPhase.CUE, index + 1, direction)
                    val detected = withTimeout(5_000) { sensor.horizontal.first { abs(it - neutral) >= 2f } }
                    val sensedDirection = if (detected - neutral < 0) Direction.LEFT else Direction.RIGHT
                    results += TrialResult(direction, sensedDirection == direction, if (sensedDirection == direction) (SystemClock.elapsedRealtime() - started).toInt() else null)
                    runCatching { withTimeout(1_500) { sensor.horizontal.first { abs(it - neutral) < .8f } } }
                }
                val score = scoreRound(results)
                mutableState.value = ReactionUiState(ReactionPhase.COMPLETE, 20, score = score, saving = true)
                val saved = repository.saveReaction(ReactionSubmission(UUID.randomUUID().toString(), LocalDate.now().toString(), Instant.now().toString(), score.medianCorrectMs, score.correctTrials))
                mutableState.value = mutableState.value.copy(saving = false, message = (saved as? SaveResult.Error)?.message)
            }.onFailure { error -> mutableState.value = ReactionUiState(ReactionPhase.ERROR, message = error.localizedMessage ?: "The round was interrupted.") }
        }
    }
    fun cancel() { round?.cancel(); round = null; if (state.value.phase !in listOf(ReactionPhase.READY, ReactionPhase.COMPLETE)) mutableState.value = ReactionUiState(message = "Round cancelled. Start again when ready.") }
    class Factory(private val sensor: AccelerometerSource, private val repository: AthleteRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST") override fun <T : ViewModel> create(modelClass: Class<T>): T = ReactionViewModel(sensor, repository) as T
    }
}
