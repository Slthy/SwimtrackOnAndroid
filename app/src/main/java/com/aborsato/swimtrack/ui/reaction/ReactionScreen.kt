@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.aborsato.swimtrack.ui.reaction

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aborsato.swimtrack.R
import com.aborsato.swimtrack.reaction.Direction
import com.aborsato.swimtrack.reaction.ReactionPhase
import com.aborsato.swimtrack.reaction.ReactionViewModel

@Composable fun ReactionScreen(viewModel: ReactionViewModel, back: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle(); val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = object : DefaultLifecycleObserver { override fun onStop(owner: LifecycleOwner) = viewModel.cancel() }
        lifecycle.lifecycle.addObserver(observer); onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.reaction_training)) }, navigationIcon = { TextButton(onClick = back) { Text(stringResource(R.string.back)) } }) }) { padding ->
        Column(Modifier.padding(padding).padding(24.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.reaction_safety), style = MaterialTheme.typography.bodyLarge)
            Text(when (state.phase) {
                ReactionPhase.READY -> stringResource(R.string.reaction_ready)
                ReactionPhase.CALIBRATING -> stringResource(R.string.calibrating)
                ReactionPhase.WAITING -> stringResource(R.string.wait_for_cue, state.trial)
                ReactionPhase.CUE -> stringResource(R.string.tilt_now)
                ReactionPhase.COMPLETE -> stringResource(R.string.round_complete)
                ReactionPhase.ERROR -> stringResource(R.string.round_error)
            })
            state.cue?.let { cue ->
                val description = stringResource(if (cue == Direction.LEFT) R.string.tilt_left else R.string.tilt_right)
                Text(if (cue == Direction.LEFT) "←" else "→", fontSize = 96.sp, modifier = Modifier.semantics { contentDescription = description })
            }
            state.score?.let { score ->
                Text(stringResource(R.string.reaction_score, score.medianCorrectMs?.toString() ?: "—", (score.accuracy * 100).toInt(), score.incorrectResponses))
            }
            state.message?.let { Text(it, color = if (state.phase == ReactionPhase.COMPLETE) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error) }
            if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(onClick = viewModel::start, enabled = state.phase in listOf(ReactionPhase.READY, ReactionPhase.COMPLETE, ReactionPhase.ERROR) && !state.saving, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (state.phase == ReactionPhase.COMPLETE) R.string.play_again else R.string.start_round))
            }
        }
    }
}
