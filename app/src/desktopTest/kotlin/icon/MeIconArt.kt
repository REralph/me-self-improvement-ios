package icon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asSkiaPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.PaintMode
import org.jetbrains.skia.PaintStrokeCap
import org.jetbrains.skia.PaintStrokeJoin
import org.jetbrains.skia.Rect

// The app's icon picture (2026-12-13: "an M ... reflected on the bottom half, so it looks like kind of an 8 ... two Ms", the black hole sinking in made bigger, more purple, neon, a white neon rim to the hole).
// Drawn here, so `gradlew renderIcon` writes the same picture for the PC and the phone. The canvas is an Android adaptive icon's 108 dp layer at 4× (432 px); only the middle 288 px shows.

/** The side of the icon picture, in pixels. */
internal const val ICON_ART_SIZE = 432

private val ArtPurple = Color(0xFFB45CFF)
private val ArtViolet = Color(0xFF7C3AED)
private val ArtLilac = Color(0xFFDCC8FF)
private val HoleDark = Color(0xFF06030F)

private const val CENTRE_X = 216f
private const val WAIST_Y = 194f // where the two Ms join
private const val HOLE_Y = 308f
private const val HOLE_RX = 118f
private const val HOLE_RY = 40f
private const val CORE_RX = 46f
private const val CORE_RY = 17f

/** The picture, filling the space it is given (meant to be [ICON_ART_SIZE] square at density 1). */
@Composable
internal fun MeIconForeground() {
    Canvas(Modifier.fillMaxSize()) { meIcon() }
}

private fun paint(color: Color, width: Float? = null, blur: Float = 0f): Paint = Paint().apply {
    isAntiAlias = true
    this.color = color.toArgb()
    if (width != null) {
        mode = PaintMode.STROKE
        strokeWidth = width
        strokeCap = PaintStrokeCap.ROUND
        strokeJoin = PaintStrokeJoin.ROUND
    }
    if (blur > 0f) maskFilter = MaskFilter.makeBlur(FilterBlurMode.NORMAL, blur)
}

private fun DrawScope.stroke(path: Path, color: Color, width: Float, blur: Float = 0f) =
    drawIntoCanvas { it.nativeCanvas.drawPath(path.asSkiaPath(), paint(color, width, blur)) }

private fun DrawScope.oval(rx: Float, ry: Float, cy: Float, color: Color, width: Float? = null, blur: Float = 0f) =
    drawIntoCanvas { it.nativeCanvas.drawOval(Rect(CENTRE_X - rx, cy - ry, CENTRE_X + rx, cy + ry), paint(color, width, blur)) }

private fun DrawScope.arc(rx: Float, ry: Float, start: Float, sweep: Float, color: Color, width: Float, blur: Float = 0f) =
    drawIntoCanvas { it.nativeCanvas.drawArc(CENTRE_X - rx, HOLE_Y - ry, CENTRE_X + rx, HOLE_Y + ry, start, sweep, false, paint(color, width, blur)) }

/**
 * The top M ([down] false) or its mirror image, the W below ([down] true): straight strokes up to two rounded peaks with a V between them, the outer sides bellying out and drawing in to a narrow waist, where the two
 * meet — so together they are an 8.
 */
private fun em(down: Boolean): Path {
    val s = if (down) -1f else 1f
    fun x(v: Float) = CENTRE_X + v
    fun y(v: Float) = WAIST_Y + v * s
    return Path().apply {
        moveTo(x(-9f), y(0f))
        cubicTo(x(-28f), y(-14f), x(-74f), y(-22f), x(-76f), y(-58f))
        lineTo(x(-74f), y(-92f))
        quadraticTo(x(-70f), y(-112f), x(-52f), y(-101f))
        lineTo(x(-8f), y(-48f))
        quadraticTo(x(0f), y(-39f), x(8f), y(-48f))
        lineTo(x(52f), y(-101f))
        quadraticTo(x(70f), y(-112f), x(74f), y(-92f))
        lineTo(x(76f), y(-58f))
        cubicTo(x(74f), y(-22f), x(28f), y(-14f), x(9f), y(0f))
    }
}

/** The two short strokes across the waist, so the eye runs round the 8. */
private fun waist(): Path = Path().apply {
    moveTo(CENTRE_X - 9f, WAIST_Y)
    lineTo(CENTRE_X + 9f, WAIST_Y)
}

private fun DrawScope.neonTube(path: Path) {
    stroke(path, ArtViolet.copy(alpha = 0.55f), 24f, 12f)
    stroke(path, ArtPurple.copy(alpha = 0.85f), 14f, 5f)
    stroke(path, ArtLilac, 8f, 1f)
    stroke(path, Color.White, 3f)
}

