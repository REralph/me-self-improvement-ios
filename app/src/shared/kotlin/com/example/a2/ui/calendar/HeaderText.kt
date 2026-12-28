package com.example.a2.ui.calendar

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

// The words of the Calendar's top row (2026-12-14; the desktop's CalendarTitle.kt): today's day in short and its date, then the month in view with its number in brackets, two spaces and its year —
// "MON 14th December(12)  2026". With today picked, the day and the date are today's and the month, its number and the year follow the weeks as they scroll; with another day picked it names that day (see [headerTitle]). Plain functions, unit-tested.

/** "1st", "2nd", "3rd", "4th", … "11th", "12th", "13th", "21st", … */
internal fun ordinal(day: Int): String = day.toString() + when {
    day % 100 in 11..13 -> "th"
    day % 10 == 1 -> "st"
    day % 10 == 2 -> "nd"
    day % 10 == 3 -> "rd"
    else -> "th"
}

/** The heading while [month] is in view and today is [today]: "MON 14th December(12)  2026". */
internal fun calendarTitle(month: YearMonth, today: LocalDate): String {
    val name = month.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
    val day = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)
    return "$day ${ordinal(today.dayOfMonth)} $name(${month.monthValue})  ${month.year}"
}

/**
 * What the header says while [picked] is the day picked (2026-12-16: "when I select a different date, that box should change the date"): another day than [today] is named in full, with its own month and year; with
 * today picked it is today's day and the month the grid is on, as before.
 */
internal fun headerTitle(month: YearMonth, today: LocalDate, picked: LocalDate): String =
    if (picked == today) calendarTitle(month, today) else calendarTitle(YearMonth.from(picked), picked)
