package com.example.a2.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.exp
import kotlinx.coroutines.launch

// The app's narrow glass button (2026-12-13: the same style for Today and the 👾 card's choices): a see-through pill with no coloured box round it; the one in force stands up a little with a line of neon light under
// it, as under Reference mode on the PC. The desktop's is its GlassButton.kt; this one draws the light with plain strokes, so it needs no Android classes.

/** How long the neon of a [flash] button takes to fade after a press, in milliseconds. */
internal const val GLASS_FLASH_MS = 900

/** The area under the normal curve up to [x] spreads from its middle (an Abramowitz–Stegun fit of the error function, good to 1.5e-7). */
private fun normalCdf(x: Float): Float {
    val z = abs(x) / 1.4142135f
    val t = 1f / (1f + 0.3275911f * z)
    val erf = 1f - ((((1.061405429f * t - 1.453152027f) * t + 1.421413741f) * t - 0.284496736f) * t + 0.254829592f) * t * exp(-z * z)
    return if (x >= 0f) 0.5f * (1f + erf) else 0.5f * (1f - erf)
}

/** How much of a strip of light [width] wide is left [d] from its middle once it is blurred with a spread of [sigma] (any one unit for all three), 0 to 1. */
private fun blurredStrip(d: Float, width: Float, sigma: Float): Float = normalCdf((d + width / 2f) / sigma) - normalCdf((d - width / 2f) / sigma)

/** One of the two blurred strokes of the desktop's neon line (NeonFrame.kt): how wide the stroke is, how far it is blurred (both in dp, at a thickness of 1) and how strong it is. */
private class NeonHaze(val width: Float, val spread: Float, val share: Float)

private val NEON_HAZES = listOf(NeonHaze(7f, 6f, 0.55f), NeonHaze(3f, 2.5f, 0.85f))

/**
 * One blurred stroke of a neon line, from [from] to [to] along [y] (pixels): a stroke [NeonHaze.width] wide with round ends, blurred with a spread of [NeonHaze.spread], as the desktop's Skia blur makes it. A blur
 * of a straight line is the blur across it times the blur along it, so it is drawn as the first (a vertical gradient, soft either side of the line) shown through the second (a horizontal gradient, soft at both ends).
 */
private fun DrawScope.drawBlurredStroke(color: Color, haze: NeonHaze, thickness: Float, from: Float, to: Float, y: Float) {
    val width = haze.width * thickness
    val sigma = haze.spread * thickness
    val reach = 3.2f * sigma + width / 2f // past this much less than a percent of the stroke's light is left (dp)
    val reachPx = reach * density
    val left = from - reachPx
    val right = to + reachPx
    val top = y - reachPx
    val bottom = y + reachPx
    val across = (0..ACROSS_STEPS * 2).map { i ->
        val d = (i - ACROSS_STEPS) / ACROSS_STEPS.toFloat() * reach
        i / (ACROSS_STEPS * 2f) to color.copy(alpha = haze.share * blurredStrip(abs(d), width, sigma))
    }
    val along = (0..ALONG_STEPS).map { i ->
        val x = (left + (right - left) * i / ALONG_STEPS) / density // dp
        val start = from / density - width / 2f
        val end = to / density + width / 2f
        i / ALONG_STEPS.toFloat() to Color.Black.copy(alpha = (normalCdf((x - start) / sigma) - normalCdf((x - end) / sigma)).coerceIn(0f, 1f))
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(left, top, right, bottom), Paint())
        drawRect(Brush.verticalGradient(*across.toTypedArray(), startY = top, endY = bottom), topLeft = Offset(left, top), size = Size(right - left, bottom - top))
        // The screen is a little larger than the strokes' box, so that no pixel on the box's edge is left half-covered by it (that showed as a faint line at each end of the glow).
        drawRect(Brush.horizontalGradient(*along.toTypedArray(), startX = left, endX = right), topLeft = Offset(left - 2f, top - 2f), size = Size(right - left + 4f, bottom - top + 4f), blendMode = BlendMode.DstIn)
        canvas.restore()
    }
}

private const val ACROSS_STEPS = 24
private const val ALONG_STEPS = 64

/**
 * A line of [color] neon along the bottom edge, drawn like the desktop's (2026-12-21: "keep it the same as the way it's displayed on the PC"): a crisp tube with a hotter middle, in a soft glow that spills a little below.
 * The desktop blurs two strokes; here each is drawn as the same blur out of plain gradients ([drawBlurredStroke]) — the earlier flat bands gave a harder, narrower glow — and laid, as there, in a layer 12 dp round
 * the button at 90% of the line's strength. [thickness] scales the tube and the glow (the 👾 card's words wear 0.45). With [enabled] false it does nothing.
 */
