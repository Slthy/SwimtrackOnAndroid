@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.aborsato.swimtrack.ui.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aborsato.swimtrack.R
import com.aborsato.swimtrack.data.*
import com.aborsato.swimtrack.reaction.AccelerometerSource
import com.aborsato.swimtrack.reaction.ReactionViewModel
import com.aborsato.swimtrack.ui.reaction.ReactionScreen
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val Navy = Color(0xFF082A40)
private val DeepNavy = Color(0xFF061F31)
private val Teal = Color(0xFF0A6F7E)
private val Aqua = Color(0xFF55C5CF)
private val Gold = Color(0xFF8D7448)
private val PaleGold = Color(0xFFFFFAF0)
private val Ink = Color(0xFF0A304A)
private val Muted = Color(0xFF607181)

private data class Destination(val key: String, @StringRes val label: Int, val short: String)

private val athleteDestinations = listOf(
    Destination("home", R.string.nav_home, "H"),
    Destination("lifts", R.string.nav_lifts, "L"),
    Destination("trends", R.string.nav_trends, "T"),
    Destination("history", R.string.nav_history, "R"),
    Destination("profile", R.string.nav_profile, "P"),
)
private val staffDestinations = listOf(
    Destination("overview", R.string.nav_overview, "O"),
    Destination("athletes", R.string.nav_athletes, "A"),
    Destination("entries", R.string.nav_entries, "E"),
    Destination("schedule", R.string.nav_schedule, "S"),
    Destination("exercises", R.string.nav_exercises, "X"),
)

@Composable
fun AdaptiveSwimTrackApp(
    viewModel: AppViewModel,
    repository: SwimTrackRepository,
    accelerometer: AccelerometerSource,
    signOut: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var destination by remember(state.isStaff) { mutableStateOf(if (state.isStaff) "overview" else "home") }
    var reactionOpen by remember { mutableStateOf(false) }
    val items = if (state.isStaff) staffDestinations else athleteDestinations

    if (reactionOpen) {
        val reaction: ReactionViewModel = viewModel(factory = ReactionViewModel.Factory(accelerometer, repository))
        ReactionScreen(reaction) { reactionOpen = false }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tablet = maxWidth >= 840.dp
        if (tablet) {
            Row(Modifier.fillMaxSize()) {
                TabletSidebar(items, destination, { destination = it }, state.bootstrap?.profile, signOut)
                AppBody(Modifier.weight(1f), state, destination, viewModel, signOut) { reactionOpen = true }
            }
        } else {
            Scaffold(
                topBar = { MobileHeader(state.bootstrap?.profile, signOut) },
                bottomBar = { MobileNavigation(items, destination) { destination = it } },
            ) { padding -> AppBody(Modifier.padding(padding), state, destination, viewModel, signOut) { reactionOpen = true } }
        }
    }
}

