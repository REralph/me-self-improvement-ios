package com.example.a2.link

import com.example.a2.data.WorkSchedule

/** The work times in the plain form the care planner reads, oldest first. */
fun linkWorkShifts(schedule: WorkSchedule): List<LinkWorkShift> =
    schedule.shifts.values.flatten().sortedWith(compareBy({ it.date }, { it.start })).map {
        LinkWorkShift(it.date.toEpochDay(), it.start.hour * 60 + it.start.minute, it.end.hour * 60 + it.end.minute, it.endsNextDay)
    }

fun linkWorkCoveredDays(schedule: WorkSchedule): List<Long> = schedule.coveredDays.map { it.toEpochDay() }.sorted()
