package com.choreme.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import com.choreme.core.ui.groceryName
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import com.choreme.core.ui.AddButton
import com.choreme.core.ui.offerUndo
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableIntStateOf
import com.choreme.core.ui.R as CoreUiR
import com.choreme.core.ui.SubTab
import com.choreme.core.ui.SubTabs
import com.choreme.core.ui.TabHeader
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import com.choreme.core.model.chore.Chore
import com.choreme.core.ui.ItemIcon
import com.choreme.core.ui.choreTitle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.choreme.core.model.home.FirstStep
import com.choreme.core.model.home.StepState
import com.choreme.core.model.home.firstRunSteps
import com.choreme.core.model.home.showFirstRun
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choreme.core.model.home.DayTimeline
import com.choreme.core.model.room.RoomNudge
import com.choreme.core.model.room.YourTask
import com.choreme.core.model.home.EventEntry
import com.choreme.core.model.home.TripEntry
import com.choreme.core.model.weather.WeatherUnits
import com.choreme.core.ui.EmptyState
import com.choreme.core.ui.HeroCard
import com.choreme.core.ui.NosButton
import com.choreme.core.ui.NosButtonStyle
import com.choreme.core.ui.NosCard
import com.choreme.core.ui.SectionLabel
import com.choreme.core.ui.describe
import com.choreme.core.ui.icon
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class HomeTab { TODAY, WEEK }

/** Today / Week under the top edge (the Agenda is a tab of its own). */
@Composable
internal fun HomeSubTabs(selected: Int, onSelect: (Int) -> Unit) {
    SubTabs(
        listOf(
            SubTab(stringResource(R.string.home_tab_today), CoreUiR.drawable.ic_tab_today),
            SubTab(stringResource(R.string.home_tab_week), CoreUiR.drawable.ic_tab_week),
        ),
        selected,
        onSelect,
    )
}

/** Casa: the sub-tabs Today (the weather house and the day) and Week (the regular trips). */
@Composable
internal fun HomeScreen(
    onOpenChores: () -> Unit,
    onAddChore: () -> Unit,
    onOpenGroceries: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenAgenda: () -> Unit,
    onAddEvent: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(notificationsAllowed(context)) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsAllowed = it }
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = notificationsAllowed(context)
        onPauseOrDispose { }
    }
    val setupSteps = state.setup?.let { facts ->
        firstRunSteps(facts.copy(notificationsAllowed = notificationsAllowed)).takeIf { showFirstRun(it, state.setupHidden) }
    }.orEmpty()
    // The sub-tabs swipe too; the pager remembers the page across going to another tab and back.
    var savedTab by rememberSaveable { mutableIntStateOf(HomeTab.TODAY.ordinal) }
    val pager = rememberPagerState(initialPage = savedTab) { HomeTab.entries.size }
    LaunchedEffect(pager.currentPage) { savedTab = pager.currentPage }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        HomeSubTabs(pager.currentPage) { scope.launch { pager.animateScrollToPage(it) } }
        HorizontalPager(pager, Modifier.fillMaxSize(), verticalAlignment = Alignment.Top) { page ->
        when (HomeTab.entries[page]) {
            HomeTab.TODAY -> HomeContent(
                state,
                onOpenChores = onOpenChores,
                onAddChore = onAddChore,
                onOpenGroceries = onOpenGroceries,
                onAddEvent = onAddEvent,
                onOpenAgenda = onOpenAgenda,
                onOpenWeek = { scope.launch { pager.animateScrollToPage(HomeTab.WEEK.ordinal) } },
                setupSteps = setupSteps,
                onSetupStep = { step ->
                    when (step) {
                        FirstStep.SAVE_HOME, FirstStep.SHARE_LOCATION -> onOpenMap()
                        FirstStep.PLAN_TRIP -> onOpenSettings()
                        FirstStep.ALLOW_NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                },
                onHideSetup = viewModel::hideSetup,
                onTake = { chore ->
                    viewModel.take(chore)?.let { change ->
                        scope.launch { if (snackbar.offerUndo(context, R.string.home_taken_undo, chore.title)) viewModel.undo(change) }
                    }
                },
                onDone = { chore ->
                    viewModel.complete(chore)?.let { change ->
                        scope.launch { if (snackbar.offerUndo(context, R.string.home_done_undo, chore.title)) viewModel.undo(change) }
                    }
                },
            )
            HomeTab.WEEK -> WeekAheadScreen(onPlanTrips = onOpenSettings)
        }
        }
    }
    SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }
}