@Composable
private fun TabletSidebar(items: List<Destination>, selected: String, select: (String) -> Unit, profile: AppProfile?, signOut: () -> Unit) {
    Column(Modifier.width(248.dp).fillMaxHeight().background(DeepNavy).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("SWIMTRACK", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp, fontSize = 20.sp)
        Text(stringResource(if (profile?.role == "athlete") R.string.athlete_performance else R.string.coach_performance).uppercase(), color = Aqua, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(22.dp))
        items.forEach { item ->
            val active = selected == item.key
            Row(
                Modifier.fillMaxWidth().background(if (active) Teal else Color.Transparent, RoundedCornerShape(12.dp)).clickable { select(item.key) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(item.short, color = if (active) Color.White else Aqua, fontWeight = FontWeight.Bold)
                Text(stringResource(item.label), color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
        Spacer(Modifier.weight(1f))
        Text(profile?.displayName ?: "SwimTrack", color = Color.White, fontWeight = FontWeight.Bold)
        Text(profile?.username ?: "", color = Color(0xFF9EB3BE), fontSize = 12.sp)
        TextButton(onClick = signOut) { Text(stringResource(R.string.sign_out), color = Aqua) }
    }
}

@Composable
private fun MobileHeader(profile: AppProfile?, signOut: () -> Unit) {
    TopAppBar(
        title = { Column { Text("SwimTrack", fontWeight = FontWeight.Black, color = Ink); Text(profile?.displayName ?: stringResource(R.string.performance), fontSize = 11.sp, color = Muted) } },
        actions = { TextButton(onClick = signOut) { Text(stringResource(R.string.sign_out)) } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
    )
}

@Composable
private fun MobileNavigation(items: List<Destination>, selected: String, select: (String) -> Unit) {
    NavigationBar(containerColor = Navy) {
        items.forEach { item ->
            NavigationBarItem(
                selected = selected == item.key,
                onClick = { select(item.key) },
                icon = { Text(item.short, fontWeight = FontWeight.Black) },
                label = { Text(stringResource(item.label), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp) },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = Color.White, selectedTextColor = Color.White, indicatorColor = Teal, unselectedIconColor = Aqua, unselectedTextColor = Color(0xFFB6C7CE)),
            )
        }
    }
}

@Composable
private fun AppBody(modifier: Modifier, state: AppUiState, destination: String, viewModel: AppViewModel, signOut: () -> Unit, openReaction: () -> Unit) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            state.bootstrap == null && state.loading -> LoadingState()
            state.bootstrap == null -> FullError(state.error ?: "Your mobile profile is unavailable.", viewModel::bootstrap, signOut)
            destination == "home" -> AthleteHome(state, viewModel, openReaction)
            destination == "lifts" -> AthleteLifts(state, viewModel)
            destination == "trends" -> Trends(state, viewModel, openReaction)
            destination == "history" -> History(state)
            destination == "profile" -> ProfileScreen(state, viewModel, signOut)
            destination == "overview" -> CoachOverview(state, viewModel)
            destination == "athletes" -> CoachAthletes(state, viewModel)
            destination == "entries" -> CoachEntries(state)
            destination == "schedule" -> CoachSchedule(state, viewModel)
            destination == "exercises" -> CoachExercises(state, viewModel)
        }
        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter), color = Teal)
        state.error?.let { message -> Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp), action = { TextButton(onClick = viewModel::dismissMessage) { Text(stringResource(R.string.dismiss)) } }) { Text(message.take(240)) } }
        state.notice?.let { message -> Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp), action = { TextButton(onClick = viewModel::dismissMessage) { Text(stringResource(R.string.ok)) } }) { Text(message) } }
    }
}

@Composable private fun LoadingState() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Teal) }

@Composable private fun FullError(message: String, retry: () -> Unit, signOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.app_open_error), style = MaterialTheme.typography.headlineSmall, color = Ink)
        Text(message, Modifier.padding(vertical = 16.dp), color = Muted)
        Button(onClick = retry) { Text(stringResource(R.string.try_again)) }
        TextButton(onClick = signOut) { Text(stringResource(R.string.sign_out)) }
    }
}

@Composable
private fun Page(title: String, eyebrow: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(eyebrow.uppercase(), color = Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Ink, fontWeight = FontWeight.Black, modifier = Modifier.semantics { heading() })
        Text(subtitle, color = Muted)
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AthleteHome(state: AppUiState, viewModel: AppViewModel, openReaction: () -> Unit) {
    var wellness by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf<PracticeOccurrence?>(null) }
    var duplicateWellness by remember { mutableStateOf<WellnessInput?>(null) }
    var duplicateSession by remember { mutableStateOf<SessionInput?>(null) }
    Page(stringResource(R.string.today), stringResource(R.string.athlete_dashboard), stringResource(R.string.today_subtitle)) {
        DateRail(state.selectedDate, viewModel::selectDate)
        val todayLogs = state.logs.filter { it.activityDate == state.selectedDate }
        SectionTitle(stringResource(R.string.todays_tasks))
        TaskCard(stringResource(R.string.daily_wellness), todayLogs.any { it.logType == "wellness" }, stringResource(R.string.wellness_detail)) { wellness = true }
        state.schedule.filter { it.activityDate == state.selectedDate && it.sessionKind != "lift" }.forEach { occurrence ->
            TaskCard(occurrence.label, todayLogs.any { it.practiceOccurrenceId == occurrence.id }, formatTime(occurrence.startsAt)) { session = occurrence }
        }
        if (state.schedule.none { it.activityDate == state.selectedDate && it.sessionKind != "lift" }) EmptyCard(stringResource(R.string.no_practices))
        SectionTitle(stringResource(R.string.recent_performance))
        SummaryGrid(state.progress)
        OutlinedButton(openReaction, Modifier.fillMaxWidth()) { Text(stringResource(R.string.reaction_20_trials)) }
    }
    if (wellness) WellnessDialog(state.selectedDate, { wellness = false }) { input ->
        viewModel.saveWellness(input, done = { wellness = false }, duplicate = { duplicateWellness = input })
    }
    session?.let { occurrence -> SessionDialog(occurrence, { session = null }) { input ->
        viewModel.saveSession(input, done = { session = null }, duplicate = { duplicateSession = input })
    } }
    duplicateWellness?.let { input -> DuplicateDialog(
        dismiss = { duplicateWellness = null },
        replace = { duplicateWellness = null; viewModel.saveWellness(input, overwrite = true, done = { wellness = false }) },
    ) }
    duplicateSession?.let { input -> DuplicateDialog(
        dismiss = { duplicateSession = null },
        replace = { duplicateSession = null; viewModel.saveSession(input, overwrite = true, done = { session = null }) },
    ) }
}

