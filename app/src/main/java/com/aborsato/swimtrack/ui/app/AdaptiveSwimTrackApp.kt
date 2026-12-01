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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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

private data class Destination(val key: String, val label: String, val short: String)

private val athleteDestinations = listOf(
    Destination("home", "Home", "H"),
    Destination("trends", "Trends", "T"),
    Destination("history", "History", "R"),
)
private val staffDestinations = listOf(
    Destination("overview", "Overview", "O"),
    Destination("entries", "Entries", "E"),
    Destination("schedule", "Schedule", "S"),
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
        Text(if (profile?.role == "athlete") "ATHLETE PERFORMANCE" else "COACH PERFORMANCE", color = Aqua, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(22.dp))
        items.forEach { item ->
            val active = selected == item.key
            Row(
                Modifier.fillMaxWidth().background(if (active) Teal else Color.Transparent, RoundedCornerShape(12.dp)).clickable { select(item.key) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(item.short, color = if (active) Color.White else Aqua, fontWeight = FontWeight.Bold)
                Text(item.label, color = Color.White, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
        Spacer(Modifier.weight(1f))
        Text(profile?.displayName ?: "SwimTrack", color = Color.White, fontWeight = FontWeight.Bold)
        Text(profile?.username ?: "", color = Color(0xFF9EB3BE), fontSize = 12.sp)
        TextButton(onClick = signOut) { Text("Sign out", color = Aqua) }
    }
}

@Composable
private fun MobileHeader(profile: AppProfile?, signOut: () -> Unit) {
    TopAppBar(
        title = { Column { Text("SwimTrack", fontWeight = FontWeight.Black, color = Ink); Text(profile?.displayName ?: "Performance", fontSize = 11.sp, color = Muted) } },
        actions = { TextButton(onClick = signOut) { Text("Sign out") } },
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
                label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 10.sp) },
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
        state.error?.let { message -> Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp), action = { TextButton(onClick = viewModel::dismissMessage) { Text("Dismiss") } }) { Text(message.take(240)) } }
        state.notice?.let { message -> Snackbar(Modifier.align(Alignment.BottomCenter).padding(16.dp), action = { TextButton(onClick = viewModel::dismissMessage) { Text("OK") } }) { Text(message) } }
    }
}

@Composable private fun LoadingState() = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Teal) }

