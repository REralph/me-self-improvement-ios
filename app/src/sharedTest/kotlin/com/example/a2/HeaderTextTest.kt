package com.example.a2

import com.example.a2.ui.calendar.calendarTitle
import com.example.a2.ui.calendar.headerTitle
import com.example.a2.ui.calendar.ordinal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

/** The words of the phone Calendar's top row (2026-12-14, the desktop's): today's day in short and its date, then the month in view with its number in brackets, two spaces and its year. */
class HeaderTextTest {
    @Test fun theDayIsInShortAndTheNumberSitsAgainstTheMonth() {
        assertEquals("SUN 29th November(11)  2026", calendarTitle(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 29)))
        assertEquals("FRI 1st January(1)  2027", calendarTitle(YearMonth.of(2027, 1), LocalDate.of(2027, 1, 1)))
    }

    @Test fun anotherMonthInViewChangesOnlyTheMonthItsNumberAndTheYear() {
        val today = LocalDate.of(2026, 11, 29)
        assertEquals("SUN 29th December(12)  2026", calendarTitle(YearMonth.of(2026, 12), today))
        assertEquals("SUN 29th November(11)  2027", calendarTitle(YearMonth.of(2027, 11), today))
    }

    @Test fun anotherDayPickedIsNamedInFullAndTodayPickedIsAsBefore() {
        // 2026-12-16: "when I select a different date, that box should change the date".
        val today = LocalDate.of(2026, 12, 16)
        assertEquals("WED 16th December(12)  2026", headerTitle(YearMonth.of(2026, 12), today, today))
        assertEquals("today picked: the month follows the weeks, as before", "WED 16th November(11)  2026", headerTitle(YearMonth.of(2026, 11), today, today))
        assertEquals("FRI 18th December(12)  2026", headerTitle(YearMonth.of(2026, 12), today, LocalDate.of(2026, 12, 18)))
        assertEquals("its own month and year, whatever the weeks show", "FRI 1st January(1)  2027", headerTitle(YearMonth.of(2026, 12), today, LocalDate.of(2027, 1, 1)))
    }

    @Test fun theDatesEndings() {
        assertEquals(listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "23rd", "31st"), listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 31).map(::ordinal))
    }
}
