package com.example.a2.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.min

// The selected day of the month grid (2026-11-28, reworked 2026-11-29; the phone and the desktop carry this same file, only the package line differs, and a test fails if the two ever differ). It was filled in blue with a
// lilac outline; now the day you press RISES: its box lifts and grows a very little and a soft white neon light comes up inside it, from its bottom edge, while the edges light inwards. It is a glow with no line at all, and
// since 2026-12-09 today has it all the time (instead of the white line that went round the edge of its border). Plain Compose drawing (no blur filter, no Android classes), so it looks the same everywhere and the tests can draw it.
//
// 2026-11-29 ("faster, at a normal speed; not so large that it overlaps the other boxes or the white line between the months, just large enough to notice; and the light not outwards but inwards"): the rise takes a
// quarter of a second instead of a second; the box reaches out only a third of the space between two cells (so it can never touch the cell beside it nor the white line that runs down the middle of that space); and ALL of
// the light is inside the box now — nothing is drawn outside it.
//
// 2026-12-16 ("highlighted with a white neon glow to it, so I know which has been selected"): a day picked that is not today also has a white neon glow round the inside of its edge ([PICKED_GLOW_LAYERS]); today keeps
// the light without it, and a little less of it while another day is picked (DayLight.kt).
//
// 2026-12-21 ("the previous date ... a slightly faded white light ... more on the right side and then fade off the left side, so it kind of looks like it has been moved"): the day just left, in the small hours, is drawn
// [trailing]: the same light, shown through a screen that is clear at the right-hand edge of the box, next to today's, and dark at the left ([TRAIL_STOPS]).

/**
 * How far the risen box may reach beyond its own place, on any side, as a fraction of the space between two neighbouring cells (the desktop leaves 6 dp, the phone 3 dp): a third, so it never touches the cell beside it nor the
 * white line that runs down the middle of that space. It was a 4 dp lift and 7% growth (about 7 dp of reach on a desktop cell), which covered both.
 */
const val SELECT_REACH_OF_GAP = 0.34f

/** The share of that reach that is lift (the box moves up by it); the rest is growth, evenly on all four sides — so the top reaches out the whole of it, the sides the growth, the bottom only what the growth is more than the lift. */
const val SELECT_LIFT_SHARE = 0.4f

/** How far (dp) the risen box reaches beyond its own place at the very most, for cells with [gapDp] between them. */
fun selectReachDp(gapDp: Float): Float = gapDp * SELECT_REACH_OF_GAP

/** How far (dp) the box lifts for cells with [gapDp] between them. */
fun selectLiftDp(gapDp: Float): Float = selectReachDp(gapDp) * SELECT_LIFT_SHARE

/** How far (dp) each side of the box grows outwards for cells with [gapDp] between them. */
fun selectGrowDp(gapDp: Float): Float = selectReachDp(gapDp) * (1f - SELECT_LIFT_SHARE)

/** The space between two cells to assume when a caller doesn't say: the phone's, the tighter of the two. */
const val SELECT_DEFAULT_GAP_DP = 3f

/**
 * How long the rise takes, in milliseconds: the light comes up in this time, and goes back down the same way when another day is pressed. A normal, quick speed since 2026-11-29 (it was 1000 ms, "much slower, not too
 * intrusive to the eye", which turned out too slow).
 */
const val SELECT_MS = 260

/** The easing of the rise: the usual quick-start, soft-landing curve, so it neither crawls nor snaps. */
val SELECT_EASING = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** The neutral fill of the selected cell (white at this strength): it was the accent colour at 30%, which looked blue. */
const val SELECT_FILL_ALPHA = 0.07f

/**
 * The faint strokes the light falling inwards from the box's edge is made of, widest and faintest first: (width as a fraction of the cell's shorter side, strength). They sit on the cell's edge and only the half INSIDE it
 * is drawn, so the light fades away smoothly from the edge towards the middle. Sized by the cell, so a small phone cell gets a small glow and a big desktop one a big glow.
 */
val SELECT_GLOW_LAYERS: List<Pair<Float, Float>> = listOf(
    0.34f to 0.007f, 0.28f to 0.009f, 0.23f to 0.012f, 0.19f to 0.017f, 0.155f to 0.023f,
    0.122f to 0.031f, 0.094f to 0.041f, 0.069f to 0.056f, 0.047f to 0.075f, 0.029f to 0.098f,
)

/** How bright the light rising from the box's bottom edge is at that edge, once it has come up (inside the box, over the edge's own glow). */
const val SELECT_LIGHT_ALPHA = 0.2f

/**
 * The white neon glow of a picked day: soft strokes on the box's edge as (width as a fraction of the cell's shorter side, strength), widest and faintest first. Only the half inside the box is drawn, so it is brightest at
 * the edge and fades towards the middle with no hard line, and it never spills onto the cells beside it or the white month line.
 */
val PICKED_GLOW_LAYERS: List<Pair<Float, Float>> = listOf(
    0.336f to 0.01f, 0.312f to 0.017f, 0.288f to 0.023f, 0.264f to 0.029f, 0.24f to 0.035f, 0.216f to 0.042f, 0.192f to 0.048f,
    0.168f to 0.056f, 0.144f to 0.064f, 0.12f to 0.074f, 0.096f to 0.085f, 0.072f to 0.099f, 0.048f to 0.117f, 0.024f to 0.139f,
)

/** How far in the light has come from the edge, as a multiple of the strokes' widths: half way in at the start (0.5), all the way in at the end (1) — the light approaches inwards as the box rises. */
fun glowInwardFraction(progress: Float): Float = 0.5f + 0.5f * progress.coerceIn(0f, 1f)

