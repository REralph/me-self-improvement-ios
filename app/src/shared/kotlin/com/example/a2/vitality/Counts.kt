package com.example.a2.vitality

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

// The counts box at the top of the Vitality card (2026-12-22; the Habits lines and the rotation panel that stood there were taken off on 12-09, and the user asked for the counts back). One row a habit, told apart
// by its emoji alone (2026-12-24: no names — "it's kind of a giveaway"): how long since it was last done (for the streak habit, how many days in a row) and, for a habit of the month rotation (Rotation.kt), how many
// days are left until it may be done again and which day that is. Plain functions, the same on the phone and the desktop apart from the package line (a test compares them). It names no habit itself.

/** A habit as the box reads it; [shown] is the phone's "show in Information", [showTotal] whether it is set to show its total, over the last [totalMonths] months (null: all time). */
data class CountHabit(val id: Long, val name: String, val emoji: String, val isStreak: Boolean = false, val shown: Boolean = true, val showTotal: Boolean = false, val totalMonths: Int? = null)

/** When a habit of the rotation may next be done: in [inDays] days; 0 = now, with [left] days of this month's limit still free. */
data class CountAgain(val inDays: Int, val left: Int = 0)

/**
 * One row of the box: [streakDays] for the streak habit, else [daysSince] it was last done (null = never), which was on [lastDate]. [again] only for the rotation's habits (with [limit] its month's allowance) and the
 * habits with a break ([onBreak]), and [nextDate] the first day it may be done (today when that is now). [total] is the days recorded in the last [totalDays] days (null: all time), only for a habit set to show a total. [name] is never drawn.
 */
data class CountRow(
    val emoji: String,
    val name: String,
    val streakDays: Int? = null,
    val daysSince: Int? = null,
    val again: CountAgain? = null,
    val lastDate: LocalDate? = null,
    val nextDate: LocalDate? = null,
    val limit: Int = 0,
    val total: Int? = null,
    val totalDays: Int? = null,
    val onBreak: Boolean = false,
)

/** A habit with a word starting with one of these is the gym: a workout saved in the Gym counts as doing it. */
private val GYM_WORDS = listOf("gym", "workout")

/**
 * When [kind] may next be done: now while this is its month and some of the limit is left, else from the first day of its next month. [done] is the habit's recorded days.
 */
fun countAgain(
    kind: RotationKind,
    today: LocalDate,
    done: Collection<LocalDate>,
    limits: Map<String, Int> = emptyMap(),
    cycle: List<RotationKind> = ROTATION_CYCLE,
    anchor: YearMonth = ROTATION_ANCHOR,
): CountAgain? {
    val month = YearMonth.from(today)
    if (rotationKindFor(month, cycle, anchor)?.id == kind.id) {
        val left = limitOf(kind, limits) - done.filter { YearMonth.from(it) == month && !it.isAfter(today) }.toSet().size
        if (left > 0) return CountAgain(0, left)
    }
    val next = (1..cycle.size).map { month.plusMonths(it.toLong()) }.firstOrNull { rotationKindFor(it, cycle, anchor)?.id == kind.id } ?: return null
    return CountAgain(ChronoUnit.DAYS.between(today, next.atDay(1)).toInt())
}

/**
 * The box's rows, in the order of [habits]: the streak habit's run ([streakDays]), then each other shown habit that has been done at least once or belongs to the rotation. [recorded] is each habit's recorded days;
 * [workouts] the days a workout was saved, which count for the gym habit (with no gym habit, they make a row of their own). A habit with a break ([breaks], by id, else its usual one) says when that is over, in
 * place of the month rotation.
 */
