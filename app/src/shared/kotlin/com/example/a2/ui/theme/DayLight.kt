package com.example.a2.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import java.time.LocalDate
import kotlin.math.min

// The white light of the month grid (2026-12-09, reworked 2026-12-16; the phone and the desktop carry this same file, only the package line differs, and a test fails if the two ever differ).
//
// While the day picked is today, the light is on today's box. Pick another day and today's light goes down a little (by [LIGHT_SPLIT]), a white glow with a short tail flies from today to the day pressed, and that day
// lights up fully with a white neon glow of its own (SelectedDay.kt), so it is plain which day is picked. Pick a third day and the glow flies on from the second to the third; pick today again and it flies home.
// (2026-12-16: "the current date highlighted neon effect should slightly be reduced ... I can see a little animation going towards the next ... date ... to be highlighted with a white neon glow". Until then the day
// picked had only a quarter of today's light, too faint to tell which day it was.) The day just left, in the small hours, has its own fainter light on top of this (see LastNight.kt). Plain Compose drawing, so it
// looks the same on both apps.
//
// 2026-12-21 ("the glow on the current date is all wrong, the previous date has a brighter glow"): from midnight to 03:00 (the care day began at 03:00 then, and has begun at midnight since later that night) the day the cards follow was still yesterday, and the light took that for a day
// picked by hand — full light and a neon glow on yesterday, only 65% on the real today. Now a day that is selected by itself is no pick at all ([lightDayOf]): the light stays on today, the brightest box on the grid;
// the day just left keeps a fainter light that is strongest at its right-hand edge, next to today, and fades off to the left (LastNight.kt, SelectedDay.kt), so it looks as if the light has moved on; and today's own
// light is 5% lower ([TODAY_LIGHT]).

/** How much of its light today's box gives up while another day is picked (it keeps the rest). */
const val LIGHT_SPLIT = 0.35f

/** How strong today's own light is (2026-12-21: "don't make it too bright, reduce it by 5%"): 95% of what it was. A day picked by hand is still lit in full. */
const val TODAY_LIGHT = 0.95f

/** How long one move of the light takes, in milliseconds: the dimming of the box it leaves, the glow's flight and the lighting-up of the box it comes to, one after the other (they overlap a little). */
const val LIGHT_MOVE_MS = 700

/** By this point of the move (0 = it starts, 1 = it is over) the box the light leaves has dimmed to what it keeps. */
const val LIGHT_LEAVES_BY = 0.45f

/** Until this point of the move the glow is on its way between the two boxes. */
const val LIGHT_FLIES_UNTIL = 0.8f

/** From this point of the move the box the light comes to lights up (just before the glow lands in it). */
const val LIGHT_ARRIVES_FROM = 0.65f

/** How bright the middle of the travelling glow is (white at this strength; it fades to nothing at its edge, and in and out as it leaves one box and comes to the other). */
const val LIGHT_ORB_ALPHA = 0.85f

/** How far the travelling glow reaches from its middle, as a fraction of the shorter side of a day's box. */
const val LIGHT_ORB_REACH = 0.6f

/** The tail behind the travelling glow: this many smaller, fainter glows, each [LIGHT_TAIL_STEP] of the flight behind the one in front of it. */
const val LIGHT_TAIL_DOTS = 6
const val LIGHT_TAIL_STEP = 0.04f

/**
 * How strong the white light is on [date]'s box once any move has settled, 0 to 1: with today picked, it is on today ([TODAY_LIGHT]); with another day picked, that day is fully lit and today keeps all but [LIGHT_SPLIT]
 * of its own; every other day has none.
 */
fun dayLightOn(date: LocalDate, today: LocalDate, selected: LocalDate): Float = when {
    selected == today -> if (date == today) TODAY_LIGHT else 0f
    date == today -> TODAY_LIGHT * (1f - LIGHT_SPLIT)
    date == selected -> 1f
    else -> 0f
}

/** How strong a picked day's white neon glow is on [date]'s box once any move has settled: it is on the day picked when that is not today, and nowhere else. */
fun dayNeonOn(date: LocalDate, today: LocalDate, selected: LocalDate): Float = if (date == selected && selected != today) 1f else 0f

/**
 * The day the light counts as picked (2026-12-21: "I want the current date, even if it moves to the next date at 0 or 1, should have the white neon light"). The cards follow the care day (which lagged until 03:00 when this was
 * written and begins at midnight since later that night; the rule stays for any lag), and the day selected by itself is that one: it is no pick, so the light stays on [today]. A day [selected] by hand is a pick. [careToday] is the care day now and [wasCareToday] the one the
 * page was on a moment ago (the selection moves on to the new one a frame later, and the light must not jump to yesterday in between).
 */
