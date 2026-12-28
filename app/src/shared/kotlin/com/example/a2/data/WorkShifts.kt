package com.example.a2.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * One working shift as the Calendar shows it: the day it starts on and the wall-clock start and end
 * times in the zone it was read in. [endsNextDay] is true for a shift that runs past midnight.
 */
data class WorkShift(val date: LocalDate, val start: LocalTime, val end: LocalTime, val endsNextDay: Boolean)

/**
 * When the user works, as shared by their Fourth Better app — and nothing else (no role, no
 * workplace). [coveredDays] are the days a schedule read has covered, so a covered day with no shift
 * can show as OFF; a day nobody has read shows nothing rather than a wrong "OFF".
 */
data class WorkSchedule(
    val shifts: Map<LocalDate, List<WorkShift>> = emptyMap(),
    val coveredDays: Set<LocalDate> = emptySet(),
) {
    /** The shift the Calendar cell shows for [date] — the first of the day — or null. */
    fun shiftOn(date: LocalDate): WorkShift? = shifts[date]?.firstOrNull()

    /** A day that has been read and has no shift on it. */
    fun isOff(date: LocalDate): Boolean = date in coveredDays && shifts[date].isNullOrEmpty()

    companion object {
        val EMPTY = WorkSchedule()
    }
}

/** One shared row from Fourth Better: the shift's start and end instants (epoch millis) and its zone id. */
data class SharedShiftRow(val startUtc: Long, val endUtc: Long, val zone: String)

/**
 * Turns the shared rows into a [WorkSchedule]. A row whose zone isn't understood, or that doesn't end
 * after it starts, is skipped rather than guessed at. Pure function — unit-tested.
 */
fun buildWorkSchedule(rows: List<SharedShiftRow>, coveredEpochDays: List<Long>): WorkSchedule {
    val shifts = rows.mapNotNull { row ->
        runCatching {
            val zone = ZoneId.of(row.zone)
            val start = Instant.ofEpochMilli(row.startUtc).atZone(zone)
            val end = Instant.ofEpochMilli(row.endUtc).atZone(zone)
            if (!end.isAfter(start)) return@mapNotNull null
            WorkShift(start.toLocalDate(), start.toLocalTime(), end.toLocalTime(), end.toLocalDate() != start.toLocalDate())
        }.getOrNull()
    }
    return WorkSchedule(
        shifts = shifts.groupBy { it.date }.mapValues { (_, day) -> day.sortedBy { it.start } },
        coveredDays = coveredEpochDays.map(LocalDate::ofEpochDay).toSet(),
    )
}
