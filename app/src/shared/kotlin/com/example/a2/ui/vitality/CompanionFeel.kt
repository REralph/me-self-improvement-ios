package com.example.a2.ui.vitality

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.vitality.Feeling
import com.example.a2.vitality.FeelingEffect
import com.example.a2.vitality.FeelingWord
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// How he feels, drawn (2026-12-07; the rules are in CompanionFeelings.kt): an effect round him for each thing recorded that day — behind him or over him — and the words that pop up round him. Plain
// Compose with no Android classes; the same file on the phone and the desktop apart from the package and import lines.

/** The effects are drawn from a clock that goes round in this many seconds, so each one's speed is a whole number of turns in it (no jump where it starts again). */
internal const val FEEL_LOOP_SECONDS = 4f

private const val TWO_PI = (2.0 * PI).toFloat()

/** The colours of the rainbow lights, and where each one sits (as fractions of his square): down both sides, not in a ring. */
private val RAINBOW_LIGHTS = listOf(
    Color(0xFFFF4D6D) to Offset(0.16f, 0.28f),
    Color(0xFFFFB84D) to Offset(0.84f, 0.22f),
    Color(0xFFFFF04D) to Offset(0.10f, 0.62f),
    Color(0xFF4DFF88) to Offset(0.90f, 0.56f),
    Color(0xFF4DC3FF) to Offset(0.24f, 0.86f),
    Color(0xFFB04DFF) to Offset(0.76f, 0.84f),
)

/** What goes BEHIND him: the soft colour, the haze, the rainbow lights, the breathing light. No circles round him (2026-12-09). [t] is in seconds, round [FEEL_LOOP_SECONDS]. */
internal fun DrawScope.drawFeelingsBehind(feelings: List<Feeling>, t: Float) {
    val box = size.minDimension
    val middle = center
    feelings.forEach { feeling ->
        val color = Color(feeling.colorArgb)
        when (feeling.effect) {
            FeelingEffect.CLEAR, FeelingEffect.HALO -> glow(color, middle, box * 0.50f, 0.30f)
            FeelingEffect.DIM -> glow(color, Offset(middle.x, box * 0.82f), box * 0.46f, 0.34f)
            FeelingEffect.HAZE -> repeat(4) { i ->
                val turn = TWO_PI * (t / FEEL_LOOP_SECONDS) + i * TWO_PI / 4f
                glow(color, Offset(box * (0.5f + 0.30f * cos(turn)), box * (0.62f + 0.14f * sin(turn))), box * 0.26f, 0.34f)
            }
            FeelingEffect.MOTES -> glow(color, middle, box * 0.46f, 0.26f)
            FeelingEffect.RAINBOW -> RAINBOW_LIGHTS.forEachIndexed { i, (colour, at) ->
                val drift = TWO_PI * (t / FEEL_LOOP_SECONDS) + i * 1.9f
                glow(colour, Offset(box * (at.x + 0.04f * cos(drift)), box * (at.y + 0.04f * sin(drift))), box * 0.20f, 0.40f + 0.18f * sin(drift))
            }
            // Meditating: a slow breath of light behind him.
            FeelingEffect.RINGS -> {
                val breath = 0.5f + 0.5f * sin(TWO_PI * (t / FEEL_LOOP_SECONDS))
                glow(color, middle, box * (0.36f + 0.14f * breath), 0.28f + 0.30f * breath)
            }
            FeelingEffect.SPARKS, FeelingEffect.BUBBLES, FeelingEffect.ARCS -> {}
        }
    }
}

