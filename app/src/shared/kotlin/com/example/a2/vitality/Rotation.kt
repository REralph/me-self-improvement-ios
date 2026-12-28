package com.example.a2.vitality

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

// A rotation of months (2026-12-07): each month of a cycle is for one thing, with a limit on how many days of the month it may be done, and some months are for none of them. The Vitality card says where in the cycle
// this month is, the days used against the limit, anything done that is not this month's, and when each kind comes round again; the habits of the rotation say the same on their information line. What the kinds are is
// in PrivateHabits.kt; this file is only the mechanics, the same on the phone and the desktop apart from the package line (a test compares them).

/**
 * One kind of month: [word] as in "… month", the [emoji] and colour to show when there is no habit of that kind, how many days of the month it may be done ([defaultLimit]) and how a habit is recognised as it — a word
 * its name starts with ([habitWords]) or its whole name ([habitNames]). A kind with neither is a month off.
 */
data class RotationKind(
    val id: String,
    val word: String,
    val emoji: String,
    val colorArgb: Int,
    val defaultLimit: Int,
    val habitWords: List<String> = emptyList(),
    val habitNames: List<String> = emptyList(),
) {
    val isRest: Boolean get() = habitWords.isEmpty() && habitNames.isEmpty()

    fun matches(habitName: String): Boolean = habitMatches(habitName, habitWords, habitNames)
}

/** Whether a habit called [name] has a word that starts with one of [words], or is one of [names] (capitals do not matter). */
fun habitMatches(name: String, words: List<String>, names: List<String> = emptyList()): Boolean {
    val lower = name.trim().lowercase(Locale.ROOT)
    return lower in names || lower.split(Regex("[^a-z]+")).any { word -> words.any { word.startsWith(it) } }
}

/** A habit as the rotation reads it. */
data class RotationHabit(val id: Long, val name: String, val emoji: String, val colorArgb: Int, val isStreak: Boolean = false)

/** A habit the rotation needs that may not be there yet (the phone puts it in once); [keyword] is what no habit already there may start a word with. */
data class RotationSeed(val emoji: String, val name: String, val colorArgb: Int, val keyword: String)

/** What [month] is for, or null when there is no rotation. The cycle carries on forwards and backwards from [anchor]. */
fun rotationKindFor(month: YearMonth, cycle: List<RotationKind> = ROTATION_CYCLE, anchor: YearMonth = ROTATION_ANCHOR): RotationKind? =
    if (cycle.isEmpty()) null else cycle[ChronoUnit.MONTHS.between(anchor, month).toInt().mod(cycle.size)]

/** One month of the strip: which month, what it is for, and the emoji and colour to draw it with (the habit's own when there is one). */
data class RotationMonth(val month: YearMonth, val kind: RotationKind, val emoji: String, val colorArgb: Int)

/** Something of the rotation done this month that is not this month's: the habit, and on how many days. */
data class RotationStray(val emoji: String, val name: String, val days: Int)

/** How this month is going. */
enum class RotationVerdict { ON_PLAN, AT_LIMIT, OVER, OFF_PLAN }

/** How many months after this one the strip shows: enough to see every kind come round again. */
const val ROTATION_AHEAD = 6

/** Where the rotation is today. */
data class RotationBoard(
    val today: LocalDate,
    /** This month first, then the next [ROTATION_AHEAD]. */
    val months: List<RotationMonth>,
    /** The days of this month on which this month's thing was done (0 in a month off). */
    val used: Int,
    val limit: Int,
    val strays: List<RotationStray>,
    /** Whether there is a habit to record this month's thing with. */
    val hasHabit: Boolean,
) {
    val now: RotationMonth get() = months.first()

    val verdict: RotationVerdict
        get() = when {
            !now.kind.isRest && used > limit -> RotationVerdict.OVER
            strays.isNotEmpty() -> RotationVerdict.OFF_PLAN
            !now.kind.isRest && limit > 0 && used == limit -> RotationVerdict.AT_LIMIT
            else -> RotationVerdict.ON_PLAN
        }

    /** The days of the month still to come after today. */
    val daysLeft: Int get() = now.month.lengthOfMonth() - today.dayOfMonth

    /** The next month of each kind (this month's kind too), soonest first. */
    val next: List<RotationMonth> get() = months.drop(1).distinctBy { it.kind.id }
}

/**
 * Where the rotation is on [today]. [recorded] is each habit's recorded days (any order); [limits] changes a kind's usual limit (by its id). Null when there is no rotation, or when none of the [habits] is one of it (a
 * set of habits that has nothing to do with the rotation shows nothing).
 */
