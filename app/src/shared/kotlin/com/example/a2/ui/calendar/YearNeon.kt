package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// The Month Overview's squares as neon (2026-11-29, "keep the same format and colours, but make the colour inside each square more neon"), ONE file carried by both apps (the phone's page 0.7 and the desktop's year page): the
// grid, the colours and the numbers are exactly as they were, only each day's square is now a neon TUBE round a see-through middle — a thin crisp tube along the edge with a white-hot hairline inside it, light falling inwards from
// it, and a little glow in the clear space round it, the same make-up as the neon lines on the Calendar's day cells. Plain Compose drawing (no blur filters, no platform classes), so it looks the same on every phone and the desktop's
// tests can draw it. Everything is kept INSIDE the square (clipped to it): a neighbour's glow never washes over a square, and a column of days in a row reads as a string of lit tubes.
//
// Reworked the same evening ("I don't like the black line between the habits when there are several — connect the neon together — and take the middle out, make it transparent"): a day with several habits is now ONE tube, its
// colour running from one habit's to the next's along the way round (no gap, no divider), and the middle of the square is see-through (the first version filled each band with a dim body and a sheen).
//
// Filled in again, for good (2026-12-08, "give it more colour ... instead of those two lines in the middle at each side, fill it up all the way; and when it is half, only get it to the half on one side and half the other side, so that
// even the middle section has the neon effect"): the whole square is now the habit's colour with a light in the middle of it, and the thin lines of 2026-11-30 are gone. Several habits share the square, each lighting its own part.

/** The clear space, in dp, between the tube and the edge of its square — so two days in a row are separate lit tubes, and the glow has a little room. */
const val YEAR_NEON_EDGE_DP = 1.6f

/**
 * The light falling inwards from the tube: ten strokes centred on the tube's edge, widest and faintest first — (width in dp, strength) — so it fades smoothly towards the see-through middle (a few strokes show as rings on a phone's
 * screen). Only the inner half of each shows, so the light reaches 7 dp in at the most. The strengths are worked out so that, laid over each other, the light is 60% at the tube and falls away like a real glow (40% at 1.8 dp in, 20%
 * at 3.5 dp, 4% at 7 dp).
 */
val YEAR_NEON_HAZE: List<Pair<Float, Float>> = listOf(
    14f to 0.040f, 12f to 0.031f, 10f to 0.043f, 8.4f to 0.045f, 7f to 0.059f,
    5.8f to 0.075f, 4.6f to 0.095f, 3.6f to 0.119f, 2.6f to 0.153f, 1.8f to 0.200f,
)

/** The bloom spilling out of the tube into the clear space round it: strokes centred on the tube's edge, widest and faintest first — (width in dp, strength). Kept to about a dp, so it has faded away before the square's own edge cuts it off (a wider one showed as a lit box). */
val YEAR_NEON_BLOOM: List<Pair<Float, Float>> = listOf(2.8f to 0.08f, 1.8f to 0.16f)

/** The tube along the edge: its thickness in dp and how far its colour is brightened toward white (0 = the habit's own colour, 1 = white). */
const val YEAR_NEON_TUBE_DP = 1.7f
const val YEAR_NEON_TUBE_WHITENESS = 0.12f

/** The hot hairline inside the tube, like the white-hot middle of a real neon tube: thickness in dp (never under one pixel) and its whiteness. */
const val YEAR_NEON_CORE_DP = 0.8f
const val YEAR_NEON_CORE_WHITENESS = 0.80f

/** The corners of the tube are rounded by this fraction of its shorter side, never more than [YEAR_NEON_CORNER_MAX_DP]. */
const val YEAR_NEON_CORNER = 0.28f
const val YEAR_NEON_CORNER_MAX_DP = 5f

/** How much of a habit's share the colours of two neighbouring habits blend over, on each side of where they meet. Short (0.14 of a share each way) so a square of two reads as half and half, while the one still runs into the other with no
 * seam or dark line. (It was 0.35 while the middle was see-through; across a filled square so wide a blend turned a third of it muddy.) */
const val YEAR_NEON_BLEND = 0.14f

/** The dark edge round a number, so white writing reads on a lit square of any colour: how wide it spreads (a fraction of the number's own size), how far the habit's colour is taken toward black for it, and how strong it is. */
const val YEAR_NEON_NUMBER_EDGE = 0.30f
const val YEAR_NEON_NUMBER_EDGE_DARKNESS = 0.80f
const val YEAR_NEON_NUMBER_EDGE_ALPHA = 0.95f