@Composable
private fun DuplicateDialog(dismiss: () -> Unit, replace: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.duplicate_title)) },
        text = { Text(stringResource(R.string.duplicate_message)) },
        confirmButton = { Button(replace) { Text(stringResource(R.string.overwrite)) } },
        dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun DateRail(selected: String, select: (String) -> Unit) {
    val date = runCatching { LocalDate.parse(selected) }.getOrElse { LocalDate.now() }
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (0L..6L).forEach { offset ->
            val item = monday.plusDays(offset)
            val active = item.toString() == selected
            Column(
                Modifier.width(62.dp).background(if (active) Navy else Color.White, RoundedCornerShape(14.dp)).clickable { select(item.toString()) }.padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(item.dayOfWeek.name.take(3), color = if (active) Aqua else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(item.dayOfMonth.toString(), color = if (active) Color.White else Ink, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable private fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun TaskCard(title: String, completed: Boolean, detail: String, click: () -> Unit) {
    Card(onClick = click, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(12.dp).background(if (completed) Teal else Color(0xFFD9E0E4), RoundedCornerShape(6.dp)))
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold, color = Ink); Text(detail, color = Muted, fontSize = 12.sp) }
            Text(stringResource(if (completed) R.string.completed else R.string.open).uppercase(), color = if (completed) Teal else Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun EmptyCard(text: String) { Card(colors = CardDefaults.cardColors(containerColor = PaleGold)) { Text(text, Modifier.fillMaxWidth().padding(16.dp), color = Gold) } }

@Composable
private fun SummaryGrid(progress: ProgressData?) {
    val items = listOf(
        stringResource(R.string.days_tracked) to (progress?.summary?.daysTracked?.toString() ?: "—"),
        stringResource(R.string.average_sleep) to (progress?.summary?.avgSleepHours?.let { "%.1f h".format(it) } ?: "—"),
        stringResource(R.string.average_soreness) to (progress?.summary?.avgSoreness?.let { "%.1f".format(it) } ?: "—"),
        stringResource(R.string.best_25y) to (progress?.summary?.best25ySeconds?.let { "%.2f s".format(it) } ?: "—"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { (label, value) -> MetricCard(label, value, Modifier.weight(1f)) } } }
    }
}

@Composable private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) { Card(modifier, colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp)) { Text(label.uppercase(), color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold); Text(value, color = Ink, fontWeight = FontWeight.Black, fontSize = 22.sp) } } }

@Composable
private fun AthleteLifts(state: AppUiState, viewModel: AppViewModel) {
    var logging by remember { mutableStateOf<PracticeOccurrence?>(null) }
    val range = weekRange(state.selectedDate)
    val lifts = state.schedule.filter { it.sessionKind == "lift" && it.activityDate in range.first..range.second }
    Page(stringResource(R.string.nav_lifts), stringResource(R.string.strength_training), stringResource(R.string.lifts_subtitle)) {
        DateRail(state.selectedDate, viewModel::selectDate)
        if (lifts.isEmpty()) EmptyCard(stringResource(R.string.no_lifts))
        lifts.forEach { lift ->
            Card(onClick = { logging = lift }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(lift.activityDate, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(lift.label, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${lift.liftBlocks.size} blocks · ${lift.liftPlan.size} exercises · ${formatTime(lift.startsAt)}", color = Muted)
                    Text(stringResource(if (lift.liftSubmissionCount > 0) R.string.submitted else R.string.open_workout), color = if (lift.liftSubmissionCount > 0) Teal else Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    logging?.let { lift -> LiftDialog(lift, { logging = null }) { rpe, fatigue, note, results -> viewModel.saveLift(lift.id, rpe, fatigue, note, results) { logging = null } } }
}

@Composable
private fun Trends(state: AppUiState, viewModel: AppViewModel, openReaction: () -> Unit) {
    Page(stringResource(R.string.nav_trends), stringResource(R.string.performance_analytics), stringResource(R.string.trends_subtitle)) {
        SummaryGrid(state.progress)
        SectionTitle(stringResource(R.string.wellness_trend))
        TrendChart(state.progress?.wellness?.mapNotNull { it.soreness?.toFloat() } ?: emptyList(), stringResource(R.string.soreness_chart))
        SectionTitle(stringResource(R.string.recent_effort))
        state.progress?.effort?.takeLast(8)?.reversed()?.forEach { DataRow(it.date, it.sessionLabel, "RPE ${it.rpe ?: "—"} · Fatigue ${it.fatigue ?: "—"}") }
        SectionTitle(stringResource(R.string.swim_changes))
        state.progress?.swimChanges?.takeLast(8)?.reversed()?.forEach { DataRow(it.weekStart, it.stroke, it.changeSeconds?.let { value -> "%+.2f s".format(value) } ?: "—") }
        SectionTitle(stringResource(R.string.reaction_history))
        if (state.reactions.isEmpty()) EmptyCard(stringResource(R.string.no_reactions))
        state.reactions.take(8).forEach { DataRow(it.activityDate, "${(it.accuracy * 100).roundToInt()}% accuracy", "${it.medianCorrectReactionMs ?: "—"} ms") }
        Button(openReaction, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_reaction_round)) }
        OutlinedButton(viewModel::refreshAll, Modifier.fillMaxWidth()) { Text(stringResource(R.string.refresh_analytics)) }
    }
}

@Composable
private fun TrendChart(values: List<Float>, label: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Muted, fontSize = 12.sp)
            if (values.size < 2) Text(stringResource(R.string.more_measurements), Modifier.padding(vertical = 30.dp), color = Muted)
            else Canvas(Modifier.fillMaxWidth().height(150.dp).semantics { contentDescription = "$label line chart with ${values.size} measurements" }) {
                val min = values.minOrNull() ?: 0f; val max = values.maxOrNull() ?: 1f; val spread = (max - min).coerceAtLeast(1f)
                values.zipWithNext().forEachIndexed { index, (a, b) ->
                    val x1 = size.width * index / (values.size - 1); val x2 = size.width * (index + 1) / (values.size - 1)
                    val y1 = size.height - ((a - min) / spread * size.height); val y2 = size.height - ((b - min) / spread * size.height)
                    drawLine(Teal, Offset(x1, y1), Offset(x2, y2), strokeWidth = 7f, cap = StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun History(state: AppUiState) {
    var filter by remember { mutableStateOf("all") }
    Page(stringResource(R.string.nav_history), stringResource(R.string.training_record), stringResource(R.string.history_subtitle)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all", "wellness", "practice", "test").forEach { item -> FilterChip(filter == item, { filter = item }, { Text(item.replaceFirstChar { it.uppercase() }) }) }
        }
        val logs = state.logs.filter { filter == "all" || it.logType == filter || (filter == "test" && it.logType.endsWith("_test")) }.sortedByDescending { it.activityDate }
        if (logs.isEmpty()) EmptyCard(stringResource(R.string.no_matching_entries))
        logs.forEach { log ->
            val values = if (log.logType == "wellness") "Soreness ${log.soreness ?: "—"} · Sleep ${log.sleepHours ?: "—"} h" else "RPE ${log.rpe ?: "—"} · Fatigue ${log.fatigue ?: "—"}"
            DataRow(log.activityDate, log.sessionLabel, values)
        }
    }
}

@Composable
private fun ProfileScreen(state: AppUiState, viewModel: AppViewModel, signOut: () -> Unit) {
    val profile = state.profile
    var editing by remember { mutableStateOf(false) }
    Page(stringResource(R.string.nav_profile), stringResource(R.string.account_lift_times), stringResource(R.string.profile_subtitle)) {
        profile?.let {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(it.displayName, style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                    Text("@${it.username}", color = Muted)
                    Text(it.teamCategory.replaceFirstChar { char -> char.uppercase() } + " team", color = Gold, fontWeight = FontWeight.Bold)
                    it.liftSignupDays.forEach { day -> Text("${day.dayLabel}: ${day.slots.firstOrNull { slot -> slot.seriesId == day.selectedSeriesId }?.let { slot -> "${slot.startLocalTime}–${slot.endLocalTime}" } ?: stringResource(R.string.not_selected)}") }
                    Button({ editing = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.edit_profile_lifts)) }
                }
            }
        } ?: EmptyCard(stringResource(R.string.profile_unavailable))
        OutlinedButton(signOut, Modifier.fillMaxWidth()) { Text(stringResource(R.string.sign_out)) }
    }
    if (editing && profile != null) ProfileDialog(profile, staff = false, dismiss = { editing = false }) { updated, liftIds -> viewModel.updateProfile(updated, liftIds) { editing = false } }
}

@Composable
private fun CoachOverview(state: AppUiState, viewModel: AppViewModel) {
    val athletes = state.directory?.athletes.orEmpty()
    val completed = state.logs.map { it.athleteId }.distinct().size
    Page(stringResource(R.string.team_overview), stringResource(R.string.staff_performance_view), stringResource(R.string.overview_subtitle)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(state.selectedAthleteId == null, { viewModel.selectAthlete(null) }, { Text(stringResource(R.string.whole_team)) })
            athletes.forEach { athlete -> FilterChip(state.selectedAthleteId == athlete.id, { viewModel.selectAthlete(athlete.id) }, { Text(athlete.displayName) }) }
        }
        SummaryGrid(state.progress)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard(stringResource(R.string.active_athletes), athletes.count { it.active }.toString(), Modifier.weight(1f))
            MetricCard(stringResource(R.string.logged_this_week), completed.toString(), Modifier.weight(1f))
        }
        SectionTitle(stringResource(R.string.readiness_attention))
        val alerts = state.logs.filter { (it.soreness ?: 0) >= 8 || (it.fatigue ?: 0) >= 8 || (it.sleepHours ?: 24.0) < 6.0 }.sortedByDescending { it.activityDate }.take(10)
        if (alerts.isEmpty()) EmptyCard(stringResource(R.string.no_readiness_alerts))
        alerts.forEach { DataRow(it.athleteName, it.activityDate, "Soreness ${it.soreness ?: "—"} · Fatigue ${it.fatigue ?: "—"} · Sleep ${it.sleepHours ?: "—"}") }
        SectionTitle(stringResource(R.string.team_effort))
        TrendChart(state.progress?.effort?.mapNotNull { it.rpe?.toFloat() } ?: emptyList(), "Session RPE")
    }
}

@Composable
private fun CoachAthletes(state: AppUiState, viewModel: AppViewModel) {
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    val athletes = state.directory?.athletes.orEmpty().filter { search.isBlank() || it.displayName.contains(search, true) || it.username.contains(search, true) }
    Page(stringResource(R.string.nav_athletes), stringResource(R.string.team_directory), stringResource(R.string.athletes_subtitle)) {
        OutlinedTextField(search, { search = it }, label = { Text(stringResource(R.string.search_athletes)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                athletes.forEach { athlete ->
                    Card(onClick = { viewModel.selectAthlete(athlete.id) }, colors = CardDefaults.cardColors(containerColor = if (state.selectedAthleteId == athlete.id) PaleGold else Color.White), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) { Text(athlete.displayName, color = Ink, fontWeight = FontWeight.Bold); Text("@${athlete.username} · ${athlete.teamCategory}", color = Muted, fontSize = 12.sp) }
                    }
                }
            }
            if (state.selectedAthleteId != null && state.profile != null) {
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.profile.displayName, style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                        Text("@${state.profile.username}", color = Muted)
                        Text("${state.profile.teamCategory} · ${state.profile.groupIds.size} groups", color = Gold)
                        Button({ editing = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.edit_assignments)) }
                        TextButton({ viewModel.selectAthlete(null) }) { Text(stringResource(R.string.close_detail)) }
                    }
                }
            }
        }
    }
    state.profile?.takeIf { editing }?.let { profile -> ProfileDialog(profile, staff = true, dismiss = { editing = false }) { updated, liftIds -> viewModel.updateProfile(updated, liftIds) { editing = false } } }
}

