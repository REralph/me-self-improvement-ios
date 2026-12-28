package com.example.a2.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// The standard way an emoji is a button (2026-12-13: "the neon light should go around the character with a glow", as round the phone at the top): just the emoji — no box, no circle — and while it is on, a tube of
// neon that follows its own shape, with a soft haze round that. The shape is the emoji itself, drawn again behind it, spread a little, tinted and blurred, so the emoji on top keeps its own colours. Plain Compose
// only, so the phone carries the very same file (only the package line differs); a test compares the two.

/** How far the bright rim stands out from the emoji, and how soft its edge is, in dp. */
const val NEON_RIM_DP = 1.5f
const val NEON_RIM_BLUR_DP = 1.5f

/** How far the haze round the rim reaches, in dp, and how strong it is. */
const val NEON_HAZE_DP = 7f
const val NEON_HAZE_ALPHA = 0.9f

/** While [lit], a neon outline of [color] round whatever this draws (an emoji), following its shape; nothing at all while it is not lit. */
fun Modifier.emojiGlow(lit: Boolean, color: Color): Modifier = if (!lit) this else composed {
    val haze = rememberGraphicsLayer()
    val rim = rememberGraphicsLayer()
    drawWithContent {
        val pad = (NEON_HAZE_DP * 2).dp.toPx().roundToInt()
        neonLayer(haze, pad, NEON_RIM_DP.dp.toPx() * 1.6f, NEON_HAZE_DP.dp.toPx(), color, NEON_HAZE_ALPHA)
        neonLayer(rim, pad, NEON_RIM_DP.dp.toPx(), NEON_RIM_BLUR_DP.dp.toPx(), color, 1f)
        drawContent()
    }
}

/** The eight ways the shape is nudged to stand out from under itself. */
private val NUDGES = listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f, -0.7f to -0.7f, 0.7f to -0.7f, -0.7f to 0.7f, 0.7f to 0.7f)

/** Records the content, spread by [reach] pixels, into [layer], tints it [color], blurs it by [blur] and draws it behind what comes next. */
private fun ContentDrawScope.neonLayer(layer: GraphicsLayer, pad: Int, reach: Float, blur: Float, color: Color, strength: Float) {
    val content = this
    layer.record(IntSize(size.width.roundToInt() + pad * 2, size.height.roundToInt() + pad * 2)) {
        NUDGES.forEach { (x, y) -> translate(pad + x * reach, pad + y * reach) { content.drawContent() } }
    }
    layer.colorFilter = ColorFilter.tint(color)
    layer.renderEffect = BlurEffect(blur, blur, TileMode.Decal)
    layer.alpha = strength
    translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(layer) }
}