@Composable private fun FullError(message: String, retry: () -> Unit, signOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SwimTrack could not open", style = MaterialTheme.typography.headlineSmall, color = Ink)
        Text(message, Modifier.padding(vertical = 16.dp), color = Muted)
        Button(onClick = retry) { Text("Try again") }
        TextButton(onClick = signOut) { Text("Sign out") }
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
    Page("Today", "Athlete dashboard", "Your schedule, recovery check-in, and recent performance in one place.") {
        DateRail(state.selectedDate, viewModel::selectDate)
        val todayLogs = state.logs.filter { it.activityDate == state.selectedDate }
        SectionTitle("Today’s tasks")
        TaskCard("Daily wellness", todayLogs.any { it.logType == "wellness" }, "Recovery, sleep, and readiness") { wellness = true }
        state.schedule.filter { it.activityDate == state.selectedDate && it.sessionKind != "lift" }.forEach { occurrence ->
            TaskCard(occurrence.label, todayLogs.any { it.practiceOccurrenceId == occurrence.id }, formatTime(occurrence.startsAt)) { session = occurrence }
        }
        if (state.schedule.none { it.activityDate == state.selectedDate && it.sessionKind != "lift" }) EmptyCard("No swim or test sessions are scheduled for this day.")
        SectionTitle("Recent performance")
        SummaryGrid(state.progress)
    }
    if (wellness) WellnessDialog(state.selectedDate, { wellness = false }) { viewModel.saveWellness(it) { wellness = false } }
    session?.let { occurrence -> SessionDialog(occurrence, { session = null }) { viewModel.saveSession(it) { session = null } } }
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
            Text(if (completed) "COMPLETED" else "OPEN", color = if (completed) Teal else Gold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable private fun EmptyCard(text: String) { Card(colors = CardDefaults.cardColors(containerColor = PaleGold)) { Text(text, Modifier.fillMaxWidth().padding(16.dp), color = Gold) } }

@Composable
private fun SummaryGrid(progress: ProgressData?) {
    val items = listOf(
        "Days tracked" to (progress?.summary?.daysTracked?.toString() ?: "—"),
        "Average sleep" to (progress?.summary?.avgSleepHours?.let { "%.1f h".format(it) } ?: "—"),
        "Average soreness" to (progress?.summary?.avgSoreness?.let { "%.1f".format(it) } ?: "—"),
        "Best 25y" to (progress?.summary?.best25ySeconds?.let { "%.2f s".format(it) } ?: "—"),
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
    Page("Track lift", "Strength training", "Open your assigned workout, record every set, and finish with effort and fatigue.") {
        DateRail(state.selectedDate, viewModel::selectDate)
        if (lifts.isEmpty()) EmptyCard("No assigned lifts are available for this week.")
        lifts.forEach { lift ->
            Card(onClick = { logging = lift }, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(lift.activityDate, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(lift.label, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${lift.liftBlocks.size} blocks · ${lift.liftPlan.size} exercises · ${formatTime(lift.startsAt)}", color = Muted)
                    Text(if (lift.liftSubmissionCount > 0) "Submitted" else "Open workout", color = if (lift.liftSubmissionCount > 0) Teal else Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    logging?.let { lift -> LiftDialog(lift, { logging = null }) { rpe, fatigue, note, results -> viewModel.saveLift(lift.id, rpe, fatigue, note, results) { logging = null } } }
}

@Composable
private fun Trends(state: AppUiState, viewModel: AppViewModel, openReaction: () -> Unit) {
    Page("Trends", "Performance analytics", "Balanced wellness, effort, swim-test, and reaction trends from live SwimTrack data.") {
        SummaryGrid(state.progress)
        SectionTitle("Wellness trend")
        TrendChart(state.progress?.wellness?.mapNotNull { it.soreness?.toFloat() } ?: emptyList(), "Soreness")
        SectionTitle("Recent effort")
        state.progress?.effort?.takeLast(8)?.reversed()?.forEach { DataRow(it.date, it.sessionLabel, "RPE ${it.rpe ?: "—"} · Fatigue ${it.fatigue ?: "—"}") }
        SectionTitle("Like-for-like swim changes")
        state.progress?.swimChanges?.takeLast(8)?.reversed()?.forEach { DataRow(it.weekStart, it.stroke, it.changeSeconds?.let { value -> "%+.2f s".format(value) } ?: "—") }
        OutlinedButton(viewModel::refreshAll, Modifier.fillMaxWidth()) { Text("Refresh analytics") }
    }
}

@Composable
private fun TrendChart(values: List<Float>, label: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, color = Muted, fontSize = 12.sp)
            if (values.size < 2) Text("More measurements are needed.", Modifier.padding(vertical = 30.dp), color = Muted)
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
    Page("History", "Training record", "Review wellness, swim, test, and lift entries by date.") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all", "wellness", "practice", "test").forEach { item -> FilterChip(filter == item, { filter = item }, { Text(item.replaceFirstChar { it.uppercase() }) }) }
        }
        val logs = state.logs.filter { filter == "all" || it.logType == filter || (filter == "test" && it.logType.endsWith("_test")) }.sortedByDescending { it.activityDate }
        if (logs.isEmpty()) EmptyCard("No entries match this filter.")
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
    Page("Profile", "Account and lift times", "Manage your SwimTrack identity and weekly strength-training selections.") {
        profile?.let {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(it.displayName, style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                    Text("@${it.username}", color = Muted)
                    Text(it.teamCategory.replaceFirstChar { char -> char.uppercase() } + " team", color = Gold, fontWeight = FontWeight.Bold)
                    it.liftSignupDays.forEach { day -> Text("${day.dayLabel}: ${day.slots.firstOrNull { slot -> slot.seriesId == day.selectedSeriesId }?.let { slot -> "${slot.startLocalTime}–${slot.endLocalTime}" } ?: "Not selected"}") }
                    Button({ editing = true }, Modifier.fillMaxWidth()) { Text("Edit profile and lift times") }
                }
            }
        } ?: EmptyCard("Profile details are not available.")
        OutlinedButton(signOut, Modifier.fillMaxWidth()) { Text("Sign out") }
    }
    if (editing && profile != null) ProfileDialog(profile, staff = false, dismiss = { editing = false }) { updated, liftIds -> viewModel.updateProfile(updated, liftIds) { editing = false } }
}

@Composable
private fun CoachOverview(state: AppUiState, viewModel: AppViewModel) {
    val completed = state.logs.map { it.athleteId }.distinct().size
    Page("Team overview", "Staff performance view", "Balanced athlete-day analytics across the selected subject and period.") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(state.selectedAthleteId == null, { viewModel.selectAthlete(null) }, { Text("Whole team") })
        }
        SummaryGrid(state.progress)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Scheduled sessions", state.schedule.size.toString(), Modifier.weight(1f))
            MetricCard("Logged this week", completed.toString(), Modifier.weight(1f))
        }
        SectionTitle("Readiness attention")
        val alerts = state.logs.filter { (it.soreness ?: 0) >= 8 || (it.fatigue ?: 0) >= 8 || (it.sleepHours ?: 24.0) < 6.0 }.sortedByDescending { it.activityDate }.take(10)
        if (alerts.isEmpty()) EmptyCard("No high soreness, fatigue, or low-sleep observations in this period.")
        alerts.forEach { DataRow(it.athleteName, it.activityDate, "Soreness ${it.soreness ?: "—"} · Fatigue ${it.fatigue ?: "—"} · Sleep ${it.sleepHours ?: "—"}") }
        SectionTitle("Team effort")
        TrendChart(state.progress?.effort?.mapNotNull { it.rpe?.toFloat() } ?: emptyList(), "Session RPE")
    }
}

@Composable
private fun CoachAthletes(state: AppUiState, viewModel: AppViewModel) {
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    val athletes = state.directory?.athletes.orEmpty().filter { search.isBlank() || it.displayName.contains(search, true) || it.username.contains(search, true) }
    Page("Athletes", "Team directory", "Search athletes, inspect their training context, and maintain assignments.") {
        OutlinedTextField(search, { search = it }, label = { Text("Search athletes") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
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
                        Button({ editing = true }, Modifier.fillMaxWidth()) { Text("Edit assignments") }
                        TextButton({ viewModel.selectAthlete(null) }) { Text("Close detail") }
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
    Page("Entries", "Team training record", "Review wellness, practice, and test submissions across the team.") {
        OutlinedTextField(search, { search = it }, label = { Text("Search athlete or session") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("all", "wellness", "practice", "test").forEach { value -> FilterChip(type == value, { type = value }, { Text(value.replaceFirstChar { it.uppercase() }) }) } }
        val entries = state.logs.filter { (search.isBlank() || it.athleteName.contains(search, true) || it.sessionLabel.contains(search, true)) && (type == "all" || it.logType == type || type == "test" && it.logType.endsWith("_test")) }.sortedByDescending { it.activityDate }
        if (entries.isEmpty()) EmptyCard("No team entries match these filters.")
        entries.forEach { log -> DataRow(log.athleteName, "${log.activityDate} · ${log.sessionLabel}", if (log.logType == "wellness") "Soreness ${log.soreness ?: "—"} · Sleep ${log.sleepHours ?: "—"}" else "RPE ${log.rpe ?: "—"} · Fatigue ${log.fatigue ?: "—"}") }
    }
}

@Composable
private fun CoachSchedule(state: AppUiState, viewModel: AppViewModel) {
    Page("Schedule", "Training calendar", "Review scheduled practices and tests.") {
        DateRail(state.selectedDate, viewModel::selectDate)
        val occurrences = state.schedule.filter { it.activityDate == state.selectedDate }.sortedBy { it.startsAt }
        if (occurrences.isEmpty()) EmptyCard("No sessions are scheduled for this day.")
        occurrences.forEach { occurrence ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(occurrence.label, color = Ink, fontWeight = FontWeight.Bold); Text("${formatTime(occurrence.startsAt)}–${formatTime(occurrence.endsAt)} · ${occurrence.sessionKind}", color = Muted, fontSize = 12.sp) }
                        StatusPill(if (occurrence.sessionKind == "lift") occurrence.publicationStatus else occurrence.status)
                    }
                    if (occurrence.sessionKind == "lift") Text("${occurrence.liftBlocks.size} programmed blocks · ${occurrence.liftSubmissionCount} submissions", color = Muted)
                }
            }
        }
    }
}

@Composable
private fun CoachExercises(state: AppUiState, viewModel: AppViewModel) {
    var search by remember { mutableStateOf("") }
    var includeArchived by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val exercises = state.exercises.filter { (includeArchived || !it.archived) && (search.isBlank() || it.name.contains(search, true)) }
    Page("Exercise dictionary", "Lift programming", "Search, add, archive, and maintain exercises used in future lifts.") {
        OutlinedTextField(search, { search = it }, label = { Text("Search exercises") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(verticalAlignment = Alignment.CenterVertically) { Switch(includeArchived, { includeArchived = it }); Text("Show archived", Modifier.padding(start = 10.dp)); Spacer(Modifier.weight(1f)); Button({ creating = true }) { Text("Add exercise") } }
        if (exercises.isEmpty()) EmptyCard("No exercises match this search.")
        exercises.forEach { exercise ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(exercise.name, color = Ink, fontWeight = FontWeight.Bold); Text(exercise.trackingType ?: "No tracking type", color = Muted, fontSize = 12.sp); exercise.description?.let { Text(it, color = Muted, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
                    TextButton({ viewModel.updateExercise(exercise.copy(archived = !exercise.archived)) }) { Text(if (exercise.archived) "Restore" else "Archive") }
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
    InputDialog("Daily wellness", dismiss, {
        NumericField("Soreness (1–10)", soreness) { soreness = it }; NumericField("Academic stress (1–10)", stress) { stress = it }; NumericField("Nutrition (1–10)", nutrition) { nutrition = it }; NumericField("Sleep hours", sleep) { sleep = it }; NumericField("Resting heart rate", hr) { hr = it }
    }) {
        val input = WellnessInput(date, soreness.toIntOrNull() ?: 0, stress.toIntOrNull() ?: 0, nutrition.toIntOrNull() ?: 0, sleep.toDoubleOrNull(), hr.toIntOrNull())
        if (input.soreness in 1..10 && input.academicStress in 1..10 && input.nutrition in 1..10) save(input)
    }
}

@Composable
private fun SessionDialog(occurrence: PracticeOccurrence, dismiss: () -> Unit, save: (SessionInput) -> Unit) {
    var rpe by remember { mutableStateOf("5") }; var fatigue by remember { mutableStateOf("5") }; var stroke by remember { mutableStateOf("freestyle") }; var time by remember { mutableStateOf("") }; var strokes by remember { mutableStateOf("") }; var kicks by remember { mutableStateOf("") }
    InputDialog(occurrence.label, dismiss, {
        NumericField("Session RPE (1–10)", rpe) { rpe = it }; NumericField("Fatigue (1–10)", fatigue) { fatigue = it }
        if (occurrence.logType.endsWith("_test")) { Text("Stroke", fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("freestyle", "backstroke", "breaststroke", "fly").forEach { item -> FilterChip(stroke == item, { stroke = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }; NumericField("25-yard time", time) { time = it }; NumericField("Stroke count", strokes) { strokes = it }; NumericField("Kick count", kicks) { kicks = it } }
    }) { save(SessionInput(occurrence, rpe.toIntOrNull() ?: 0, fatigue.toIntOrNull() ?: 0, stroke.takeIf { occurrence.logType.endsWith("_test") }, time.toDoubleOrNull(), strokes.toIntOrNull(), kicks.toIntOrNull())) }
}

@Composable
private fun LiftDialog(lift: PracticeOccurrence, dismiss: () -> Unit, save: (Int, Int, String?, List<LiftSetResult>) -> Unit) {
    var rpe by remember { mutableStateOf("5") }; var fatigue by remember { mutableStateOf("5") }; var note by remember { mutableStateOf("") }
    val loads = remember { mutableStateMapOf<String, String>() }; val reps = remember { mutableStateMapOf<String, String>() }; val completed = remember { mutableStateMapOf<String, Boolean>() }
    InputDialog(lift.label, dismiss, {
        lift.liftBlocks.forEach { block -> Text(block.name, style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold); block.exercises.forEach { exercise -> Text(exercise.name, fontWeight = FontWeight.Bold); exercise.instructions?.let { Text(it, color = Muted, fontSize = 12.sp) }; exercise.sets.forEach { set -> val key = "${exercise.position}:${set.setIndex}"; Text("Set ${set.setIndex} · ${set.prescribedLoad ?: "—"} ${set.loadLabel} · ${set.prescribedReps ?: "—"} ${set.repsLabel}", color = Muted, fontSize = 12.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { NumericField("Load", loads[key].orEmpty(), Modifier.weight(1f)) { loads[key] = it }; NumericField("Reps", reps[key].orEmpty(), Modifier.weight(1f)) { reps[key] = it }; Checkbox(completed[key] == true, { completed[key] = it }) } } } }
        NumericField("RPE (1–10)", rpe) { rpe = it }; NumericField("Fatigue (1–10)", fatigue) { fatigue = it }; OutlinedTextField(note, { note = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
    }) {
        val results = lift.liftPlan.flatMap { exercise -> exercise.sets.map { set -> val key = "${exercise.position}:${set.setIndex}"; LiftSetResult(exercise.position, set.setIndex, loads[key]?.toDoubleOrNull(), reps[key]?.toDoubleOrNull(), completed[key] == true) } }
        save(rpe.toIntOrNull() ?: 0, fatigue.toIntOrNull() ?: 0, note.ifBlank { null }, results)
    }
}

@Composable
private fun ProfileDialog(profile: AthleteProfileDetail, staff: Boolean, dismiss: () -> Unit, save: (AthleteProfileDetail, List<String>) -> Unit) {
    var name by remember { mutableStateOf(profile.displayName) }; var category by remember { mutableStateOf(profile.teamCategory) }; val groups = remember { mutableStateListOf<String>().apply { addAll(profile.groupIds) } }; val selectedLift = remember { mutableStateMapOf<Int, String>().apply { profile.liftSignupDays.forEach { day -> day.selectedSeriesId?.let { put(day.weekday, it) } } } }
    InputDialog("Edit ${profile.displayName}", dismiss, {
        OutlinedTextField(name, { name = it }, label = { Text("Display name") }, modifier = Modifier.fillMaxWidth())
        Text("Team category", fontWeight = FontWeight.Bold); Row { listOf("men", "women", "unassigned").forEach { item -> FilterChip(category == item, { category = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }
        if (staff) { Text("Training groups", fontWeight = FontWeight.Bold); profile.groups.forEach { group -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(groups.contains(group.id), { checked -> if (checked) groups.add(group.id) else groups.remove(group.id) }); Text(group.name) } } }
        Text("Weekly lift times", fontWeight = FontWeight.Bold); profile.liftSignupDays.forEach { day -> Text(day.dayLabel, color = Gold, fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { day.slots.forEach { slot -> FilterChip(selectedLift[day.weekday] == slot.seriesId, { selectedLift[day.weekday] = slot.seriesId }, { Text("${slot.startLocalTime}–${slot.endLocalTime}") }, Modifier.padding(end = 6.dp)) } } }
    }) { save(profile.copy(displayName = name, teamCategory = category, groupIds = groups.toList()), selectedLift.values.toList()) }
}

@Composable
private fun PracticeDialog(date: String, groups: List<TrainingGroup>, dismiss: () -> Unit, save: (Map<String, Any?>) -> Unit) {
    var label by remember { mutableStateOf("") }; var logType by remember { mutableStateOf("practice") }; var start by remember { mutableStateOf("07:00") }; var end by remember { mutableStateOf("09:00") }; var recurring by remember { mutableStateOf(false) }; var target by remember { mutableStateOf("all") }
    InputDialog("Add practice or test", dismiss, {
        OutlinedTextField(label, { label = it }, label = { Text("Session label") }, modifier = Modifier.fillMaxWidth()); Text("Form type", fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("practice", "monday_test", "friday_test").forEach { item -> FilterChip(logType == item, { logType = item }, { Text(item) }, Modifier.padding(end = 6.dp)) } }; OutlinedTextField(start, { start = it }, label = { Text("Start time") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(end, { end = it }, label = { Text("End time") }, modifier = Modifier.fillMaxWidth()); Row(verticalAlignment = Alignment.CenterVertically) { Switch(recurring, { recurring = it }); Text("Repeat weekly", Modifier.padding(start = 8.dp)) }; Text("Audience", fontWeight = FontWeight.Bold); Row(Modifier.horizontalScroll(rememberScrollState())) { FilterChip(target == "all", { target = "all" }, { Text("All swimmers") }, Modifier.padding(end = 6.dp)); groups.filter { it.purpose == "swim" }.forEach { group -> FilterChip(target == group.id, { target = group.id }, { Text(group.name) }, Modifier.padding(end = 6.dp)) } }
    }) { save(mapOf("label" to label, "logType" to logType, "activityDate" to date, "startTime" to start, "endTime" to end, "recurring" to recurring, "targetKind" to if (target == "all") "all" else "group", "targetValue" to target.takeIf { it != "all" })) }
}

@Composable
private fun ExerciseDialog(dismiss: () -> Unit, save: (String, String?, String?) -> Unit) {
    var name by remember { mutableStateOf("") }; var description by remember { mutableStateOf("") }; var tracking by remember { mutableStateOf("") }
    InputDialog("Add exercise", dismiss, { OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth()); OutlinedTextField(tracking, { tracking = it }, label = { Text("Tracking type") }, modifier = Modifier.fillMaxWidth()) }) { if (name.isNotBlank()) save(name, description.ifBlank { null }, tracking.ifBlank { null }) }
}

@Composable
private fun InputDialog(title: String, dismiss: () -> Unit, fields: @Composable ColumnScope.() -> Unit, save: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(title, color = Ink, fontWeight = FontWeight.Bold) },
        text = { Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp), content = fields) },
        confirmButton = { Button(save) { Text("Save") } },
        dismissButton = { TextButton(dismiss) { Text("Cancel") } },
    )
}

@Composable private fun NumericField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), change: (String) -> Unit) = OutlinedTextField(value, change, label = { Text(label) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = modifier, singleLine = true)

private fun formatTime(value: String): String = runCatching { OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("h:mm a")) }.getOrDefault(value.takeLast(8).take(5))