@Composable
private fun CoachEntries(state: AppUiState) {
    var search by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("all") }
    Page(stringResource(R.string.nav_entries), stringResource(R.string.team_training_record), stringResource(R.string.entries_subtitle)) {
        OutlinedTextField(search, { search = it }, label = { Text(stringResource(R.string.search_entries)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("all", "wellness", "practice", "test").forEach { value -> FilterChip(type == value, { type = value }, { Text(value.replaceFirstChar { it.uppercase() }) }) } }
        val entries = state.logs.filter { (search.isBlank() || it.athleteName.contains(search, true) || it.sessionLabel.contains(search, true)) && (type == "all" || it.logType == type || type == "test" && it.logType.endsWith("_test")) }.sortedByDescending { it.activityDate }
        if (entries.isEmpty()) EmptyCard(stringResource(R.string.no_team_entries))
        entries.forEach { log -> DataRow(log.athleteName, "${log.activityDate} · ${log.sessionLabel}", if (log.logType == "wellness") "Soreness ${log.soreness ?: "—"} · Sleep ${log.sleepHours ?: "—"}" else "RPE ${log.rpe ?: "—"} · Fatigue ${log.fatigue ?: "—"}") }
    }
}

@Composable
private fun CoachSchedule(state: AppUiState, viewModel: AppViewModel) {
    var creating by remember { mutableStateOf(false) }
    Page(stringResource(R.string.nav_schedule), stringResource(R.string.training_calendar), stringResource(R.string.schedule_subtitle)) {
        DateRail(state.selectedDate, viewModel::selectDate)
        Button({ creating = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_practice_test)) }
        val occurrences = state.schedule.filter { it.activityDate == state.selectedDate }.sortedBy { it.startsAt }
        if (occurrences.isEmpty()) EmptyCard(stringResource(R.string.no_sessions))
        occurrences.forEach { occurrence ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(occurrence.label, color = Ink, fontWeight = FontWeight.Bold); Text("${formatTime(occurrence.startsAt)}–${formatTime(occurrence.endsAt)} · ${occurrence.sessionKind}", color = Muted, fontSize = 12.sp) }
                        StatusPill(if (occurrence.sessionKind == "lift") occurrence.publicationStatus else occurrence.status)
                    }
                    if (occurrence.sessionKind == "lift") Text("${occurrence.liftBlocks.size} programmed blocks · ${occurrence.liftSubmissionCount} submissions", color = Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (occurrence.status == "scheduled") OutlinedButton({ viewModel.setPracticeStatus(occurrence.id, "cancelled") }) { Text(stringResource(R.string.cancel)) }
                        else Button({ viewModel.setPracticeStatus(occurrence.id, "scheduled") }) { Text(stringResource(R.string.restore)) }
                        if (occurrence.seriesId != null && occurrence.status == "scheduled") TextButton({ viewModel.setPracticeStatus(occurrence.id, "cancelled", true) }) { Text(stringResource(R.string.cancel_future)) }
                    }
                }
            }
        }
    }
    if (creating) PracticeDialog(state.selectedDate, state.directory?.groups.orEmpty(), { creating = false }) { body -> viewModel.createPractice(body) { creating = false } }
}