/** The Home tab, drawn from [state] alone so it can be screenshotted: the weather house, the day's card and its timeline. */
@Composable
internal fun HomeContent(
    state: HomeUiState,
    onOpenChores: () -> Unit,
    onAddChore: () -> Unit,
    onOpenGroceries: () -> Unit,
    onAddEvent: () -> Unit,
    setupSteps: List<StepState> = emptyList(),
    onSetupStep: (FirstStep) -> Unit = {},
    onHideSetup: () -> Unit = {},
    onDone: (Chore) -> Unit = {},
    onOpenAgenda: () -> Unit = {},
    onOpenWeek: () -> Unit = {},
    onTake: (Chore) -> Unit = {},
) {
    var showWeather by rememberSaveable { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }
    val timeline = state.timeline
    val date = remember(state.date) {
        state.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")).replaceFirstChar { it.uppercase() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // The little house with the real weather, first.
            item(key = "weather") { HomeWeatherCard(state.weather, onClick = { showWeather = true }) }

            if (setupSteps.isNotEmpty()) {
                item(key = "setup") { GettingStartedCard(setupSteps, onSetupStep, onHideSetup) }
            }

            if (timeline != null) {
                // The day, with what is urgent inside it (chores and essentials together); the counts of chores and
                // groceries are on the tabs below, so they are not repeated here.
                item(key = "day") {
                    HeroCard(
                        title = stringResource(R.string.home_today),
                        kicker = date,
                        line = summaryLine(timeline),
                    ) {
                        if (timeline.urgent.isNotEmpty() || state.urgentGroceries.isNotEmpty()) {
                            UrgentList(timeline.urgent, state.urgentGroceries, onOpenChores, onOpenGroceries)
                        }
                    }
                }
                // What this person took, and a late room nobody is on (to take with one tap).
                if (state.yours.isNotEmpty() || state.nudge != null) {
                    item(key = "yours-title") { SectionLabel(stringResource(R.string.home_yours)) }
                    item(key = "yours") { YoursCard(state.yours, state.nudge, onClick = onOpenChores, onDone = onDone, onTake = onTake) }
                }
                // The day's title, with the way to the other sub-tabs right where people look for "what's on".
            item(key = "timeline-title") {
                // Lined up on the text, so the links sit on the same line as the title.
                Row(Modifier.fillMaxWidth()) {
                    SectionLabel(stringResource(R.string.home_timeline), Modifier.weight(1f).alignByBaseline())
                    TextButton(onClick = onOpenAgenda, modifier = Modifier.alignByBaseline()) { Text(stringResource(R.string.home_see_agenda)) }
                    TextButton(onClick = onOpenWeek, modifier = Modifier.alignByBaseline()) { Text(stringResource(R.string.home_see_week)) }
                }
            }
                item(key = "timeline") {
                    if (timeline.isEmpty) {
                        EmptyState(title = stringResource(R.string.home_nothing_title), body = stringResource(R.string.home_nothing_body))
                    } else {
                        TimelineCard(timeline, state.weather.units)
                    }
                }
            }
        }
        // Add, where it is on every tab: the three things added every day.
        Box(Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            AddButton(stringResource(R.string.home_add), { addMenu = true })
            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.home_add_chore)) }, onClick = { addMenu = false; onAddChore() })
                DropdownMenuItem(text = { Text(stringResource(R.string.home_add_grocery)) }, onClick = { addMenu = false; onOpenGroceries() })
                DropdownMenuItem(text = { Text(stringResource(R.string.home_add_event)) }, onClick = { addMenu = false; onAddEvent() })
            }
        }
    }

    if (showWeather) HomeWeatherDialog(state.weather, onDismiss = { showWeather = false })
}