/** What goes OVER him (kept to the sides and the edges, clear of his face): the motes, the sparks, the bubbles, the stretching arcs, the clear day's twinkles. */
internal fun DrawScope.drawFeelingsOver(feelings: List<Feeling>, t: Float) {
    val box = size.minDimension
    val turn = t / FEEL_LOOP_SECONDS
    feelings.forEach { feeling ->
        val color = Color(feeling.colorArgb)
        when (feeling.effect) {
            FeelingEffect.CLEAR -> listOf(0.14f to 0.24f, 0.86f to 0.34f, 0.18f to 0.72f, 0.82f to 0.76f).forEachIndexed { i, (x, y) ->
                val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(TWO_PI * (2f * turn) + i * 1.7f))
                sparkle(Offset(box * x, box * y), box * 0.040f, Color.White.copy(alpha = twinkle))
            }
            FeelingEffect.MOTES -> repeat(10) { i ->
                val up = (turn + i * 0.1f) % 1f
                val x = if (i % 2 == 0) 0.08f + 0.03f * (i % 5) else 0.92f - 0.03f * (i % 5)
                drawCircle(color.copy(alpha = 0.95f * sin(PI.toFloat() * up).coerceAtLeast(0.15f)), radius = box * (0.016f + 0.007f * (i % 3)), center = Offset(box * x + box * 0.02f * sin(TWO_PI * up + i), box * (0.94f - 0.82f * up)))
            }
            FeelingEffect.SPARKS -> listOf(0.12f to 0.46f, 0.88f to 0.52f, 0.16f to 0.20f, 0.84f to 0.82f, 0.14f to 0.84f).forEachIndexed { i, (x, y) ->
                val pop = (2f * turn + i * 0.2f) % 1f
                sparkle(Offset(box * x, box * y), box * (0.025f + 0.035f * sin(PI.toFloat() * pop)), color.copy(alpha = 0.35f + 0.65f * sin(PI.toFloat() * pop)))
            }
            FeelingEffect.BUBBLES -> repeat(7) { i ->
                val up = (turn + i / 7f) % 1f
                val x = if (i % 2 == 0) 0.10f + 0.02f * i else 0.90f - 0.02f * i
                drawCircle(color.copy(alpha = 0.9f * (1f - up * up)), radius = box * (0.022f + 0.008f * (i % 3)), center = Offset(box * x + box * 0.015f * sin(TWO_PI * 2f * up + i), box * (0.92f - 0.70f * up)), style = Stroke(1.4.dp.toPx()))
            }
            FeelingEffect.ARCS -> {
                val lift = 18f * sin(TWO_PI * turn)
                val corner = Offset(box * 0.04f, box * 0.14f)
                val across = Size(box * 0.92f, box * 0.80f)
                drawArc(color, startAngle = 160f - lift, sweepAngle = 44f, useCenter = false, topLeft = corner, size = across, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
                drawArc(color, startAngle = -24f + lift, sweepAngle = 44f, useCenter = false, topLeft = corner, size = across, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            }
            FeelingEffect.HAZE -> repeat(3) { i ->
                val drift = (turn + i / 3f) % 1f
                glow(color, Offset(box * (0.12f + 0.76f * drift), box * (0.86f - 0.05f * i)), box * 0.16f, 0.30f * sin(PI.toFloat() * drift).coerceAtLeast(0.2f))
            }
            FeelingEffect.HALO, FeelingEffect.DIM, FeelingEffect.RAINBOW, FeelingEffect.RINGS -> {}
        }
    }
}

private fun DrawScope.glow(color: Color, at: Offset, radius: Float, alpha: Float) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = at, radius = radius), radius = radius, center = at)
}

private fun DrawScope.sparkle(at: Offset, s: Float, color: Color) {
    val p = Path().apply {
        moveTo(at.x, at.y - s)
        lineTo(at.x + s * 0.28f, at.y - s * 0.28f)
        lineTo(at.x + s, at.y)
        lineTo(at.x + s * 0.28f, at.y + s * 0.28f)
        lineTo(at.x, at.y + s)
        lineTo(at.x - s * 0.28f, at.y + s * 0.28f)
        lineTo(at.x - s, at.y)
        lineTo(at.x - s * 0.28f, at.y - s * 0.28f)
        close()
    }
    drawPath(p, color)
}

// ---- the words ----

/**
 * A word's whole life, how often a new one pops up (long enough to watch him act it, 2026-12-09, while the one before it is still fading), and the height of the space round him they pop up in.
 */
internal const val WORD_MS = 3600
internal const val WORD_EVERY_MS = 2400
internal const val WORD_STAGE_DP = 144

/** The most words about him at once. */
internal const val WORDS_AT_ONCE = (WORD_MS + WORD_EVERY_MS - 1) / WORD_EVERY_MS

/** The parts of a word's life: popped up by the first, full until the second, fading from there to the end. */
private const val WORD_POPPED = 0.09f
private const val WORD_FADING = 0.28f

/** Where in its life a word stands when nothing moves: fully there. */
private const val WORD_STILL = 0.2f

/** How bright a word is at [p] (0 to 1) of its life: up at once, full for a moment, then a long slow fade to nothing. */
internal fun wordAlpha(p: Float): Float = when {
    p <= 0f || p >= 1f -> 0f
    p < WORD_POPPED -> p / WORD_POPPED
    p < WORD_FADING -> 1f
    else -> (1f - p) / (1f - WORD_FADING)
}