internal fun Modifier.neonUnderline(enabled: Boolean = true, color: Color = Color.White, strength: () -> Float = { 1f }, thickness: Float = 1f): Modifier = if (!enabled) this else drawBehind {
    val lit = strength()
    if (lit <= 0.01f) return@drawBehind
    val reach = 12.dp.toPx()
    val inset = size.width * 0.14f
    val y = size.height - 1.dp.toPx()
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(-reach, -reach, size.width + reach, size.height + reach), Paint().apply { alpha = 0.9f * lit })
        NEON_HAZES.forEach { haze -> drawBlurredStroke(color, haze, thickness, inset, size.width - inset, y) }
        canvas.restore()
    }
    // The tube: a crisp line with a hotter middle.
    drawLine(color.copy(alpha = 0.95f * lit), Offset(inset, y), Offset(size.width - inset, y), strokeWidth = 2.dp.toPx() * thickness, cap = StrokeCap.Round)
}

/**
 * [lit] (it is the choice in force) stands it up a little and puts a line of [neon] light under it. [flash] lights that line for a moment when it is pressed and lets it fade (the Today button).
 */
@Composable
internal fun GlassButton(
    label: String,
    modifier: Modifier = Modifier,
    neon: Color = Color.White,
    lit: Boolean = false,
    flash: Boolean = false,
    height: Dp = 30.dp,
    description: String = label,
    onClick: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pressed = remember { Animatable(0f) }
    val standing by animateFloatAsState(if (lit) 1f else 0f, tween(180), label = "glass")
    val glow = { maxOf(standing, pressed.value) }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .scale(1f + 0.03f * standing + 0.05f * pressed.value)
            .height(height)
            .neonUnderline(enabled = lit || flash, color = neon, strength = glow)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (lit) 0.18f else 0.10f), Color.White.copy(alpha = if (lit) 0.07f else 0.03f))))
            .border(1.dp, Color.White.copy(alpha = if (lit) 0.28f else 0.14f), shape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (flash) scope.launch {
                    pressed.snapTo(1f)
                    pressed.animateTo(0f, tween(GLASS_FLASH_MS))
                }
                onClick()
            }
            .semantics { role = Role.Button; selected = lit; contentDescription = description }
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = if (lit) 1f else 0.85f), maxLines = 1, softWrap = false)
    }
}

/** The white glow of the date line at the top of the Calendar; the 👾 card's words wear the same. */
internal val HeaderNeonShadow = Shadow(color = Color.White.copy(alpha = 0.85f), blurRadius = 14f)

/** The size of the 👾 card's words, in sp: the date line's writing at a size that fits three of them on a line. The desktop's size (2026-12-21: it was 13 here). */
internal const val NEON_WORD_SP = 14

/** How thick the white line under a [NeonWordButton] is, against the usual neon underline, tube and glow (2026-12-23: thinner; it was 0.7): the desktop's. */
internal const val NEON_WORD_LINE_THICKNESS = 0.45f

/**
 * The date line's writing (bold white in a white glow) at [NEON_WORD_SP], written exactly as the desktop writes it (2026-12-21: "it has a different text font ... keep it the same as the way it's displayed on the PC"):
 * from the theme's headline style, so the line height and the letter spacing are the headline's too — it was a bare style that took the 0.5 sp letter spacing and 24 sp line height of the body text round it.
 */
@Composable
internal fun neonWordStyle(): TextStyle =
    MaterialTheme.typography.headlineSmall.copy(fontSize = NEON_WORD_SP.sp, lineHeight = (NEON_WORD_SP + 4).sp, fontWeight = FontWeight.SemiBold, color = Color.White, shadow = HeaderNeonShadow)

/**
 * A button that is only its words, written like the date at the top of the Calendar (2026-12-14: "keep it ... like the date same text format, but the correct size"): no box round them. [lit] (it is the choice in
 * force) puts a line of white neon under it, the same as under Reference mode. It was bubble writing with a green line for one day (2026-12-13).
 */
@Composable
internal fun NeonWordButton(label: String, modifier: Modifier = Modifier, lit: Boolean = false, description: String = label, onClick: () -> Unit) {
    val standing by animateFloatAsState(if (lit) 1f else 0f, tween(180), label = "word")
    Box(
        modifier = modifier
            .height(30.dp)
            .neonUnderline(enabled = lit, color = Color.White, strength = { standing }, thickness = NEON_WORD_LINE_THICKNESS)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .semantics { role = Role.Button; selected = lit; contentDescription = description }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = neonWordStyle(), maxLines = 1, softWrap = false)
    }
}