private fun notificationsAllowed(context: android.content.Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

/** The setup list for a new family: each step ticks by itself when done; "Hide" removes the card for good. */
@Composable
private fun GettingStartedCard(steps: List<StepState>, onStep: (FirstStep) -> Unit, onHide: () -> Unit) {
    NosCard(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.gs_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.gs_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        steps.forEach { (step, done) ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (done) {
                    ItemIcon(CoreUiR.drawable.ic_check_circle, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                } else {
                    Box(Modifier.size(22.dp).border(2.dp, MaterialTheme.colorScheme.outline, CircleShape))
                }
                Text(
                    stringResource(step.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                if (!done) NosButton(stringResource(step.action), { onStep(step) }, style = NosButtonStyle.Tonal)
            }
        }
        NosButton(stringResource(R.string.gs_hide), onHide, style = NosButtonStyle.Text)
    }
}

private val FirstStep.label: Int
    get() = when (this) {
        FirstStep.SAVE_HOME -> R.string.gs_save_home
        FirstStep.SHARE_LOCATION -> R.string.gs_share_location
        FirstStep.ALLOW_NOTIFICATIONS -> R.string.gs_notifications
        FirstStep.PLAN_TRIP -> R.string.gs_plan_trip
    }

private val FirstStep.action: Int
    get() = when (this) {
        FirstStep.SAVE_HOME, FirstStep.SHARE_LOCATION -> R.string.gs_open_map
        FirstStep.ALLOW_NOTIFICATIONS -> R.string.gs_allow
        FirstStep.PLAN_TRIP -> R.string.gs_plan
    }

/** Everything this person took, the house's chores and the tasks of the rooms together; a room task names its room. Tap opens Chores. */
@Composable
private fun YoursCard(tasks: List<YourTask>, nudge: RoomNudge?, onClick: () -> Unit, onDone: (Chore) -> Unit, onTake: (Chore) -> Unit) {
    NosCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        tasks.forEachIndexed { index, task ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ItemIcon(task.chore.template.icon, Modifier.size(20.dp), tint = if (task.chore.urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                Column(Modifier.weight(1f)) {
                    Text(choreTitle(task.chore.title), style = MaterialTheme.typography.bodyLarge, maxLines = 2)
                    task.room?.let { room ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ItemIcon(CoreUiR.drawable.ic_tab_rooms, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(room.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                }
                // Finished right here, as on the Chores tab (a kid's goes to a parent); Undo follows.
                NosButton(stringResource(R.string.home_done), { onDone(task.chore) }, style = NosButtonStyle.Tonal)
            }
        }
        // A late room that nobody is on: "Bathroom: Clean the toilet, 9 days overdue". Take it from here.
        nudge?.let {
            if (tasks.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ItemIcon(CoreUiR.drawable.ic_tab_rooms, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                Text(
                    pluralStringResource(R.plurals.home_nudge, it.daysLate, it.room.name, choreTitle(it.task.title), it.daysLate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                NosButton(stringResource(R.string.home_take), { onTake(it.task) }, style = NosButtonStyle.Tonal)
            }
        }
    }
}

/**
 * Inside the day card: the urgent chores and the essentials that ran out, in one list, red so they aren't missed.
 * A chore row opens Chores, a missing thing opens the grocery list.
 */
@Composable
private fun UrgentList(chores: List<Chore>, groceries: List<String>, onOpenChores: () -> Unit, onOpenGroceries: () -> Unit) {
    val rows = chores.map { Triple(R.string.home_tag_urgent, choreTitle(it.title), onOpenChores) } +
        groceries.map { Triple(R.string.home_tag_missing, groceryName(it), onOpenGroceries) }
    val shown = rows.take(MAX_URGENT_SHOWN)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        shown.forEachIndexed { index, (tag, title, open) ->
            if (index > 0) HorizontalDivider(color = UrgentRed.copy(alpha = 0.15f))
            Row(
                Modifier.fillMaxWidth().clickable(onClick = open).padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(tag),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.clip(MaterialTheme.shapes.small).background(UrgentRed).padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Text(title, style = MaterialTheme.typography.bodyMedium, color = UrgentRed, maxLines = 1, modifier = Modifier.weight(1f))
                Text("›", style = MaterialTheme.typography.bodyLarge, color = UrgentRed)
            }
        }
        if (rows.size > shown.size) {
            Text(
                stringResource(R.string.home_urgent_more, rows.size - shown.size),
                style = MaterialTheme.typography.bodySmall,
                color = UrgentRed,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

/** The day card is the same yellow in light and dark, so its red is fixed too (the theme's dark-mode red is pale pink). */
private val UrgentRed = Color(0xFF8C1D18)

private const val MAX_URGENT_SHOWN = 3

/** The day in one line: its events and the room tasks this person took (chores and groceries are counted on their tabs). */
@Composable
private fun summaryLine(timeline: DayTimeline): String = listOfNotNull(
    pluralStringResource(R.plurals.home_events, timeline.eventCount, timeline.eventCount).takeIf { timeline.eventCount > 0 },
    // Only the room tasks this person took; free ones live inside Rooms.
    pluralStringResource(R.plurals.home_rooms, timeline.roomTasks, timeline.roomTasks).takeIf { timeline.roomTasks > 0 },
).joinToString(" · ").ifEmpty { stringResource(R.string.home_day_free) }

/** All-day things first, then the events and trips in the order of the day. */
@Composable
private fun TimelineCard(timeline: DayTimeline, units: WeatherUnits) {
    val context = LocalContext.current
    val time = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    NosCard(Modifier.fillMaxWidth()) {
        var first = true
        timeline.allDay.forEach { title ->
            if (!first) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
            first = false
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.home_all_day), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        timeline.entries.forEach { entry ->
            if (!first) HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)
            first = false
            when (entry) {
                is EventEntry -> {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(entry.time.format(time), entry.place).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is TripEntry -> {
                    Text(
                        "${entry.moment.entry.title}${if (entry.who.isNotEmpty()) " · ${entry.who}" else ""}",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    val advice = entry.moment.advice.describe(context, units).ifEmpty { stringResource(R.string.weather_all_good) }
                    Text(
                        "${entry.time.format(time)} · $advice",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (entry.moment.advice.isQuiet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