/** How big it is: it pops from small to its size and stays that size while it fades — it does not zoom back (2026-12-08). */
internal fun wordScale(p: Float): Float {
    val toGo = 1f - (p / WORD_POPPED).coerceIn(0f, 1f)
    return 1f - 0.6f * toGo * toGo
}

/** A place round him: on his left or his right, how far below (above, when negative) his middle, and how far out from him, in dp. */
internal data class WordSpot(val left: Boolean, val down: Int, val out: Int)

/** The places, taken in turn. The upper left and the lower right stand further out, clear of the small pictures of him ("week ago", "could be") in those corners. */
internal val WORD_SPOTS = listOf(
    WordSpot(left = false, down = -40, out = 0),
    WordSpot(left = true, down = 24, out = 6),
    WordSpot(left = true, down = -34, out = 14),
    WordSpot(left = false, down = 36, out = 14),
    WordSpot(left = false, down = -2, out = 14),
    WordSpot(left = true, down = -4, out = 16),
)

/** Where the [n]th word to pop up goes, with [count] words to say: the places in turn, moved one on each time the words come round, so a word is not always in the same place and no two about at once share one. */
internal fun wordSpot(n: Int, count: Int): WordSpot = WORD_SPOTS[(n + n / count.coerceAtLeast(1)) % WORD_SPOTS.size]

private const val HIM = "him"

/**
 * Him with the words for how he feels popping up round him (2026-12-08: "different words popping up around the emoji, then slowly fading away — it doesn't go back, it just fades away"): each pops up beside him, the next
 * in another place while the last is still going, and each fades out where it is. [him] is in the middle of the space, which is as wide as it is given and [WORD_STAGE_DP] high, and is told the word being said — the
 * newest — so that he can act it out. Without [animate] the first words are simply there, and the first of them is the one being said.
 */
@Composable
internal fun WordsAround(words: List<FeelingWord>, animate: Boolean, modifier: Modifier = Modifier, him: @Composable (saying: FeelingWord?) -> Unit) {
    var elapsed by remember(words) { mutableLongStateOf(0L) }
    if (animate && words.isNotEmpty()) {
        LaunchedEffect(words) {
            val start = withFrameMillis { it }
            while (true) withFrameMillis { elapsed = it - start }
        }
    }
    // The number of the newest word. It changes only when the next one pops up, so the card is not rebuilt on every frame.
    val newest by remember(words) { derivedStateOf { (elapsed / WORD_EVERY_MS).toInt() } }
    val showing = when {
        words.isEmpty() -> emptyList()
        animate -> (maxOf(0, newest - WORDS_AT_ONCE + 1)..newest).toList()
        else -> (0 until minOf(words.size, WORDS_AT_ONCE)).toList()
    }
    val saying = if (words.isEmpty()) null else words[(if (animate) newest else 0) % words.size]
    Layout(
        modifier = modifier.height(WORD_STAGE_DP.dp),
        content = {
            Box(Modifier.layoutId(HIM)) { him(saying) }
            showing.forEach { n ->
                key(n) {
                    val word = words[n % words.size]
                    val spot = wordSpot(n, words.size)
                    val color = Color(word.colorArgb)
                    Text(
                        word.word,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        style = TextStyle(shadow = Shadow(color.copy(alpha = 0.85f), blurRadius = 16f)),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.layoutId(spot).graphicsLayer {
                            val p = if (animate) (elapsed - n * WORD_EVERY_MS.toLong()).toFloat() / WORD_MS else WORD_STILL
                            alpha = wordAlpha(p)
                            scaleX = wordScale(p)
                            scaleY = wordScale(p)
                            transformOrigin = TransformOrigin(if (spot.left) 1f else 0f, 0.5f) // it pops out of him
                        },
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val figure = measurables.first { it.layoutId == HIM }.measure(Constraints())
        val placed = measurables.mapNotNull { m -> (m.layoutId as? WordSpot)?.let { it to m.measure(Constraints()) } }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else figure.width * 3
        val height = constraints.maxHeight
        layout(width, height) {
            val start = (width - figure.width) / 2
            figure.place(start, (height - figure.height) / 2)
            placed.forEach { (spot, word) ->
                val out = spot.out.dp.roundToPx()
                val x = if (spot.left) start - out - word.width else start + figure.width + out
                val y = height / 2 + spot.down.dp.roundToPx() - word.height / 2
                word.place(x.coerceIn(0, maxOf(0, width - word.width)), y.coerceIn(0, maxOf(0, height - word.height)))
            }
        }
    }
}