/** How much of the habit's colour fills the whole inside of the square, 0 (see-through) to 1 (solid). */
const val YEAR_NEON_FILL = 0.82f

/** The light in the middle of each habit's part of the square (the neon "lamp" behind its number): more of its own colour ADDED on top, so the middle glows brighter without turning pale. */
const val YEAR_NEON_GLOW = 0.42f

/** How far that light reaches from the middle of its part: sideways as a fraction of the part's width, up and down as a fraction of the square's height. */
const val YEAR_NEON_GLOW_WIDE = 0.62f
const val YEAR_NEON_GLOW_TALL = 0.72f

/**
 * What is inside a square's tube besides its number: the habit's colour over the whole of it ([fill]) and a light in the middle of each habit's part ([glow]), so that the middle glows like the rim does. Every square of a table is drawn
 * the same way, whatever it holds.
 */
@Immutable
class YearMiddle(
    val fill: Float = YEAR_NEON_FILL,
    val glow: Float = YEAR_NEON_GLOW,
)

/** One habit's part of a day's square: its colour, and the small number printed in it (null for none). */
class YearBand(val color: Color, val number: Int? = null)

/**
 * How the colours of the habits of one day are laid along the width of its tube, as (position 0..1, colour) stops for a gradient: each habit gets an equal share, holds its own colour in the middle of it and blends into the next
 * habit's over [YEAR_NEON_BLEND] of a share on each side of where they meet — one tube, no gap between the habits. One habit is simply its own colour all the way. Plain numbers, unit-tested.
 */
fun yearTubeStops(colors: List<Color>): List<Pair<Float, Color>> {
    if (colors.isEmpty()) return emptyList()
    val n = colors.size
    val blend = YEAR_NEON_BLEND / n
    return colors.flatMapIndexed { i, color ->
        val start = if (i == 0) 0f else i.toFloat() / n + blend
        val end = if (i == n - 1) 1f else (i + 1).toFloat() / n - blend
        listOf(start to color, end to color)
    }
}

/**
 * One day's square: a neon tube filled with the colour of the habit recorded that day — or, with several, half and half (or in thirds), the colour running from one habit's to the next along its width with no gap (see
 * [yearTubeStops]); nothing at all if there are none (a day with no habit, or a date that doesn't exist). The habits share the width equally, each has a light in the middle of its share, and its [YearBand.number] is printed there in
 * white with a dark edge, sized to fit (see [overviewNumberSizeDp], never above [maxNumberDp]).
 */
@Composable
fun YearNeonSquare(bands: List<YearBand>, modifier: Modifier = Modifier, maxNumberDp: Float = OVERVIEW_NUMBER_MAX_DP, middle: YearMiddle = YearMiddle()) {
    if (bands.isEmpty()) {
        Box(modifier)
        return
    }
    val colors = bands.map { it.color }
    Box(modifier.clipToBounds().drawBehind { drawNeonTube(colors, middle) }) {
        Row(Modifier.fillMaxSize()) {
            bands.forEach { band ->
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    band.number?.let { YearNeonNumber(it, band.color, maxNumberDp) }
                }
            }
        }
    }
}

/**
 * Draws one day's square into the area it is called on ([YEAR_NEON_EDGE_DP] in from the edges): the bloom in the clear space round it, the colour filling it, the light falling inwards from the rim and the light in the middle of each
 * habit's part, then the tube itself and the white-hot hairline inside it — all in the colours of [colors] laid along the width (see [yearTubeStops]).
 */
