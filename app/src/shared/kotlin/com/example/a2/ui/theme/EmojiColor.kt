package com.example.a2.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

// The colour of an emoji's neon (2026-12-13: "a glow to that symbol from the most of that color surface, like the leaf, it will be green"): the emoji is drawn small off screen and the colour that
// covers most of it is picked, then brightened. Plain Compose only, so the phone carries the very same file (only the package line differs).

/** The neon colour of [emoji]: the colour most of it is, or [fallback] for one with hardly any colour in it. Worked out once for each emoji. */
@Composable
fun rememberEmojiColor(emoji: String, fallback: Color = Color.White): Color {
    val measurer = rememberTextMeasurer()
    return remember(emoji) { if (emoji in emojiColors) emojiColors[emoji] else measureEmojiColor(measurer, emoji).also { emojiColors[emoji] = it } } ?: fallback
}

private val emojiColors = HashMap<String, Color?>()

private const val SIDE = 40

private fun measureEmojiColor(measurer: TextMeasurer, emoji: String): Color? = runCatching {
    val image = ImageBitmap(SIDE, SIDE)
    val text = measurer.measure(emoji, TextStyle(fontSize = 26.sp), softWrap = false, maxLines = 1, layoutDirection = LayoutDirection.Ltr, density = Density(1f))
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(SIDE.toFloat(), SIDE.toFloat())) {
        drawText(text, topLeft = Offset((SIDE - text.size.width) / 2f, (SIDE - text.size.height) / 2f))
    }
    val pixels = IntArray(SIDE * SIDE)
    image.readPixels(pixels)
    dominantNeon(pixels)
}.getOrNull()

/** The hue covering the most of [pixels] (ARGB), as a bright neon; null when next to none of them has a colour. */
fun dominantNeon(pixels: IntArray): Color? {
    val weight = FloatArray(12)
    val red = FloatArray(12)
    val green = FloatArray(12)
    val blue = FloatArray(12)
    for (argb in pixels) {
        val a = (argb ushr 24 and 255) / 255f
        val r = (argb ushr 16 and 255) / 255f
        val g = (argb ushr 8 and 255) / 255f
        val b = (argb and 255) / 255f
        val top = maxOf(r, g, b)
        val low = minOf(r, g, b)
        val saturation = if (top <= 0f) 0f else (top - low) / top
        if (a < 0.5f || saturation < 0.3f || top < 0.3f) continue
        val span = top - low
        val hue = when (top) {
            r -> 60f * (((g - b) / span) % 6f)
            g -> 60f * ((b - r) / span + 2f)
            else -> 60f * ((r - g) / span + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val at = (hue / 30f).toInt().coerceIn(0, 11)
        val w = a * saturation * top
        weight[at] += w
        red[at] += r * w
        green[at] += g * w
        blue[at] += b * w
    }
    // A colour that falls on a boundary is split between two slices: each slice is judged with half of its neighbours.
    val best = (0..11).maxBy { weight[it] + 0.5f * (weight[(it + 11) % 12] + weight[(it + 1) % 12]) }
    if (weight[best] < 4f) return null
    val r = red[best] / weight[best]
    val g = green[best] / weight[best]
    val b = blue[best] / weight[best]
    val top = maxOf(r, g, b)
    val low = minOf(r, g, b)
    // Brightened to full and made a little purer, as a neon tube is.
    fun neon(c: Float): Float = ((c - low * 0.45f) / (top - low * 0.45f)).coerceIn(0f, 1f)
    return Color(neon(r), neon(g), neon(b))
}