@Composable
private fun CoachExercises(state: AppUiState, viewModel: AppViewModel) {
    var search by remember { mutableStateOf("") }
    var includeArchived by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val exercises = state.exercises.filter { (includeArchived || !it.archived) && (search.isBlank() || it.name.contains(search, true)) }
    Page(stringResource(R.string.exercise_dictionary), stringResource(R.string.lift_programming), stringResource(R.string.exercises_subtitle)) {
        OutlinedTextField(search, { search = it }, label = { Text(stringResource(R.string.search_exercises)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically) { Switch(includeArchived, { includeArchived = it }); Text(stringResource(R.string.show_archived), Modifier.padding(start = 10.dp)); Spacer(Modifier.weight(1f)); Button({ creating = true }) { Text(stringResource(R.string.add_exercise)) } }
        if (exercises.isEmpty()) EmptyCard(stringResource(R.string.no_exercises))
        exercises.forEach { exercise ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(exercise.name, color = Ink, fontWeight = FontWeight.Bold); Text(exercise.trackingType ?: "No tracking type", color = Muted, fontSize = 12.sp); exercise.description?.let { Text(it, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
                    TextButton({ viewModel.updateExercise(exercise.copy(archived = !exercise.archived)) }) { Text(stringResource(if (exercise.archived) R.string.restore else R.string.archive)) }
                }
            }
        }
    }
    if (creating) ExerciseDialog({ creating = false }) { name, description, tracking -> viewModel.createExercise(name, description, tracking) { creating = false } }
}

@Composable private fun StatusPill(value: String) { Text(value.uppercase(), color = if (value == "published" || value == "scheduled") Teal else Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(if (value == "published" || value == "scheduled") Color(0xFFE6F5F4) else PaleGold, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 5.dp)) }

@Composable private fun DataRow(title: String, subtitle: String, value: String) { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(title, color = Ink, fontWeight = FontWeight.Bold); Text(subtitle, color = Muted, fontSize = 12.sp) }; Text(value, color = Teal, fontWeight = FontWeight.Bold, fontSize = 12.sp) } } }