fun rotationBoard(
    today: LocalDate,
    habits: List<RotationHabit>,
    recorded: Map<Long, Collection<LocalDate>>,
    limits: Map<String, Int> = emptyMap(),
    cycle: List<RotationKind> = ROTATION_CYCLE,
    anchor: YearMonth = ROTATION_ANCHOR,
): RotationBoard? {
    val thisMonth = YearMonth.from(today)
    val kind = rotationKindFor(thisMonth, cycle, anchor) ?: return null
    if (cycle.none { !it.isRest && habitsFor(it, habits).isNotEmpty() }) return null
    val months = (0..ROTATION_AHEAD).map { ahead ->
        val month = thisMonth.plusMonths(ahead.toLong())
        val its = rotationKindFor(month, cycle, anchor) ?: kind
        val habit = habitsFor(its, habits).firstOrNull()
        RotationMonth(month, its, habit?.emoji ?: its.emoji, habit?.colorArgb ?: its.colorArgb)
    }
    val used = if (kind.isRest) 0 else daysDone(habitsFor(kind, habits), recorded, today).size
    val strays = cycle.distinctBy { it.id }.filter { !it.isRest && it.id != kind.id }.mapNotNull { other ->
        val theirs = habitsFor(other, habits)
        val days = daysDone(theirs, recorded, today).size
        if (days == 0) null else RotationStray(theirs.first().emoji, theirs.first().name, days)
    }
    return RotationBoard(today, months, used, if (kind.isRest) 0 else limitOf(kind, limits), strays, kind.isRest || habitsFor(kind, habits).isNotEmpty())
}

/** A kind's limit: the one chosen, else its usual one. */
fun limitOf(kind: RotationKind, limits: Map<String, Int>): Int = limits[kind.id] ?: kind.defaultLimit

/** The habits that record [kind]; for a month off, the streak habit (it lends that month its emoji and colour). */
private fun habitsFor(kind: RotationKind, habits: List<RotationHabit>): List<RotationHabit> =
    if (kind.isRest) habits.filter { it.isStreak } else habits.filter { !it.isStreak && kind.matches(it.name) }

/** The days of [today]'s month, up to today, on which any of [habits] was recorded. */
private fun daysDone(habits: List<RotationHabit>, recorded: Map<Long, Collection<LocalDate>>, today: LocalDate): Set<LocalDate> =
    habits.flatMap { recorded[it.id].orEmpty() }.filter { YearMonth.from(it) == YearMonth.from(today) && !it.isAfter(today) }.toSet()

private fun YearMonth.longName(): String = month.getDisplayName(TextStyle.FULL, Locale.UK)

private fun days(n: Int): String = if (n == 1) "1 day" else "$n days"

/** The month's name for the strip ("Dec"). */
fun RotationMonth.label(): String = month.month.getDisplayName(TextStyle.SHORT, Locale.UK)

/** "December · … month". */
fun RotationBoard.heading(): String = "${now.month.longName()} · ${now.kind.word} month"

/** What the month has used so far, and how long is left of it. */
fun RotationBoard.countLine(): String {
    val left = days(daysLeft) + " left"
    return if (now.kind.isRest) (if (strays.isEmpty()) "Nothing so far" else "A month off") + " · $left" else "$used of ${days(limit)} used · $left"
}

/** In a word, how it is going. */
fun RotationBoard.verdictText(): String = when (verdict) {
    RotationVerdict.ON_PLAN -> "On plan"
    RotationVerdict.AT_LIMIT -> "At this month's limit"
    RotationVerdict.OVER -> "Over by ${days(used - limit)}"
    RotationVerdict.OFF_PLAN -> "Off plan"
}

/** What was done that is not this month's. */
fun RotationStray.text(): String = "$emoji $name on ${days(this.days)}, not this month's"

/** When each kind comes round again. */
fun RotationBoard.nextText(): String = "Next: " + next.joinToString(" · ") { "${it.emoji} ${it.kind.word} ${it.label()}" }

/**
 * What a habit of the rotation says on its information line where a day-count goal would be: this month's days against the limit, or which month is its next; null for any other habit.
 */
fun rotationHabitNote(
    habit: RotationHabit,
    today: LocalDate,
    recorded: Map<Long, Collection<LocalDate>>,
    limits: Map<String, Int> = emptyMap(),
    cycle: List<RotationKind> = ROTATION_CYCLE,
    anchor: YearMonth = ROTATION_ANCHOR,
): String? {
    if (habit.isStreak) return null
    val kind = cycle.firstOrNull { !it.isRest && it.matches(habit.name) } ?: return null
    val thisMonth = YearMonth.from(today)
    val done = daysDone(listOf(habit), recorded, today).size
    if (rotationKindFor(thisMonth, cycle, anchor)?.id == kind.id) {
        val limit = limitOf(kind, limits)
        return "This month: $done of ${days(limit)}" + if (done > limit) " (over)" else ""
    }
    val coming = (1..cycle.size).map { thisMonth.plusMonths(it.toLong()) }.first { rotationKindFor(it, cycle, anchor)?.id == kind.id }
    return "Its month: ${coming.longName()}" + if (done > 0) " (${days(done)} this month)" else ""
}

/** A habit's information line with the rotation's [note] after it ([line] is the line worked out without its goal). */
fun withRotationNote(line: String, emoji: String, note: String?): String = when {
    note == null -> line
    line == emoji -> "$emoji — $note"
    else -> "$line • $note"
}
