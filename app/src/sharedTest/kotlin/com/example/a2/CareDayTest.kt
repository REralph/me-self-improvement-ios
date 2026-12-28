package com.example.a2

import com.example.a2.care.CARE_DAY_STARTS_AT_HOUR
import com.example.a2.care.careDayOf
import com.example.a2.care.followCareDay
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** The day the Supplements and the Skin care call "today" (it begins at midnight since 2026-12-21; from 2026-11-28 it was 03:00, so a late night was still the evening before). Saturday 28 November 2026 is the day in these tests. */
class CareDayTest {
    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 11, day, hour, minute)
    private fun nov(day: Int) = LocalDate.of(2026, 11, day)

    // ---- the care day ----

    @Test fun theCareDayBeginsAtMidnight() {
        assertEquals(0, CARE_DAY_STARTS_AT_HOUR)
        assertEquals("midnight is the new day", nov(28), careDayOf(at(28, 0, 0)))
        assertEquals("a minute before is still the day before", nov(27), careDayOf(at(27, 23, 59)))
    }

    @Test fun fromMidnightOnItIsTheNewDayNotTheDayBefore() {
        assertEquals(nov(28), careDayOf(at(28, 0, 0)))
        assertEquals(nov(28), careDayOf(at(28, 0, 30)))
        assertEquals(nov(28), careDayOf(at(28, 1, 15)))
        assertEquals("it no longer waits until 03:00 (the rule from 2026-11-28 to 2026-12-21)", nov(28), careDayOf(at(28, 2, 59)))
    }

    @Test fun theRestOfTheDayItIsTheSameDay() {
        assertEquals(nov(28), careDayOf(at(28, 3, 0)))
        assertEquals(nov(28), careDayOf(at(28, 9, 0)))
        assertEquals(nov(28), careDayOf(at(28, 17, 0)))
        assertEquals("the evening before midnight is still its own day", nov(28), careDayOf(at(28, 23, 59)))
    }

    @Test fun theNewDayIsFoundAcrossAMonthAndAYear() {
        assertEquals(LocalDate.of(2026, 11, 1), careDayOf(LocalDateTime.of(2026, 11, 1, 1, 0)))
        assertEquals(LocalDate.of(2027, 1, 1), careDayOf(LocalDateTime.of(2027, 1, 1, 0, 30)))
        assertEquals("a leap day", LocalDate.of(2028, 2, 29), careDayOf(LocalDateTime.of(2028, 2, 29, 2, 0)))
        assertEquals(LocalDate.of(2028, 2, 29), careDayOf(LocalDateTime.of(2028, 2, 29, 0, 0)))
    }

    @Test fun theSelectedDayFollowsTheCareDayOnlyIfItWasTheOneSelected() {
        // At midnight the care day goes from Friday 27th to Saturday 28th.
        assertEquals("nobody picked another: it moves on", nov(28), followCareDay(selected = nov(27), was = nov(27), now = nov(28)))
        assertEquals("a day picked by hand stays", nov(20), followCareDay(selected = nov(20), was = nov(27), now = nov(28)))
        assertEquals("even the new day picked early stays", nov(28), followCareDay(selected = nov(28), was = nov(27), now = nov(28)))
    }
}
