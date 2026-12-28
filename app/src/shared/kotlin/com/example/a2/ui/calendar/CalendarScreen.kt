package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.a2.data.CalendarEvent
import com.example.a2.data.CustomHabit
import com.example.a2.data.RecurringTask
import com.example.a2.data.WorkSchedule
import com.example.a2.ui.menu.AppMenuDrawerContent
import com.example.a2.ui.menu.MENU_PANEL_SHARE
import com.example.a2.ui.menu.SidePanel
import com.example.a2.ui.vitality.LocalVitalityRef
import com.example.a2.ui.theme.DayLightState
import com.example.a2.ui.theme.DevId
import com.example.a2.ui.theme.NeonDivider
import com.example.a2.ui.theme.lightDayOf
import com.example.a2.ui.theme.refId
import com.example.a2.vitality.CellPoints
import com.example.a2.vitality.cellPoints
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.a2.data.LAST_NIGHT_STRENGTH
import com.example.a2.data.countdownTarget
import com.example.a2.data.lastNightOf
import com.example.a2.data.pickHasPassed

private sealed class EventDialogTarget {
    data object Hidden : EventDialogTarget()
    data object Creating : EventDialogTarget()
    data class Editing(val event: CalendarEvent) : EventDialogTarget()
}

private sealed class TaskDialogTarget {
    data object Hidden : TaskDialogTarget()
    data object Creating : TaskDialogTarget()
    data class Editing(val task: RecurringTask) : TaskDialogTarget()
}

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = viewModel(),
    openLogHabitSignal: Int = 0,
    onNavigateToManageHabits: () -> Unit = {},
    onNavigateToHabitNotes: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    startPage: Int = 0,
) {
    val displayedMonth by viewModel.displayedMonth.collectAsState()
    val today by viewModel.today.collectAsState()
    // The day the Supplements and the Skin care are on (2026-11-28): it begins at midnight since 2026-12-21 (it was 03:00 before, so a late night stayed on the evening before).
    val careToday by viewModel.careToday.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val habitsInView by viewModel.habitsInView.collectAsState()
    val selectedDateHabits by viewModel.selectedDateHabits.collectAsState()
    val lastLoggedPerHabit by viewModel.lastLoggedPerHabit.collectAsState()
    val recordedDatesPerHabit by viewModel.recordedDatesPerHabit.collectAsState()
    val habitStreaks by viewModel.habitStreaks.collectAsState()
    val customHabits by viewModel.customHabits.collectAsState()
    val upcomingItems by viewModel.upcomingItems.collectAsState()
    val recurringItems by viewModel.recurringItems.collectAsState()
    val upcomingHistoryEntries by viewModel.upcomingHistoryEntries.collectAsState()
    val dayEmojis by viewModel.dayEmojis.collectAsState()
    val extras by viewModel.extras.collectAsState()
    val informationSettings by viewModel.informationSettings.collectAsState()
    val workSchedule by viewModel.workSchedule.collectAsState()
    // The Vitality record (2026-11-30), worked out once here: the Vitality card reads its score from it, and each day's cell on the month grid shows the points that day banked and fell short of.
    val vitalityRecord = rememberVitalityRecord(today, workSchedule, customHabits, recordedDatesPerHabit, upcomingItems, upcomingHistoryEntries)
    val dayPoints = remember(vitalityRecord) { vitalityRecord.associate { it.date to it.cellPoints() } }
    // Work times shared by Fourth Better: re-read whenever the Calendar comes back into view.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshWorkSchedule() }

    var linkNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(10_000)
            linkNowMillis = System.currentTimeMillis()
        }
    }
    // The day just left, from midnight to 6 a.m. (2026-12-07): its cell keeps a fainter white light while it still feels like today. Looked at with the same 10-second tick.
    val lastNight = remember(linkNowMillis, today) { lastNightOf(java.time.LocalDateTime.now()) }

    // The 👾 section drops down under the top row (and its calendar and time box under that): kept while the phone is turned or the app is put away for a moment.
    var dayOffOpen by rememberSaveable { mutableStateOf(false) }
    var dayOffPickerOpen by rememberSaveable { mutableStateOf(false) }
    // The 👾 countdown (2026-11-29): the day it goes to gets the 👾 on the month grid. The state is the page's own (the same ViewModel the section uses).
    val dayOffViewModel: DayOffCountdownViewModel = viewModel()
    val dayOffSettings by dayOffViewModel.settings.collectAsState()
    val dayOffSchedule by dayOffViewModel.schedule.collectAsState()
    // What the 👾 counts to now (looked at again every 10 seconds, like the phone link above): the moment and the day.
    val dayOffNow = remember(linkNowMillis) { java.time.ZonedDateTime.now() }
    // A date picked for the countdown whose moment has gone by is let go (2026-12-02): back to the next days off by itself, as on the desktop — so the section never sits at "That time has passed", with no hours and minutes.
    LaunchedEffect(dayOffSettings, dayOffNow) { if (pickHasPassed(dayOffSettings, dayOffNow)) dayOffViewModel.useAutomatic() }
    val dayOffMoment = remember(dayOffSettings, dayOffSchedule, dayOffNow) { countdownTarget(dayOffSettings, dayOffSchedule, dayOffNow) }
    // A date that has already gone has neither the 👾 nor its light (2026-12-01: the ring of that time stayed round the 30th long after it).
    val dayOffTarget: LocalDate? = if (dayOffOpen) dayOffMoment.moment.toLocalDate().takeUnless { it.isBefore(today) } else null
    var flashToday by remember { mutableStateOf(false) }
    // The white light of the month grid (ui/theme/DayLight.kt): on today while today is picked; pick another day and it flies to that day, which lights up with a white neon glow, while today keeps a little less of its own.
    // The day selected by itself (the care day) is no pick: the light stays on today (2026-12-21), so it is never brighter on the day just left, even if the care day lags (it did until 03:00 stopped being its start). A new day starts a new light, at rest.
    val lightDay = lightDayOf(selectedDate, today, careToday)
    val light = remember(today) { DayLightState() }
    var lightOn by remember(today) { mutableStateOf(lightDay) }
    LaunchedEffect(lightDay) {
        val from = lightOn
        lightOn = lightDay
        light.run(from, lightDay)
    }
    // Going to today brings its week into view as well as its month (MonthScroll.kt).
    var reveal by remember { mutableStateOf(DayReveal(careToday, 0)) }
    // The month grid scrolls (2026-11-28), a finger moving it smoothly through the months. Scrolling it by hand just changes the month named above it; the arrows, Today and the other things that name a month
    // ask it to scroll to that month's first week ([jump]). Today also has today's cell flash once the grid has got there.
    var jump by remember { mutableStateOf(MonthJump(displayedMonth, 0)) }
    var flashWhenThere by remember { mutableStateOf(false) }
    fun requestMonth(target: YearMonth, flash: Boolean = false) {
        viewModel.goToMonth(target)
        flashWhenThere = flash
        jump = MonthJump(target, jump.nonce + 1)
    }
    // The ⚙ of the Skin care and of the Supplements opens the same settings window, on the part for the one that was pressed.
    var cardSettingsTab by remember { mutableStateOf<CardSettingsTab?>(null) }
    var eventDialogTarget by remember { mutableStateOf<EventDialogTarget>(EventDialogTarget.Hidden) }
    var taskDialogTarget by remember { mutableStateOf<TaskDialogTarget>(TaskDialogTarget.Hidden) }
    // The pencil of the To do box: which repeating things keep reminding, and from how many days.
    var remindersOpen by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    // The part under the month (CalendarSquish.kt): its own scroll, and which of its two pages is showing (the sections, or Vitality to the side).
    val mainScrollState = rememberScrollState()
    val pager = rememberPagerState(initialPage = startPage, pageCount = { 2 })

    val drawerState = rememberDrawerState(DrawerValue.Closed)


    // The daily notification's "+" quick-add action landed here (see MainActivity/AppRoot) — jump straight to today with the Record open, so a habit can be recorded at once
    // (it used to open the Log Habit panel; the Record has taken that panel's place).
    LaunchedEffect(openLogHabitSignal) {
        if (openLogHabitSignal > 0) {
            viewModel.selectDate(careToday)
            requestMonth(YearMonth.from(today))
            if (!informationSettings.journalExpanded) viewModel.toggleJournalExpanded()
            pager.scrollToPage(0) // the Record is on the first page
        }
    }

    // The grid goes to the day the 👾 counts to when it changes (Automatic, a date picked in the section, the section opening), so it is plain where it is. The first look (the page coming back with the
    // section already down, after the phone was turned) leaves the grid on the month it was on, like the desktop's.
    var dayOffSeen by remember { mutableStateOf(false) }
    // The 👾 flies from its button in the top row to the day (DayOffFlight.kt) each time the day changes after that first look; closing the section calls it back.
    val dayOffFlight = remember { DayOffFlightState() }
    LaunchedEffect(dayOffTarget) {
        if (dayOffSeen) dayOffTarget?.let { requestMonth(YearMonth.from(it)) }
        if (dayOffTarget == null) dayOffFlight.stop() else if (dayOffSeen) dayOffFlight.launch()
        dayOffSeen = true
    }

    LaunchedEffect(flashToday) {
        if (flashToday) {
            delay(900)
            flashToday = false
        }
    }

    // The page and, over it, the 👾 on its way from the top row to the day (nothing in the overlay takes a touch).
    CompositionLocalProvider(LocalDayOffFlight provides dayOffFlight) {
        Box(modifier = Modifier.fillMaxSize()) {
            // The menu opens with its ☰ button only: a sideways swipe no longer pulls it out (2026-11-26) — a finger on the month grid scrolls the weeks (up or down) instead. Once it is out, a swipe to the left,
            // a press on the page beside it or Back puts it away (2026-12-16).
            SidePanel(
                state = drawerState,
                share = MENU_PANEL_SHARE,
                panel = { width ->
                    AppMenuDrawerContent(
                        drawerState = drawerState,
                        width = width,
                        onOpen = { open ->
                            coroutineScope.launch { drawerState.close() }
                            open()
                        },
                        onManageHabits = onNavigateToManageHabits,
                        onTasks = onNavigateToTasks,
                        onHistory = onNavigateToHistory,
                    )
                },
            ) {
                // contentWindowInsets = 0: the outer Scaffold in Navigation.kt already applies the
                // status-bar/safe-area inset via innerPadding, so applying it again here would double it.
                Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
                    BoxWithConstraints(modifier = Modifier.padding(padding).fillMaxSize()) {
                        // Split in two (2026-12-13): the top row and the month stay put and the sections scroll on their own under them; a short screen scrolls all of it as one.
                        val split = maxHeight >= SPLIT_MIN_HEIGHT_DP.dp
                        // The days-off section gets its own scroll when it would push the month off the screen.
                        val dayOffMax = (maxHeight - (CALENDAR_HEADER_HEIGHT_DP + MONTH_LABEL_HALF_DP + SMALL_MONTH_ROW_DP * GRID_VISIBLE_ROWS + 76).dp).coerceAtLeast(150.dp)
                        CompositionLocalProvider(LocalSectionRef provides { id -> Modifier.refId(id) }, LocalVitalityRef provides { id -> Modifier.refId(id) }) {
                            SplitCalendarPage(
                                scroll = mainScrollState,
                                split = split,
                                pager = pager,
                                month = {
                                    DevId("0.1", "Main Calendar")
                                    // The one top row: menu, today's date and the time in white neon (press it for today), the jelly phone (glowing while the phone is connected to the PC) and the 👾, which drops the
                                    // days-off section (0.28) down under this row, pushing the month below it down.
                                    CalendarTopBar(
                                        month = displayedMonth,
                                        today = today,
                                        // The date on the row is the day picked.
                                        selected = selectedDate,
                                        // The 👾 beside the phone (0.1.12): shows and hides the countdown section under this row.
                                        dayOffOpen = dayOffOpen,
                                        onDayOff = {
                                            dayOffOpen = !dayOffOpen
                                            if (!dayOffOpen) dayOffPickerOpen = false
                                        },
                                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                                        // Today (press the date): the day everything shows becomes today, the sections go back to their top (on the first page), the month scrolls to this month,
                                        // and today's cell flashes.
                                        onToday = {
                                            viewModel.selectDate(careToday)
                                            reveal = DayReveal(careToday, reveal.nonce + 1)
                                            coroutineScope.launch {
                                                if (pager.currentPage == 0) mainScrollState.animateScrollTo(0)
                                                requestMonth(YearMonth.from(today), flash = true)
                                            }
                                        },
                                    )
                                    Box(modifier = if (split) Modifier.heightIn(max = dayOffMax).verticalScroll(rememberScrollState()) else Modifier) {
                                        DayOffPanelHost(open = dayOffOpen, pickerOpen = dayOffPickerOpen, onTogglePicker = { dayOffPickerOpen = !dayOffPickerOpen })
                                    }
                                    CalendarWeekdayRow()
                                    // The month grid is one scrolling list of weeks (see MonthScroll.kt): a finger moves it smoothly through the months, a little at a time, with the end of one month and the start of
                                    // the next on show together and a line of white neon, with the new month's name in it, where a month begins. It is six low weeks tall, always (SMALL_MONTH_ROW_DP).
                                    val rowHeight = SMALL_MONTH_ROW_DP.dp
                                    ScrollingWeeks(
                                        today = today,
                                        month = displayedMonth,
                                        jump = jump,
                                        reveal = reveal,
                                        light = light,
                                        rowHeight = rowHeight,
                                        onMonthShown = viewModel::goToMonth,
                                        onJumpDone = {
                                            if (flashWhenThere) {
                                                flashWhenThere = false
                                                flashToday = true
                                            }
                                        },
                                    ) { monday, rowModifier ->
                                        WeekRow(
                                            monday = monday,
                                            modifier = rowModifier,
                                            today = today,
                                            lastNight = lastNight,
                                            selectedDate = selectedDate,
                                            lightDay = lightDay,
                                            light = light,
                                            customHabits = customHabits,
                                            habitsInView = habitsInView,
                                            workSchedule = workSchedule,
                                            dayEmojis = dayEmojis,
                                            dayPoints = dayPoints,
                                            flashToday = flashToday,
                                            dayOffTarget = dayOffTarget,
                                            // Pressing a day only picks it: the date on the top row and the sections under the month show that day.
                                            onDayClick = viewModel::selectDate,
                                            cellHeight = rowHeight - 3.dp,
                                            lineMargin = SMALL_MONTH_LINE_MARGIN_DP.dp,
                                        )
                                    }
                                },
                                // The white line between the month and the sections: it stays put while they scroll under it.
                                line = { NeonDivider() },
                                // Swipe the part under the month to the left for Vitality (2026-12-14): the Vitality card (0.33), the desktop's — how the last week of vitamins, skin care
                                // and upkeep went, what is needed, the bonus things and where I'm low.
                                beside = {
                                    VitalityCard(
                                        today = today,
                                        selected = selectedDate,
                                        habits = customHabits,
                                        upcoming = upcomingItems,
                                        record = vitalityRecord,
                                        recordedDates = recordedDatesPerHabit,
                                        streakDays = customHabits.firstOrNull { it.isStreakHabit }?.let { habitStreaks[it.id] } ?: 0,
                                        onPick = { date ->
                                            requestMonth(YearMonth.from(date))
                                            viewModel.selectDate(date)
                                        },
                                    )
                                    Spacer(Modifier.height(24.dp))
                                },
                            ) {
                                // Under the month, one stack with no gaps (a line of white neon between sections), in this order since 2026-12-13: To do, Record, Skin care, Supplements.
                                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_DP.dp, vertical = SECTION_PAD_DP.dp)) {
                                    UpcomingSection(
                                        items = upcomingItems,
                                        today = today,
                                        expanded = informationSettings.upcomingExpanded,
                                        onToggleExpanded = viewModel::toggleUpcomingExpanded,
                                        onAddEvent = { eventDialogTarget = EventDialogTarget.Creating },
                                        onAddTask = { taskDialogTarget = TaskDialogTarget.Creating },
                                        onItemClick = { item ->
                                            when (item) {
                                                is UpcomingItem.TaskItem -> taskDialogTarget = TaskDialogTarget.Editing(item.task)
                                                is UpcomingItem.EventItem -> eventDialogTarget = EventDialogTarget.Editing(item.event)
                                            }
                                        },
                                        // A tick says it was done on the day selected above (today if that day is still to come).
                                        onComplete = { item -> viewModel.completeUpcomingItem(item, completionDay(selectedDate, today)) },
                                        extras = extras,
                                        doneDay = completionDay(selectedDate, today),
                                        onEditReminders = { remindersOpen = true },
                                    )
                                }
                                NeonDivider()
                                // The Record (2026-12-13: the Journal and the Habits box in one): press to record on the day picked, hold for the figures.
                                RecordDropdown(
                                    today = today,
                                    selected = selectedDate,
                                    open = informationSettings.journalExpanded,
                                    onToggle = viewModel::toggleJournalExpanded,
                                    habits = customHabits,
                                    loggedOnSelected = selectedDateHabits,
                                    recordedDates = recordedDatesPerHabit,
                                    lastLogged = lastLoggedPerHabit,
                                    streaks = habitStreaks,
                                    onHabit = { habit -> viewModel.toggleHabitExclusive(selectedDate, habit, selectedDateHabits) },
                                    onNotes = onNavigateToHabitNotes,
                                )
                                NeonDivider()
                                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_DP.dp, vertical = SECTION_PAD_DP.dp)) {
                                    SkinCareHalf(today = careToday, selected = selectedDate, workSchedule = workSchedule, onSettings = { cardSettingsTab = CardSettingsTab.SKIN_CARE })
                                }
                                NeonDivider()
                                SupplementsDropdown(
                                    today = careToday,
                                    selected = selectedDate,
                                    open = informationSettings.supplementsExpanded,
                                    onToggle = viewModel::toggleSupplementsExpanded,
                                    onSettings = { cardSettingsTab = CardSettingsTab.SUPPLEMENTS },
                                    onAdd = { cardSettingsTab = CardSettingsTab.SUPPLEMENTS },
                                )
                                NeonDivider()
                                Spacer(Modifier.height(24.dp))
                            }
                        }
                    }
                }
            }
            DayOffFlight(dayOffFlight, glow = DayOffPurple, ref = Modifier.refId("0.1.11"))
        }
    }

    if (remindersOpen) {
        TodoRemindersDialog(
            items = recurringItems,
            extras = extras,
            onSetDays = { item, days ->
                when (item) {
                    is UpcomingItem.TaskItem -> viewModel.saveTask(item.task.copy(showDaysBefore = days))
                    is UpcomingItem.EventItem -> viewModel.saveEvent(item.event.copy(showDaysBefore = days))
                }
            },
            onDismiss = { remindersOpen = false },
        )
    }

    when (val target = eventDialogTarget) {
        is EventDialogTarget.Creating -> {
            EventDialog(
                initialEvent = null,
                defaultDate = selectedDate,
                onDismiss = { eventDialogTarget = EventDialogTarget.Hidden },
                onSave = { event ->
                    viewModel.saveEvent(event)
                    eventDialogTarget = EventDialogTarget.Hidden
                },
                onDelete = null,
            )
        }
        is EventDialogTarget.Editing -> {
            EventDialog(
                initialEvent = target.event,
                defaultDate = LocalDate.ofEpochDay(target.event.dateEpochDay),
                onDismiss = { eventDialogTarget = EventDialogTarget.Hidden },
                onSave = { event ->
                    viewModel.saveEvent(event)
                    eventDialogTarget = EventDialogTarget.Hidden
                },
                onDelete = {
                    viewModel.deleteEvent(target.event)
                    eventDialogTarget = EventDialogTarget.Hidden
                },
                onMarkDone = { day ->
                    viewModel.completeUpcomingItem(UpcomingItem.EventItem(target.event), day)
                    eventDialogTarget = EventDialogTarget.Hidden
                },
            )
        }
        EventDialogTarget.Hidden -> Unit
    }

    when (val target = taskDialogTarget) {
        is TaskDialogTarget.Creating -> {
            TaskDialog(
                initialTask = null,
                onDismiss = { taskDialogTarget = TaskDialogTarget.Hidden },
                onSave = { task ->
                    viewModel.saveTask(task)
                    taskDialogTarget = TaskDialogTarget.Hidden
                },
                onDelete = null,
            )
        }
        is TaskDialogTarget.Editing -> {
            TaskDialog(
                initialTask = target.task,
                onDismiss = { taskDialogTarget = TaskDialogTarget.Hidden },
                onSave = { task ->
                    viewModel.saveTask(task)
                    taskDialogTarget = TaskDialogTarget.Hidden
                },
                onDelete = {
                    viewModel.deleteTask(target.task)
                    taskDialogTarget = TaskDialogTarget.Hidden
                },
                onMarkDone = { day ->
                    viewModel.completeUpcomingItem(UpcomingItem.TaskItem(target.task), day)
                    taskDialogTarget = TaskDialogTarget.Hidden
                },
            )
        }
        TaskDialogTarget.Hidden -> Unit
    }

    // The settings window of the Supplements and the Skin care (the ⚙ of either opens it on its own part).
    cardSettingsTab?.let { tab -> CardSettingsDialog(tab, onClose = { cardSettingsTab = null }) }
}

