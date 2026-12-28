package com.example.a2.care

import java.time.LocalDate
import java.time.LocalDateTime

// The day the Supplements and the Skin care count as "today" (2026-11-28). It began at 03:00, not at midnight, so that someone still awake at 00:30 stayed in the evening of the day before and what they ticked then landed on THAT
// day. On 2026-12-21 it was moved to MIDNIGHT ("I want everything on the left side column to be updated when it reaches the new day"): the care day is now the calendar day, so the cards, the date at the top and what is ticked
// all go on to the new day at 00:00, and the evening before is reached by picking it on the Calendar (or the Skin care card's clock button). The hour is the one number below (3 = the old rule), and everything that goes by the
// care day (the cards, the Kindle page, the voice assistant) follows it. The phone and the desktop carry this same file (only the package line differs), and a test fails if the two ever differ.

/** The hour the care day begins: 0 = midnight, so the care day is the calendar day (it was 3 from 2026-11-28 to 2026-12-21: until then the day before stayed "today" for the supplements and the skin care). */
const val CARE_DAY_STARTS_AT_HOUR = 0

/** The care day [now] belongs to: the calendar day, except before [CARE_DAY_STARTS_AT_HOUR] o'clock, when it is still the day before (never, at 0). */
fun careDayOf(now: LocalDateTime): LocalDate = now.minusHours(CARE_DAY_STARTS_AT_HOUR.toLong()).toLocalDate()

/**
 * The day that should be selected when the care day moves on from [was] to [now] (midnight): the new care day if [selected] was the care day that has just ended — nobody had picked another — else [selected] unchanged, so a day
 * picked by hand stays where it is.
 */
fun followCareDay(selected: LocalDate, was: LocalDate, now: LocalDate): LocalDate = if (selected == was) now else selected
