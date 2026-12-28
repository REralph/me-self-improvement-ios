package com.example.a2

import com.example.a2.ui.calendar.restNights
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

/** The rest nights beside the Skin care row (2026-12-16: an "R" for each, "sometimes I could have like 2 rest days"). */
class SkinRestDatesTest {
    private val friday = LocalDate.of(2026, 12, 11)

    @Test fun thereIsOneRestNightForEveryDayBetweenTwoEvenings() {
        assertEquals(emptyList<LocalDate>(), restNights(friday, friday.plusDays(1)))
        assertEquals(emptyList<LocalDate>(), restNights(friday, friday))
        assertEquals(listOf(friday.plusDays(1)), restNights(friday, friday.plusDays(2)))
        assertEquals(listOf(friday.plusDays(1), friday.plusDays(2)), restNights(friday, friday.plusDays(3)))
    }
}