private val workTimeFmt = java.time.format.DateTimeFormatter.ofPattern("HH:mm")

/** What a day's cell shows about work: the first shift's times, or OFF on a day that has been read and
 * has no shift, or nothing at all. (The 👾 page's calendar shows the same.) */
internal fun WorkSchedule.cellFor(date: LocalDate): CellWork? {
    val shift = shiftOn(date)
    return when {
        shift != null -> CellWork(start = shift.start.format(workTimeFmt), end = shift.end.format(workTimeFmt))
        isOff(date) -> CellWork(off = true)
        else -> null
    }
}

/**
 * One week of the month grid, Monday to Sunday: seven day cells ([modifier] is what the scrolling list sizes the row with). Every day is a real day of its own month, with its own habits, work times and emoji — the white
 * neon line says where a month begins, so nothing is left blank or dimmed (the weeks at the edges of a month hold days of the month beside it). The week with the selected day is drawn above the others, so the selected
 * day's box and the light round it are never covered by the row under it.
 */
@Composable
private fun WeekRow(
    monday: LocalDate,
    modifier: Modifier,
    today: LocalDate,
    lastNight: LocalDate?,
    selectedDate: LocalDate,
    // The day the light counts as picked (DayLight.kt, lightDayOf): today while the day selected is only the one the cards follow by themselves.
    lightDay: LocalDate,
    light: DayLightState,
    customHabits: List<CustomHabit>,
    habitsInView: Map<LocalDate, Set<Long>>,
    workSchedule: WorkSchedule,
    dayEmojis: Map<LocalDate, List<DayEmoji>>,
    dayPoints: Map<LocalDate, CellPoints?>,
    flashToday: Boolean,
    dayOffTarget: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    cellHeight: Dp = CalendarCellHeight,
    lineMargin: Dp = MONTH_LINE_MARGIN_DP.dp,
) {
    val hasSelected = selectedDate.toEpochDay() - monday.toEpochDay() in 0..6
    Row(modifier = modifier.zIndex(if (hasSelected) 1f else 0f)) {
        repeat(7) { column ->
            val date = monday.plusDays(column.toLong())
            val isToday = date == today
            val activeHabitIds = habitsInView[date] ?: emptySet()
            // The light of the box by the light's own rules, and the fainter one the day just left keeps in the small hours (the stronger shows, and when it is the day just left's it trails off to the left).
            val ownLight = light.strengthOf(date, today, lightDay)
            val trail = if (date == lastNight) LAST_NIGHT_STRENGTH else 0f
            CalendarDayCell(
                day = date.dayOfMonth,
                isToday = isToday,
                // How much of the white light this box has (DayLight.kt): today's, the day picked's, and — from midnight to 6 a.m. — the day just left keeps a fainter one of its own that trails off to the left.
                light = maxOf(ownLight, trail),
                trailing = trail > ownLight,
                neon = light.neonOf(date, today, lightDay),
                // The Today button's flash (not on the day lit as picked: its light says where it is).
                flash = isToday && flashToday && date != lightDay,
                habitColors = customHabits
                    .filter { it.id in activeHabitIds && it.linkedToCalendar }
                    .map { Color(it.colorArgb) },
                work = workSchedule.cellFor(date),
                onClick = { onDayClick(date) },
                modifier = Modifier.weight(1f),
                emojis = dayEmojis[date].orEmpty(),
                dayOffMarker = date == dayOffTarget,
                // What the day banked and fell short of: at the top right, away from the 👾 in the bottom corner.
                points = dayPoints[date],
                monthLine = monthLineEdges(date),
                height = cellHeight,
                lineMargin = lineMargin,
            )
        }
    }
}
