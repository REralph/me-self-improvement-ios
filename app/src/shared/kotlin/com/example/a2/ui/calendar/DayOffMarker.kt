package com.example.a2.ui.calendar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.a2.ui.theme.emojiGlow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

// The 👾 on the day the countdown goes to: it lands in the corner of that day's cell with a purple neon round it, and the cell has a very faint purple ring (2026-12-13; before that a light over the whole box). (The button that shows the countdown is the 👾 beside the phone in the top row, DayOffCountdownContent.kt; the chip on the Habits section that lived in this file, 0.3.4, was taken away on 2026-12-07.) Plain Compose
// only (no Android classes), so the desktop project can compile and draw this file in its tests.

/** The purple of the glow behind the 👾: the button's while the countdown is showing (2026-12-01: it was a green box with a green outline round the chip), the flying one's and the one on its day (12-09). */
val DayOffPurple = Color(0xFFB45CFF)

/**
 * The 👾 in the corner of the day the countdown goes to: it flies there from its button in the top row (see DayOffFlight.kt) and, when it lands, pops — a little big, settling on a spring — and stays.
 * While a flight is on its way it is hidden, so there is only ever one 👾.
 */
@Composable
fun DayOffMarker(modifier: Modifier = Modifier, size: TextUnit = 12.sp) {
    val flight = LocalDayOffFlight.current
    val hidden = flight?.flying == true
    val pop = remember { Animatable(1f) }
    LaunchedEffect(hidden) {
        if (!hidden) {
            pop.snapTo(1f)
            pop.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow))
        }
    }
    var mine by remember { mutableStateOf<Rect?>(null) }
    Text(
        "👾",
        fontSize = size,
        lineHeight = size * 1.17f,
        modifier = modifier
            .onGloballyPositioned { c ->
                mine = c.boundsInRoot()
                flight?.marker = mine
            }
            // Its purple neon, round the alien's own shape (the button's glow): outside the layer below, so it is never cut off at the emoji's edges.
            .emojiGlow(!hidden, DayOffPurple)
            .graphicsLayer {
                val p = pop.value.coerceIn(0f, 1f)
                alpha = if (hidden) 0f else 1f - 0.6f * p
                val grow = 1f + 0.9f * p
                scaleX = grow
                scaleY = grow
            },
    )
    // A cell that stops being the day (or scrolls away) takes its place off the page's note, so the flight never aims at a cell that is gone.
    DisposableEffect(flight) { onDispose { if (flight != null && flight.marker == mine) flight.marker = null } }
}

/** How strong the faint purple ring round the cell of the day the countdown goes to is (2026-12-13: "very faint ... not the whole box a very bright purple"), and the soft halo just inside it: the desktop's numbers. */
const val DAY_OFF_RING_ALPHA = 0.45f
const val DAY_OFF_HALO_ALPHA = 0.14f

/**
 * The day the countdown goes to ([enabled]): a very faint purple glow round its box — a thin line at the edge with a soft halo just inside (it was a purple light over the whole box until 12-13). Put it after the cell's
 * own fill. Plain drawing, so it looks the same on every phone. With [enabled] false it does nothing.
 */
fun Modifier.dayOffGlow(corner: Dp, enabled: Boolean = true): Modifier = if (!enabled) this else drawBehind {
    val radius = corner.toPx()
    listOf(5.dp to 0.35f, 3.5.dp to 0.6f, 2.dp to 1f).forEach { (width, share) ->
        val w = width.toPx()
        drawRoundRect(DayOffPurple.copy(alpha = DAY_OFF_HALO_ALPHA * share), Offset(w / 2f, w / 2f), Size(size.width - w, size.height - w), CornerRadius((radius - w / 2f).coerceAtLeast(0f)), style = Stroke(w))
    }
    val line = 1.dp.toPx()
    drawRoundRect(DayOffPurple.copy(alpha = DAY_OFF_RING_ALPHA), Offset(line / 2f, line / 2f), Size(size.width - line, size.height - line), CornerRadius((radius - line / 2f).coerceAtLeast(0f)), style = Stroke(line))
}