fun countRows(
    today: LocalDate,
    habits: List<CountHabit>,
    recorded: Map<Long, Collection<LocalDate>>,
    streakDays: Int,
    workouts: Collection<LocalDate> = emptyList(),
    limits: Map<String, Int> = emptyMap(),
    cycle: List<RotationKind> = ROTATION_CYCLE,
    anchor: YearMonth = ROTATION_ANCHOR,
    breaks: Map<Long, Int> = emptyMap(),
): List<CountRow> {
    val trained = workouts.filter { !it.isAfter(today) }
    fun since(day: LocalDate): Int = ChronoUnit.DAYS.between(day, today).toInt()
    var gym = false
    val rows = habits.mapNotNull { habit ->
        val mine = recorded[habit.id].orEmpty().filterTo(HashSet()) { !it.isAfter(today) }
        val from = habit.totalMonths?.let { today.minusMonths(it.toLong()) }
        fun total(days: Set<LocalDate>): Int? = if (!habit.showTotal) null else days.count { from == null || it.isAfter(from) }
        val span = from?.takeIf { habit.showTotal }?.let { ChronoUnit.DAYS.between(it, today).toInt() }
        if (habit.isStreak) return@mapNotNull CountRow(habit.emoji, habit.name, streakDays = streakDays, total = total(mine), totalDays = span)
        val isGym = habitMatches(habit.name, GYM_WORDS)
        if (isGym) gym = true
        if (!habit.shown) return@mapNotNull null
        val done: Set<LocalDate> = if (isGym) mine + trained else mine
        val last = done.maxOrNull()
        val kind = cycle.firstOrNull { !it.isRest && it.matches(habit.name) }
        val pause = breakDaysOf(habit.id, habit.name, breaks)
        if (last == null && kind == null && pause == 0) return@mapNotNull null
        val again = if (pause > 0) CountAgain(breakLeft(today, done, pause)) else kind?.let { countAgain(it, today, mine, limits, cycle, anchor) }
        CountRow(
            habit.emoji, habit.name, daysSince = last?.let(::since), again = again, lastDate = last, nextDate = again?.let { today.plusDays(it.inDays.toLong()) },
            limit = if (pause > 0) 0 else kind?.let { limitOf(it, limits) } ?: 0, total = total(done), totalDays = span, onBreak = pause > 0,
        )
    }
    val spare = if (gym) null else trained.maxOrNull()
    return if (spare == null) rows else rows + CountRow("🏋️", "Gym", daysSince = since(spare), lastDate = spare)
}

private val COUNT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.UK)
private val COUNT_DAY_AND_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK)
private val COUNT_WEEKDAY = DateTimeFormatter.ofPattern("EEEE", Locale.UK)

/** From this many days ago a date is written with its year. */
private const val COUNT_YEAR_AFTER = 300

/** SINCE: "3 days" in a row for the streak habit; "today", "yesterday", "151 days" or "never" for the others. */
fun CountRow.sinceText(): String = when {
    streakDays != null -> if (streakDays == 1) "1 day" else "$streakDays days"
    daysSince == null -> "never"
    daysSince == 0 -> "today"
    daysSince == 1 -> "yesterday"
    else -> "$daysSince days"
}

/** Under it: "in a row" for the streak habit, else the day it was last done. */
fun CountRow.sinceNote(): String = when {
    streakDays != null -> "in a row"
    lastDate == null -> ""
    else -> lastDate.format(if ((daysSince ?: 0) >= COUNT_YEAR_AFTER) COUNT_DAY_AND_YEAR else COUNT_DAY)
}

/** DAYS LEFT before it may be done again: "0" when that is now; empty outside the rotation. */
fun CountRow.leftText(): String = again?.inDays?.toString() ?: ""

/** NEXT: "Now", else the day it may next be done ("1 Feb"); empty outside the rotation. */
fun CountRow.nextText(): String = when {
    again == null -> ""
    again.inDays == 0 -> "Now"
    else -> nextDate?.format(COUNT_DAY) ?: ""
}

/** Under it: how many of this month's days are still free ("2 of 4 left"), "break done", or the weekday it opens. */
fun CountRow.nextNote(): String = when {
    again == null -> ""
    again.inDays == 0 -> if (onBreak) "break done" else "${again.left} of $limit left"
    else -> nextDate?.format(COUNT_WEEKDAY) ?: ""
}

/** The total of a habit set to show one: "42 in the last 92 days" or "12 in all"; empty otherwise. */
fun CountRow.totalText(): String = when {
    total == null -> ""
    totalDays == null -> "$total in all"
    else -> "$total in the last $totalDays days"
}
