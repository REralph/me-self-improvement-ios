package com.example.a2.data

import java.time.LocalDate
import java.time.LocalDateTime

// The day just left, while it still feels like today (2026-12-07: "it's already gone to the 8th, but I was just in the 7th and I'm still awake"). Between midnight and 6 a.m. the Calendar keeps a white light on the
// day before too. Since 2026-12-21 ("the previous date ... a slightly faded white light ... more on the right side and then fade off the left side, so it looks like it has been moved to the next current date") it is
// fainter than today's and trails off: strongest along the right-hand edge of its box, next to today's, and gone at the left edge (SelectedDay.kt draws it). The same plain-Kotlin file on the phone and the desktop
// (only the package line differs); a test compares them.

/** The hour of the morning the day just left stops glowing. */
const val LAST_NIGHT_ENDS_HOUR = 6

/** How strong the white light of the day just left is where it is strongest — along the right-hand edge of its box — against a full light (today's is 0.95); it fades off to nothing at the left edge. */
const val LAST_NIGHT_STRENGTH = 0.7f

/**
 * The day before [now]'s date, from midnight until [LAST_NIGHT_ENDS_HOUR] o'clock; null at every other time. With [runningSince] (the desktop: when ME was started) it is also null if that was after this
 * midnight — a PC turned off and on again has ended the night.
 */
fun lastNightOf(now: LocalDateTime, runningSince: LocalDateTime? = null): LocalDate? {
    if (now.hour >= LAST_NIGHT_ENDS_HOUR) return null
    if (runningSince != null && !runningSince.isBefore(now.toLocalDate().atStartOfDay())) return null
    return now.toLocalDate().minusDays(1)
}
