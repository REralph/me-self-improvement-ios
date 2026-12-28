package com.example.a2.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.a2.data.CustomHabit
import com.example.a2.ui.theme.DevId
import com.example.a2.vitality.BREAK_CHOICES
import com.example.a2.vitality.ScoredHabit
import com.example.a2.vitality.breakDaysOf
import com.example.a2.vitality.breakLeft
import com.example.a2.vitality.breakTag
import com.example.a2.vitality.canBreak
import com.example.a2.vitality.VitalityRepository
import com.example.a2.vitality.facts
import com.example.a2.vitality.habitNeonOverride
import com.example.a2.vitality.habitPoints
import com.example.a2.vitality.habitPointsOn
import java.time.LocalDate

/**
 * Whether the Record shows a habit as recorded on the [selected] day. The cloud follows the days the Calendar counts (2026-12-25): they are worked out rather than saved, so a new day is lit before anything is
 * recorded and a minus or 0 record puts it out. [counted] holds them for it; only a day still to come goes by what was saved, as every other habit does.
 */
internal fun recordLit(streak: Boolean, habitId: Long, selected: LocalDate, today: LocalDate, counted: Collection<LocalDate>, logged: Set<Long>): Boolean =
    if (streak && !selected.isAfter(today)) selected in counted else habitId in logged

/**
 * The Record (DevId 0.35; 2026-12-13: the Journal drop-down and the Habits box in one, so no habit is shown twice): the habits as emoji — press one to record it on the day picked on the month, again to take that back
 * (the figure under it is what it is worth THAT day, bigger the more often it was done in the week before, a minus for a bad one) — and hold one for its figures (streak, last time, total), the line the Habits box
 * showed. The ✎ opens Habit Notes. Repeating things are only on the To do list now.
 */
@Composable
fun RecordDropdown(
    today: LocalDate,
    selected: LocalDate,
    open: Boolean,
    onToggle: () -> Unit,
    habits: List<CustomHabit>,
    loggedOnSelected: Set<Long>,
    recordedDates: Map<Long, List<LocalDate>>,
    lastLogged: Map<Long, LocalDate>,
    streaks: Map<Long, Int>,
    onHabit: (CustomHabit) -> Unit,
    onNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings by remember { VitalityRepository.getInstance(context) }.state.collectAsState()
    val facts = remember(habits) { habits.facts() }

    val habitViews = habits.map { habit ->
        val usual = if (habit.isStreakHabit) 0 else settings.habitPoints(facts.first { it.id == habit.id }, facts)
        val dates = recordedDates[habit.id].orEmpty()
        val breakable = !habit.isStreakHabit && canBreak(habit.name, usual)
        val pause = if (breakable) breakDaysOf(habit.id, habit.name, settings.breaks) else 0
        // What it is worth on the day picked: 0 when its break was kept.
        val points = if (habit.isStreakHabit) null else habitPointsOn(ScoredHabit(habit.id, "${habit.emoji} ${habit.name}", usual, pause), selected, dates)
        val figures = habitInformationLine(
            habit = habit,
            streakDays = streaks[habit.id] ?: 0,
            lastDate = lastLogged[habit.id],
            recordedDates = recordedDates[habit.id].orEmpty(),
            today = today,
            // The rotation's limits (set in the Vitality card's ⚙): a habit of the rotation says where it is in it on its line.
            rotationLimits = settings.rotationLimits,
        )
        JournalHabitView(
            habit.id, habit.emoji, Color(habit.colorArgb),
            recordLit(habit.isStreakHabit, habit.id, selected, today, dates, loggedOnSelected),
            points, figures = figures, glow = habitNeonOverride(habit.name)?.let { Color(it) },
            breakMark = if (breakable) breakTag(pause, breakLeft(today, dates, pause)) else null, breakDays = pause,
        )
    }

    DevId("0.35", "Record")
    RecordSection(
        open = open,
        onToggle = onToggle,
        habits = habitViews,
        onHabit = { id -> habits.firstOrNull { it.id == id }?.let(onHabit) },
        onNotes = onNotes,
        modifier = modifier,
        breakChoices = BREAK_CHOICES,
        onBreak = { id, days ->
            VitalityRepository.getInstance(context).setBreak(id, days)
        },
    )
}
