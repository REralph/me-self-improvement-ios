package com.example.a2.data

import android.content.Context

/**
 * The work times. On Android they come from Fourth Better on the same phone; an iPhone keeps apps apart, so until one can hand them over there
 * are none here, and the calendar simply shows no shifts.
 */
object FourthBetterShifts {
    fun load(context: Context): WorkSchedule = WorkSchedule.EMPTY
}
