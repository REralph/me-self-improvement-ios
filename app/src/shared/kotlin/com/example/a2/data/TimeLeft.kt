package com.example.a2.data

import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

// How the 👾 countdown says the time left (2026-12-06; the user, by voice: "how many days, three digits at most ... the months, two digits at most ... the minutes, two digits", then chose "months, then days").
// A date far ahead is said in whole calendar months, then days, hours and minutes — "1 month 26 days 6 hours 49 minutes" — instead of one long count of hours ("1374 hours 49 minutes").
// THIS FILE IS CARRIED BY BOTH APPS (the phone's copy is data/TimeLeft.kt): only the package line differs, and a test in the desktop project fails if the two ever drift, so the PC and the phone always say it the same way.

/**
 * The time left to a moment: whole calendar [months], then [days], [hours] and [minutes] of what remains. The numbers stay small by themselves — the pickers reach three years ahead, so months are at most 36 (room for
 * two digits), days are under 31 once months are counted (room for three), hours under 24 and minutes under 60 (two digits).
 */
data class TimeLeft(val months: Long, val days: Long, val hours: Long, val minutes: Long) {
    /** Nothing is left: the moment has come. */
    val none: Boolean get() = months == 0L && days == 0L && hours == 0L && minutes == 0L
}

/**
 * The time left to [moment] when [minutesLeft] whole minutes remain (the countdowns round it UP, so it only reaches nothing when the moment itself arrives; 0 or less is nothing). The whole months follow the calendar
 * (6 December to 6 January is a month, whatever the days between); what is left after them is counted in real time, as the countdown itself is: days of 24 hours, so a clock change inside it shows (Saturday noon to
 * Monday noon over the clocks going forward is "1 day 23 hours", not two days).
 */
fun timeLeftTo(moment: ZonedDateTime, minutesLeft: Long): TimeLeft {
    if (minutesLeft <= 0) return TimeLeft(0, 0, 0, 0)
    val from = moment.minusMinutes(minutesLeft)
    val months = from.until(moment, ChronoUnit.MONTHS)
    val rest = ChronoUnit.MINUTES.between(from.plusMonths(months), moment).coerceAtLeast(0)
    return TimeLeft(months, rest / (24 * 60), rest % (24 * 60) / 60, rest % 60)
}

private fun unit(n: Long, singular: String) = "$n $singular${if (n == 1L) "" else "s"}"

private fun twoDigits(n: Long) = n.toString().padStart(2, '0')

/** The big line: "1 month 26 days 6 hours 49 minutes", "3 days 2 hours", "20 minutes" — a unit that is zero is left out, and "Now" says there is nothing left. */
fun timeLeftWords(left: TimeLeft): String {
    val parts = buildList {
        if (left.months > 0) add(unit(left.months, "month"))
        if (left.days > 0) add(unit(left.days, "day"))
        if (left.hours > 0) add(unit(left.hours, "hour"))
        if (left.minutes > 0) add(unit(left.minutes, "minute"))
    }
    return parts.joinToString(" ").ifEmpty { "Now" }
}

/**
 * The small chip: the three biggest units that are in use, always all three so the chip keeps its shape — "1mo 26d 6h" (a month or more away), "26d 6h 49m" (a day or more), "17h 05m" (under a day; the minutes keep their
 * two digits), "42m" (under an hour), "now" when there is nothing left.
 */
fun timeLeftChip(left: TimeLeft): String = when {
    left.none -> "now"
    left.months > 0 -> "${left.months}mo ${left.days}d ${left.hours}h"
    left.days > 0 -> "${left.days}d ${left.hours}h ${twoDigits(left.minutes)}m"
    left.hours > 0 -> "${left.hours}h ${twoDigits(left.minutes)}m"
    else -> "${left.minutes}m"
}