internal fun DrawScope.drawNeonTube(colors: List<Color>, middle: YearMiddle = YearMiddle()) {
    val stops = yearTubeStops(colors)
    if (stops.isEmpty()) return
    val edge = YEAR_NEON_EDGE_DP.dp.toPx()
    val width = size.width - 2f * edge
    val height = size.height - 2f * edge
    fun brush(whiteness: Float, from: Float, to: Float) =
        Brush.horizontalGradient(*stops.map { (position, color) -> position to lerp(color, Color.White, whiteness) }.toTypedArray(), startX = from, endX = to)
    if (width < 3f || height < 3f) { // too small for a tube: the plain colours
        drawRect(brush(0f, 0f, size.width))
        return
    }
    val topLeft = Offset(edge, edge)
    val area = Size(width, height)
    val corner = minOf(minOf(width, height) * YEAR_NEON_CORNER, YEAR_NEON_CORNER_MAX_DP.dp.toPx())
    val radius = CornerRadius(corner)
    val plain = brush(0f, edge, edge + width)
    // The bloom first (outside the tube, in the clear space round it).
    for ((strokeWidth, strength) in YEAR_NEON_BLOOM) {
        drawRoundRect(brush = plain, topLeft = topLeft, size = area, cornerRadius = radius, alpha = strength, style = Stroke(strokeWidth.dp.toPx()))
    }
    // Inside the tube: the colour that fills it, the light falling inwards from the rim (the half of each stroke outside the tube is clipped away) and the light in the middle of each habit's part.
    val shape = Path().apply { addRoundRect(RoundRect(Rect(topLeft, area), radius)) }
    val tube = YEAR_NEON_TUBE_DP.dp.toPx()
    clipPath(shape) {
        if (middle.fill > 0f) drawRoundRect(brush = plain, topLeft = topLeft, size = area, cornerRadius = radius, alpha = middle.fill)
        for ((strokeWidth, strength) in YEAR_NEON_HAZE) {
            drawRoundRect(brush = plain, topLeft = topLeft, size = area, cornerRadius = radius, alpha = strength, style = Stroke(strokeWidth.dp.toPx()))
        }
        drawMiddleGlow(middle, colors, topLeft, area)
    }
    // The tube along the edge, and the white-hot hairline inside it.
    val inner = Offset(topLeft.x + tube / 2f, topLeft.y + tube / 2f)
    val innerArea = Size(width - tube, height - tube)
    val innerRadius = CornerRadius(maxOf(corner - tube / 2f, 0f))
    drawRoundRect(brush = brush(YEAR_NEON_TUBE_WHITENESS, edge, edge + width), topLeft = inner, size = innerArea, cornerRadius = innerRadius, style = Stroke(tube))
    drawRoundRect(brush = brush(YEAR_NEON_CORE_WHITENESS, edge, edge + width), topLeft = inner, size = innerArea, cornerRadius = innerRadius, style = Stroke(maxOf(YEAR_NEON_CORE_DP.dp.toPx(), 1f)))
}

/**
 * The light in the middle of each habit's part of a square (see [YearMiddle.glow]): an oval of the habit's colour added on top of the fill (so it brightens, as light does, instead of covering it), strongest at the centre of the part
 * and gone before it reaches much beyond it, so two habits side by side stay half and half.
 */
private fun DrawScope.drawMiddleGlow(middle: YearMiddle, colors: List<Color>, topLeft: Offset, area: Size) {
    if (middle.glow <= 0f) return
    val part = area.width / colors.size
    val tall = area.height * YEAR_NEON_GLOW_TALL
    val wide = part * YEAR_NEON_GLOW_WIDE
    colors.forEachIndexed { i, color ->
        val centre = Offset(topLeft.x + part * (i + 0.5f), topLeft.y + area.height / 2f)
        val light = Brush.radialGradient(
            0f to color.copy(alpha = middle.glow),
            0.5f to color.copy(alpha = middle.glow * 0.55f),
            1f to color.copy(alpha = 0f),
            center = centre,
            radius = tall,
        )
        // Drawn as a circle and stretched sideways into an oval that suits the part's shape.
        scale(scaleX = wide / tall, scaleY = 1f, pivot = centre) { drawCircle(brush = light, radius = tall, center = centre, blendMode = BlendMode.Plus) }
    }
}

/** A band's number: white, bold, in the middle, with a dark edge of the band's colour so it reads on the lit square; sized to fit the band so it never spills (see [overviewNumberSizeDp]). */
@Composable
private fun YearNeonNumber(value: Int, color: Color, maxNumberDp: Float) {
    val text = value.toString()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val sizeDp = overviewNumberSizeDp(maxWidth.value, maxHeight.value, text.length, maxNumberDp)
        val size = with(density) { sizeDp.dp.toSp() }
        val style = TextStyle(
            fontSize = size,
            lineHeight = size,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            shadow = Shadow(color = lerp(color, Color.Black, YEAR_NEON_NUMBER_EDGE_DARKNESS).copy(alpha = YEAR_NEON_NUMBER_EDGE_ALPHA), offset = Offset.Zero, blurRadius = with(density) { (sizeDp * YEAR_NEON_NUMBER_EDGE).dp.toPx() }),
        )
        // Written twice, one on the other: a single dark edge is too faint to lift white writing off a light colour.
        repeat(2) { Text(text = text, color = Color.White, style = style, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip) }
    }
}
