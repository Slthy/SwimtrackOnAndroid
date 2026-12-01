@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.aborsato.swimtrack.ui.athlete

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aborsato.swimtrack.R
import com.aborsato.swimtrack.data.*
import com.aborsato.swimtrack.reaction.AccelerometerSource
import com.aborsato.swimtrack.reaction.ReactionViewModel
import com.aborsato.swimtrack.ui.reaction.ReactionScreen

@Composable fun AthleteNavigation(viewModel: AthleteViewModel, repository: AthleteRepository, accelerometer: AccelerometerSource, signOut: () -> Unit) {
    val nav = rememberNavController(); val state by viewModel.state.collectAsStateWithLifecycle()
    NavHost(nav, startDestination = "today") {
        composable("today") { TodayScreen(state, viewModel::refresh, { nav.navigate("wellness") }, { nav.navigate("session/$it") }, { nav.navigate("progress") }, { nav.navigate("reaction") }, signOut) }
        composable("wellness") { WellnessScreen(state, { nav.popBackStack() }) { viewModel.saveWellness(it) { nav.popBackStack() } } }
        composable("session/{id}") { entry ->
            state.schedule.firstOrNull { it.id == entry.arguments?.getString("id") }?.let { occurrence ->
                SessionScreen(state, occurrence, { nav.popBackStack() }) { viewModel.saveSession(it) { nav.popBackStack() } }
            }
        }
        composable("progress") {
            LaunchedEffect(Unit) { viewModel.loadProgress() }
            ProgressScreen(state, { nav.popBackStack() }, viewModel::loadProgress)
        }
        composable("reaction") {
            val reaction: ReactionViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = ReactionViewModel.Factory(accelerometer, repository))
            ReactionScreen(reaction) { nav.popBackStack() }
        }
    }
    if (state.duplicate != null) AlertDialog(
        onDismissRequest = viewModel::dismissDuplicate,
        title = { Text(stringResource(R.string.duplicate_title)) },
        text = { Text(stringResource(R.string.duplicate_message)) },
        confirmButton = { TextButton(onClick = { viewModel.confirmOverwrite { nav.popBackStack() } }) { Text(stringResource(R.string.overwrite)) } },
        dismissButton = { TextButton(onClick = viewModel::dismissDuplicate) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable private fun TodayScreen(state: AthleteUiState, refresh: () -> Unit, wellness: () -> Unit, session: (String) -> Unit, progress: () -> Unit, reaction: () -> Unit, signOut: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.today)) }, actions = { TextButton(onClick = signOut) { Text(stringResource(R.string.sign_out)) } }) }) { padding ->
        Column(Modifier.padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(state.date, style = MaterialTheme.typography.titleMedium)
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { ErrorCard(it, refresh) }
            TaskCard(stringResource(R.string.daily_wellness), state.logs.any { it.logType == "wellness" }, wellness)
            state.schedule.forEach { occurrence ->
                TaskCard(occurrence.label, state.logs.any { it.practiceOccurrenceId == occurrence.id }) { session(occurrence.id) }
            }
            if (!state.loading && state.schedule.isEmpty()) Text(stringResource(R.string.no_practices))
            OutlinedButton(onClick = progress, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.progress)) }
            Button(onClick = reaction, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.reaction_training)) }
        }
    }
}

@Composable private fun ProgressScreen(state: AthleteUiState, back: () -> Unit, retry: () -> Unit) {
    FormScaffold(stringResource(R.string.progress), back, state.loading) {
        state.error?.let { ErrorCard(it, retry) }
        val progress = state.progress
        if (!state.loading && progress == null && state.error == null) Text(stringResource(R.string.no_progress))
        progress?.let { data ->
            Text(stringResource(R.string.summary), style = MaterialTheme.typography.titleLarge)
            ProgressCard(stringResource(R.string.days_tracked), data.summary.daysTracked.toString())
            ProgressCard(stringResource(R.string.average_sleep), data.summary.avgSleepHours?.let { "%.1f h".format(it) } ?: "—")
            ProgressCard(stringResource(R.string.average_soreness), data.summary.avgSoreness?.let { "%.1f".format(it) } ?: "—")
            ProgressCard(stringResource(R.string.best_25y), data.summary.best25ySeconds?.let { "%.2f s".format(it) } ?: "—")
            Text(stringResource(R.string.recent_effort), style = MaterialTheme.typography.titleMedium)
            data.effort.takeLast(5).reversed().forEach { Text("${it.date} · ${it.sessionLabel}: RPE ${it.rpe ?: "—"}, fatigue ${it.fatigue ?: "—"}") }
            Text(stringResource(R.string.swim_changes), style = MaterialTheme.typography.titleMedium)
            data.swimChanges.takeLast(5).reversed().forEach { change -> Text("${change.weekStart} · ${change.stroke}: ${change.changeSeconds?.let { "%+.2f s".format(it) } ?: "—"}") }
            Text(stringResource(R.string.reaction_history), style = MaterialTheme.typography.titleMedium)
            if (state.reactions.isEmpty()) Text(stringResource(R.string.no_reactions))
            state.reactions.take(5).forEach { Text("${it.activityDate}: ${(it.accuracy * 100).toInt()}% · ${it.medianCorrectReactionMs ?: "—"} ms") }
        }
    }
}