private fun DrawScope.meIcon() {
    val random = Random(13)
    // A soft purple light behind everything.
    oval(132f, 120f, 214f, ArtViolet.copy(alpha = 0.16f), blur = 40f)
    oval(HOLE_RX + 8f, HOLE_RY + 10f, HOLE_Y, ArtPurple.copy(alpha = 0.30f), blur = 18f)

    // The disk the hole drags round itself: thin arcs, white near the hole, purple and violet further out.
    repeat(58) { i ->
        val t = i / 57f
        val rx = CORE_RX + 6f + (HOLE_RX - CORE_RX - 6f) * t
        val ry = rx * (HOLE_RY / HOLE_RX)
        val colour = if (t < 0.5f) lerp(Color.White, ArtPurple, t * 2f) else lerp(ArtPurple, ArtViolet, (t - 0.5f) * 2f)
        val start = random.nextFloat() * 360f
        val sweep = 60f + random.nextFloat() * 190f
        arc(rx, ry, start, sweep, colour.copy(alpha = 0.92f - 0.5f * t), 2.8f - 1.6f * t, if (i % 7 == 0) 2.5f else 0f)
    }
    // Spiral arms falling in.
    repeat(12) { k ->
        val from = k * 30f * (Math.PI / 180.0).toFloat()
        fun px(r: Float, a: Float) = CENTRE_X + r * cos(a)
        fun py(r: Float, a: Float) = HOLE_Y + r * (HOLE_RY / HOLE_RX) * sin(a)
        val arm = Path().apply {
            moveTo(px(HOLE_RX - 6f, from), py(HOLE_RX - 6f, from))
            cubicTo(px(96f, from + 0.7f), py(96f, from + 0.7f), px(68f, from + 1.3f), py(68f, from + 1.3f), px(CORE_RX, from + 1.9f), py(CORE_RX, from + 1.9f))
        }
        stroke(arm, ArtLilac.copy(alpha = 0.55f), 1.5f, 0.8f)
    }

    // The two Ms, the lower one reaching down into the hole.
    neonTube(em(down = true))
    neonTube(em(down = false))
    neonTube(waist())
    // Where they join.
    drawIntoCanvas { it.nativeCanvas.drawCircle(CENTRE_X, WAIST_Y, 7f, paint(Color.White, blur = 6f)) }

    // The hole itself: dark, with a white neon rim, swallowing the foot of the lower M.
    oval(CORE_RX, CORE_RY, HOLE_Y, HoleDark.copy(alpha = 0.93f), blur = 1.5f)
    oval(CORE_RX + 2f, CORE_RY + 1f, HOLE_Y, Color.White.copy(alpha = 0.85f), 13f, 9f)
    oval(CORE_RX, CORE_RY, HOLE_Y, Color.White, 4.5f, 1.6f)
    oval(CORE_RX, CORE_RY, HOLE_Y, Color.White, 2f)
    oval(CORE_RX * 0.62f, CORE_RY * 0.55f, HOLE_Y + 3f, ArtViolet.copy(alpha = 0.75f), 3f, 2f)
    oval(CORE_RX * 0.34f, CORE_RY * 0.3f, HOLE_Y + 5f, Color.Black, blur = 1f)

    // Light pulled off the lower M into the hole.
    listOf(-70f, -52f, -30f, 30f, 52f, 70f).forEach { dx ->
        val y0 = WAIST_Y + if (kotlin.math.abs(dx) > 60f) 80f else 70f
        val stream = Path().apply {
            moveTo(CENTRE_X + dx, y0)
            cubicTo(CENTRE_X + dx * 0.95f, HOLE_Y - 10f, CENTRE_X + dx * 0.45f, HOLE_Y + 8f, CENTRE_X + dx * 0.08f, HOLE_Y + 3f)
        }
        stroke(stream, ArtPurple.copy(alpha = 0.55f), 4f, 3f)
        stroke(stream, Color.White.copy(alpha = 0.7f), 1.2f)
    }
    // The front edge of the disk, over the streams.
    repeat(12) {
        val rx = 58f + random.nextFloat() * 56f
        arc(rx, rx * (HOLE_RY / HOLE_RX), 12f + random.nextFloat() * 70f, 40f + random.nextFloat() * 70f, lerp(Color.White, ArtPurple, random.nextFloat()).copy(alpha = 0.8f), 1.8f)
    }

    // Sparks drifting round, most of them near the hole.
    repeat(90) { i ->
        val near = i % 3 != 0
        val angle = random.nextFloat() * 6.2832f
        val reach = if (near) 56f + random.nextFloat() * 74f else 70f + random.nextFloat() * 62f
        val x = CENTRE_X + reach * cos(angle)
        val y = if (near) HOLE_Y + reach * 0.45f * sin(angle) - random.nextFloat() * 36f else 200f + reach * sin(angle)
        val size = 0.7f + random.nextFloat() * 1.7f
        val colour = lerp(Color.White, ArtPurple, random.nextFloat())
        drawIntoCanvas {
            it.nativeCanvas.drawCircle(x, y, size * 2.2f, paint(colour.copy(alpha = 0.35f), blur = 2.5f))
            it.nativeCanvas.drawCircle(x, y, size, paint(colour.copy(alpha = 0.9f)))
        }
    }
}