fun lightDayOf(selected: LocalDate, today: LocalDate, careToday: LocalDate, wasCareToday: LocalDate = careToday): LocalDate =
    if (selected == careToday || selected == wasCareToday) today else selected

/** One move of the light: it leaves [from]'s box and settles in [to]'s. */
data class LightMove(val from: LocalDate, val to: LocalDate)

/**
 * The light on its way: which move is in hand and how far through it is. The page owns one, calls [run] each time the day picked changes, and gives each day's box [strengthOf] and [neonOf] its day; the grid draws the
 * glow between the boxes with [drawMovingLight]. Only the two boxes the light leaves and comes to read the move's progress, so the other boxes are not redrawn while it goes.
 */
@Stable
class DayLightState {
    /** The move in hand, or null when the light is at rest. */
    var move: LightMove? by mutableStateOf(null)
        private set

    /** The day the light was last sent to. In the frame between a day being picked and [run] being called for it, the boxes stay as they were (and do not flash the end of a move that has not begun). */
    private var sentTo: LocalDate? by mutableStateOf(null)

    private val clock = Animatable(0f)

    /** How far through the move is, 0 to 1. */
    val progress: Float get() = clock.value

    /** The day picked went from [from] to [to]: the light moves. Returns when it has arrived (a newer move cancels this one, and takes over). */
    suspend fun run(from: LocalDate, to: LocalDate) {
        sentTo = to
        if (from == to) return
        clock.snapTo(0f)
        move = LightMove(from, to)
        clock.animateTo(1f, tween(LIGHT_MOVE_MS, easing = LinearEasing))
        move = null
    }

    /** How strong the light is on [date]'s box right now, given that [selected] is the day picked: [dayLightOn], eased from what the box had to what it will have while a move is on. */
    fun strengthOf(date: LocalDate, today: LocalDate, selected: LocalDate): Float = eased(date, selected) { dayLightOn(date, today, it) }

    /** The same for the white neon glow of a picked day: [dayNeonOn], coming and going as the light does. */
    fun neonOf(date: LocalDate, today: LocalDate, selected: LocalDate): Float = eased(date, selected) { dayNeonOn(date, today, it) }

    /** What [date]'s box has now of something it has [whenPicked] a given day is the one picked. */
    private fun eased(date: LocalDate, selected: LocalDate, whenPicked: (LocalDate) -> Float): Float {
        sentTo?.let { last -> if (last != selected) return whenPicked(last) }
        val settled = whenPicked(selected)
        val moving = move ?: return settled
        if (date != moving.from && date != moving.to) return settled
        val before = whenPicked(moving.from)
        if (before == settled) return settled
        val p = clock.value
        // The box that gives light up dims first, the one that receives it lights up last.
        val part = if (settled < before) SELECT_EASING.transform((p / LIGHT_LEAVES_BY).coerceIn(0f, 1f))
        else SELECT_EASING.transform(((p - LIGHT_ARRIVES_FROM) / (1f - LIGHT_ARRIVES_FROM)).coerceIn(0f, 1f))
        return before + (settled - before) * part
    }
}

/**
 * Draws the glow of a move at [progress] on its way from [from] to [to] (the middles of the two boxes), [radius] big, with its tail: it comes out of the first box, flies to the second and goes into it, fading in and
 * out as it leaves and arrives. Nothing is drawn before the move starts or once the glow has landed.
 */
fun DrawScope.drawMovingLight(from: Offset, to: Offset, progress: Float, radius: Float) {
    if (progress >= LIGHT_FLIES_UNTIL) return
    val flight = (progress / LIGHT_FLIES_UNTIL).coerceIn(0f, 1f)
    val core = LIGHT_ORB_ALPHA * min(1f, min(flight / 0.15f, (1f - flight) / 0.15f))
    if (core <= 0.001f) return
    // The tail first, from its faint far end, and the glow itself over it.
    for (dot in LIGHT_TAIL_DOTS downTo 0) {
        val along = SELECT_EASING.transform((flight - dot * LIGHT_TAIL_STEP).coerceAtLeast(0f))
        val at = Offset(from.x + (to.x - from.x) * along, from.y + (to.y - from.y) * along)
        val part = 1f - dot / (LIGHT_TAIL_DOTS + 1f)
        val alpha = if (dot == 0) core else core * part * 0.5f
        val reach = radius * (0.3f + 0.7f * part)
        drawCircle(Brush.radialGradient(0f to Color.White.copy(alpha = alpha), 0.3f to Color.White.copy(alpha = alpha * 0.5f), 1f to Color.Transparent, center = at, radius = reach), reach, at)
    }
}