@Composable
private fun WellnessDialog(date: String, dismiss: () -> Unit, save: (WellnessInput) -> Unit) {
    var soreness by remember { mutableStateOf("5") }; var stress by remember { mutableStateOf("5") }; var nutrition by remember { mutableStateOf("5") }; var sleep by remember { mutableStateOf("") }; var hr by remember { mutableStateOf("") }
    InputDialog(stringResource(R.string.daily_wellness), dismiss, {
        NumericField(stringResource(R.string.soreness_range), soreness) { soreness = it }; NumericField(stringResource(R.string.stress_range), stress) { stress = it }; NumericField(stringResource(R.string.nutrition_range), nutrition) { nutrition = it }; NumericField(stringResource(R.string.sleep_hours), sleep) { sleep = it }; NumericField(stringResource(R.string.resting_hr), hr) { hr = it }
    }) {
        val input = WellnessInput(date, soreness.toIntOrNull() ?: 0, stress.toIntOrNull() ?: 0, nutrition.toIntOrNull() ?: 0, sleep.toDoubleOrNull(), hr.toIntOrNull())
        if (input.soreness in 1..10 && input.academicStress in 1..10 && input.nutrition in 1..10) save(input)
    }
}

@Composable
private fun SessionDialog(occurrence: PracticeOccurrence, dismiss: () -> Unit, save: (SessionInput) -> Unit) {
    var rpe by remember { mutableStateOf("5") }; var fatigue by remember { mutableStateOf("5") }; var stroke by remember { mutableStateOf("freestyle") }; var time by remember { mutableStateOf("") }; var strokes by remember { mutableStateOf("") }; var kicks by remember { mutableStateOf("") }
    InputDialog(occurrence.label, dismiss, {
        NumericField(stringResource(R.string.rpe_range), rpe) { rpe = it }; NumericField(stringResource(R.string.fatigue_range), fatigue) { fatigue = it }
        if (occurrence.logType.endsWith("_test")) { Text(stringResource(R.string.stroke), fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("freestyle", "backstroke", "breaststroke", "fly").forEach { item -> FilterChip(stroke == item, { stroke = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }; NumericField(stringResource(R.string.time_25y_short), time) { time = it }; NumericField(stringResource(R.string.stroke_count), strokes) { strokes = it }; NumericField(stringResource(R.string.kick_count), kicks) { kicks = it } }
    }) { save(SessionInput(occurrence, rpe.toIntOrNull() ?: 0, fatigue.toIntOrNull() ?: 0, stroke.takeIf { occurrence.logType.endsWith("_test") }, time.toDoubleOrNull(), strokes.toIntOrNull(), kicks.toIntOrNull())) }
}

@Composable
private fun LiftDialog(lift: PracticeOccurrence, dismiss: () -> Unit, save: (Int, Int, String?, List<LiftSetResult>) -> Unit) {
    var rpe by remember { mutableStateOf("5") }; var fatigue by remember { mutableStateOf("5") }; var note by remember { mutableStateOf("") }
    val loads = remember { mutableStateMapOf<String, String>() }; val reps = remember { mutableStateMapOf<String, String>() }; val completed = remember { mutableStateMapOf<String, Boolean>() }
    InputDialog(lift.label, dismiss, {
        lift.liftBlocks.forEach { block -> Text(block.name, style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold); block.exercises.forEach { exercise -> Text(exercise.name, fontWeight = FontWeight.Bold); exercise.instructions?.let { Text(it, color = Muted, fontSize = 12.sp) }; exercise.sets.forEach { set -> val key = "${exercise.position}:${set.setIndex}"; Text("Set ${set.setIndex} · ${set.prescribedLoad ?: "—"} ${set.loadLabel} · ${set.prescribedReps ?: "—"} ${set.repsLabel}", color = Muted, fontSize = 12.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { NumericField("Load", loads[key].orEmpty(), Modifier.weight(1f)) { loads[key] = it }; NumericField("Reps", reps[key].orEmpty(), Modifier.weight(1f)) { reps[key] = it }; Checkbox(completed[key] == true, { completed[key] = it }) } } } }
        NumericField(stringResource(R.string.rpe_range), rpe) { rpe = it }; NumericField(stringResource(R.string.fatigue_range), fatigue) { fatigue = it }; OutlinedTextField(note, { note = it }, label = { Text(stringResource(R.string.notes)) }, modifier = Modifier.fillMaxWidth())
    }) {
        val results = lift.liftPlan.flatMap { exercise -> exercise.sets.map { set -> val key = "${exercise.position}:${set.setIndex}"; LiftSetResult(exercise.position, set.setIndex, loads[key]?.toDoubleOrNull(), reps[key]?.toDoubleOrNull(), completed[key] == true) } }
        save(rpe.toIntOrNull() ?: 0, fatigue.toIntOrNull() ?: 0, note.ifBlank { null }, results)
    }
}

@Composable
private fun ProfileDialog(profile: AthleteProfileDetail, staff: Boolean, dismiss: () -> Unit, save: (AthleteProfileDetail, List<String>) -> Unit) {
    var name by remember { mutableStateOf(profile.displayName) }; var category by remember { mutableStateOf(profile.teamCategory) }; val groups = remember { mutableStateListOf<String>().apply { addAll(profile.groupIds) } }; val selectedLift = remember { mutableStateMapOf<Int, String>().apply { profile.liftSignupDays.forEach { day -> day.selectedSeriesId?.let { put(day.weekday, it) } } } }
    InputDialog("${stringResource(R.string.nav_profile)} · ${profile.displayName}", dismiss, {
        OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.display_name)) }, modifier = Modifier.fillMaxWidth())
        Text(stringResource(R.string.team_category), fontWeight = FontWeight.Bold); Row { listOf("men", "women", "unassigned").forEach { item -> FilterChip(category == item, { category = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }
        if (staff) { Text(stringResource(R.string.training_groups), fontWeight = FontWeight.Bold); profile.groups.forEach { group -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(groups.contains(group.id), { checked -> if (checked) groups.add(group.id) else groups.remove(group.id) }); Text(group.name) } } }
        Text(stringResource(R.string.weekly_lift_times), fontWeight = FontWeight.Bold); profile.liftSignupDays.forEach { day -> Text(day.dayLabel, color = Gold, fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { day.slots.forEach { slot -> FilterChip(selectedLift[day.weekday] == slot.seriesId, { selectedLift[day.weekday] = slot.seriesId }, { Text("${slot.startLocalTime}–${slot.endLocalTime}") }, Modifier.padding(end = 6.dp)) } } }
    }) { save(profile.copy(displayName = name, teamCategory = category, groupIds = groups.toList()), selectedLift.values.toList()) }
}

@Composable
private fun PracticeDialog(date: String, groups: List<TrainingGroup>, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var label by remember { mutableStateOf("") }; var logType by remember { mutableStateOf("practice") }; var start by remember { mutableStateOf("07:00") }; var end by remember { mutableStateOf("09:00") }; var recurring by remember { mutableStateOf(false) }; var target by remember { mutableStateOf("all") }
    InputDialog(stringResource(R.string.add_practice_test), dismiss, {
        OutlinedTextField(label, { label = it }, label = { Text(stringResource(R.string.session_label)) }, modifier = Modifier.fillMaxWidth()); Text(stringResource(R.string.form_type), fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("practice", "monday_test", "friday_test").forEach { item -> FilterChip(logType == item, { logType = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }; OutlinedTextField(start, { start = it }, label = { Text(stringResource(R.string.start_time)) }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(end, { end = it }, label = { Text(stringResource(R.string.end_time)) }, modifier = Modifier.fillMaxWidth()); Row(verticalAlignment = Alignment.CenterVertically) { Switch(recurring, { recurring = it }); Text(stringResource(R.string.repeat_weekly), Modifier.padding(start = 8.dp)) }; Text(stringResource(R.string.audience), fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { FilterChip(target == "all", { target = "all" }, { Text(stringResource(R.string.all_swimmers)) }, Modifier.padding(end = 6.dp)); groups.filter { it.purpose == "swim" }.forEach { group -> FilterChip(target == group.id, { target = group.id }, { Text(group.name) }, Modifier.padding(end = 6.dp)) } }
    }) { save(mapOf("label" to label, "logType" to logType, "activityDate" to date, "startTime" to start, "endTime" to end, "recurring" to recurring, "targetKind" to if (target == "all") "all" else "group", "targetValue" to target.takeIf { it != "all" })) }
}

@Composable
private fun ExerciseDialog(dismiss: () -> Unit, save: (String, String?, String?) -> Unit) {
    var name by remember { mutableStateOf("") }; var description by remember { mutableStateOf("") }; var tracking by remember { mutableStateOf("") }
    InputDialog(stringResource(R.string.add_exercise), dismiss, { OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.name)) }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(description, { description = it }, label = { Text(stringResource(R.string.description)) }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(tracking, { tracking = it }, label = { Text(stringResource(R.string.tracking_type)) }, modifier = Modifier.fillMaxWidth()) }) { if (name.isNotBlank()) save(name, description.ifBlank { null }, tracking.ifBlank { null }) }
}

@Composable
private fun InputDialog(title: String, dismiss: () -> Unit, fields: @Composable ColumnScope.() -> Unit, save: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title, color = Ink, fontWeight = FontWeight.Bold) },
        text = { Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = fields) },
        confirmButton = { Button(save) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable private fun NumericField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), change: (String) -> Unit) = OutlinedTextField(value, change, label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = modifier, singleLine = true)

private fun formatTime(value: String): String = runCatching { OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("h:mm a")) }.getOrDefault(value.takeLast(8).take(5))