@Composable private fun ProgressCard(label: String, value: String) { Card(Modifier.fillMaxWidth()) { Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Text(value, style = MaterialTheme.typography.titleMedium) } } }

@Composable private fun TaskCard(label: String, complete: Boolean, open: () -> Unit) {
    val status = stringResource(if (complete) R.string.completed else R.string.pending)
    Card(onClick = open, modifier = Modifier.fillMaxWidth().semantics { stateDescription = status }) { Column(Modifier.padding(16.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Text(status, color = if (complete) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
    } }
}

@Composable private fun WellnessScreen(state: AthleteUiState, back: () -> Unit, save: (WellnessInput) -> Unit) {
    var soreness by remember { mutableStateOf("5") }; var stress by remember { mutableStateOf("5") }; var nutrition by remember { mutableStateOf("5") }
    var sleep by remember { mutableStateOf("") }; var hr by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }
    FormScaffold(stringResource(R.string.daily_wellness), back, state.loading) {
        ScaleField(stringResource(R.string.soreness), soreness) { soreness = it }; ScaleField(stringResource(R.string.academic_stress), stress) { stress = it }; ScaleField(stringResource(R.string.nutrition), nutrition) { nutrition = it }
        NumberField(stringResource(R.string.sleep_hours), sleep) { sleep = it }; NumberField(stringResource(R.string.resting_hr), hr) { hr = it }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val input = WellnessInput(state.date, soreness.toIntOrNull() ?: 0, stress.toIntOrNull() ?: 0, nutrition.toIntOrNull() ?: 0, sleep.toDoubleOrNull(), hr.toIntOrNull())
            error = validateWellness(input); if (error == null) save(input)
        }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
    }
}

@Composable private fun SessionScreen(state: AthleteUiState, occurrence: PracticeOccurrence, back: () -> Unit, save: (SessionInput) -> Unit) {
    var rpe by remember { mutableStateOf("5") }; var fatigue by remember { mutableStateOf("5") }; var stroke by remember { mutableStateOf("freestyle") }
    var time by remember { mutableStateOf("") }; var strokes by remember { mutableStateOf("") }; var kicks by remember { mutableStateOf("") }; var error by remember { mutableStateOf<String?>(null) }
    val isTest = occurrence.logType.endsWith("_test")
    FormScaffold(occurrence.label, back, state.loading) {
        ScaleField(stringResource(R.string.rpe), rpe) { rpe = it }; ScaleField(stringResource(R.string.fatigue), fatigue) { fatigue = it }
        if (isTest) {
            Text(stringResource(R.string.stroke)); Row { listOf("freestyle", "backstroke", "breaststroke", "fly").forEach { FilterChip(selected = stroke == it, onClick = { stroke = it }, label = { Text(it) }, modifier = Modifier.padding(end = 4.dp)) } }
            NumberField(stringResource(R.string.time_25y), time) { time = it }; NumberField(stringResource(R.string.stroke_count), strokes) { strokes = it }; NumberField(stringResource(R.string.kick_count), kicks) { kicks = it }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val input = SessionInput(occurrence, rpe.toIntOrNull() ?: 0, fatigue.toIntOrNull() ?: 0, stroke.takeIf { isTest }, time.toDoubleOrNull(), strokes.toIntOrNull(), kicks.toIntOrNull())
            error = validateSession(input); if (error == null) save(input)
        }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
    }
}

@Composable private fun FormScaffold(title: String, back: () -> Unit, loading: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(title) }, navigationIcon = { TextButton(onClick = back) { Text(stringResource(R.string.back)) } }) }) { padding ->
        Column(Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(padding))
    }
}
@Composable private fun ScaleField(label: String, value: String, change: (String) -> Unit) = NumberField("$label (1-10)", value, change)
@Composable private fun NumberField(label: String, value: String, change: (String) -> Unit) = OutlinedTextField(value, change, label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
@Composable private fun ErrorCard(message: String, retry: () -> Unit) { Card { Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Text(message, Modifier.weight(1f)); TextButton(onClick = retry) { Text(stringResource(R.string.retry)) } } } }

fun validateWellness(input: WellnessInput): String? = when {
    listOf(input.soreness, input.academicStress, input.nutrition).any { it !in 1..10 } -> "Wellness ratings must be between 1 and 10."
    input.sleepHours != null && input.sleepHours !in 0.0..24.0 -> "Sleep must be between 0 and 24 hours."
    input.restingHr != null && input.restingHr !in 20..250 -> "Resting heart rate must be between 20 and 250."
    else -> null
}
fun validateSession(input: SessionInput): String? = when {
    input.rpe !in 1..10 || input.fatigue !in 1..10 -> "RPE and fatigue must be between 1 and 10."
    input.occurrence.logType.endsWith("_test") && (input.stroke == null || input.time25ySeconds == null || input.time25ySeconds !in 0.01..300.0) -> "Choose a stroke and enter a valid 25-yard time."
    else -> null
}