/** How high the light from the bottom edge reaches up inside the box, as a multiple of the cell's height: a low band at first (0.14), up to about half the box at the end (0.56). */
fun glowRiseFraction(progress: Float): Float = 0.14f + (0.56f - 0.14f) * progress.coerceIn(0f, 1f)

/**
 * How much of the light shows across a box that is [trailing] (the day just left, 2026-12-21): (how far across the box, from the left edge, and the share of the light let through there) — none at the left edge,
 * a third at the middle, all of it at the right edge, where today's box is (the share is the distance across, to the power 1.7: a smooth tail rather than a ramp, so the light is seen to go on over most of the box).
 */
val TRAIL_STOPS: List<Pair<Float, Float>> = listOf(0f to 0f, 0.25f to 0.09f, 0.5f to 0.31f, 0.75f to 0.61f, 1f to 1f)

/** The light of a lit box inside it, at [p] of its rise and [strength]: the faint strokes falling inwards from its edge and the band that comes up from the bottom edge (not the picked day's neon glow). */
private fun DrawScope.drawBoxLight(p: Float, strength: Float, radius: Float) {
    val shorter = min(size.width, size.height)
    // The light falling inwards from the edge: faint white strokes on the cell's edge, wide and faint to narrow and brighter, so the light fades away smoothly towards the middle.
    val reach = glowInwardFraction(p)
    for ((fraction, alpha) in SELECT_GLOW_LAYERS) {
        drawRoundRect(Color.White.copy(alpha = alpha * strength), topLeft = Offset.Zero, size = size, cornerRadius = CornerRadius(radius), style = Stroke(fraction * reach * shorter))
    }
    // The light under the box, now inside it: a band of white that comes up from the bottom edge, brightest at the edge.
    val rise = size.height * glowRiseFraction(p)
    drawRect(
        brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.White.copy(alpha = SELECT_LIGHT_ALPHA * strength), startY = size.height - rise, endY = size.height),
        topLeft = Offset(0f, size.height - rise),
        size = Size(size.width, rise),
    )
}

/**
 * The look of a day that is [selected], for the cell this is put on: it rises a little and grows a little (never more than [selectReachDp] of the [gap] between the cells), and a white light comes up INSIDE it (see above),
 * all animated over [SELECT_MS] ms when the day is pressed and again, backwards, when another one is. Put it FIRST on the cell (after its size), so that everything on the cell — its fill, its frame, its words — rises with
 * it and the light is drawn behind them; the cell's own fill should then be [SELECT_FILL_ALPHA] white while it is selected. [corner] is the cell's corner radius, [gap] the space between this cell and the ones beside it, and
 * [fade] dims the light for a cell that is dimmed. [neon] is how strong the picked day's white neon glow is, 0 to 1 (DayLight.kt fades it in and out as the light moves). With [trailing] (2026-12-21) the light is the day
 * just left's: it is strongest along the right-hand edge of the box and fades off to nothing at the left edge ([TRAIL_STOPS]), as if it had moved on to the day beside it. A cell that was selected when it first appeared simply is
 * risen, with no animation. The `a2desktop.select` system property set to `off` (the desktop's tests do) turns the whole effect off, so their pictures hold still.
 */
@Composable
fun Modifier.selectedDay(selected: Boolean, corner: Dp, gap: Dp = SELECT_DEFAULT_GAP_DP.dp, fade: Float = 1f, neon: Float = 0f, trailing: Boolean = false): Modifier {
    val mode = remember { System.getProperty("a2desktop.select") ?: "on" }
    if (mode == "off") return this
    val progress = animateFloatAsState(if (selected) 1f else 0f, tween(SELECT_MS, easing = SELECT_EASING), label = "selectedDay")
    // Drawn above the cells beside it for as long as it is up (or on its way down).
    val up by remember { derivedStateOf { progress.value > 0.001f } }
    val lift = selectLiftDp(gap.value).dp
    val grow = selectGrowDp(gap.value).dp
    return this
        .zIndex(if (up) 1f else 0f)
        .graphicsLayer {
            val p = progress.value
            translationY = -lift.toPx() * p
            // Grown by the same few dp on every side, however big the cell: a fraction of the cell's own size would reach further on a big cell than the space between cells allows.
            scaleX = 1f + 2f * grow.toPx() / size.width.coerceAtLeast(1f) * p
            scaleY = 1f + 2f * grow.toPx() / size.height.coerceAtLeast(1f) * p
        }
        .drawBehind {
            val p = progress.value
            if (p <= 0.001f) return@drawBehind
            val strength = p * fade
            val radius = corner.toPx()
            val shorter = min(size.width, size.height)
            // Only what is INSIDE the box is lit: nothing spills outside it, onto the cells beside it or the white line between the months.
            val inside = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius))) }
            clipPath(inside) {
                if (trailing) {
                    // The day just left: the same light, shown through a screen that is clear at the right-hand edge and dark at the left, so it looks as if the light has moved on to the day beside it.
                    drawIntoCanvas { canvas ->
                        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
                        drawBoxLight(p, strength, radius)
                        drawRect(
                            brush = Brush.horizontalGradient(*TRAIL_STOPS.map { (at, share) -> at to Color.Black.copy(alpha = share) }.toTypedArray(), startX = 0f, endX = size.width),
                            blendMode = BlendMode.DstIn,
                        )
                        canvas.restore()
                    }
                } else {
                    drawBoxLight(p, strength, radius)
                }
                // The white neon glow of a picked day, over the light.
                if (neon > 0.001f) for ((fraction, alpha) in PICKED_GLOW_LAYERS) {
                    drawRoundRect(Color.White.copy(alpha = alpha * neon), topLeft = Offset.Zero, size = size, cornerRadius = CornerRadius(radius), style = Stroke(fraction * shorter))
                }
            }
        }
}
