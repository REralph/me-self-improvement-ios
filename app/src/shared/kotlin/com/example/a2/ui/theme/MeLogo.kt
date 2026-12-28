package com.example.a2.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// The app's name as a mark (2026-12-13: "ME ... the M looks like the E and the E looks like the M", in the purple of the 👾, with a neon glow): one shape with three strokes drawn twice — pointing down it is the M,
// turned a quarter it is the E. Plain Compose only, so the phone carries the very same file (only the package line differs).

/** The purple of the mark (the 👾's). */
val MePurple = Color(0xFFB45CFF)

/** The size of one letter and the room between the two, in dp. */
private const val LETTER_DP = 19f
private const val LETTER_GAP_DP = 9f
private const val ROOM_DP = 5f

/** "ME", drawn. */
@Composable
internal fun MeLogo(modifier: Modifier = Modifier) {
    Canvas(modifier.size((LETTER_DP * 2 + LETTER_GAP_DP + ROOM_DP * 2).dp, (LETTER_DP + ROOM_DP * 2).dp).semantics { contentDescription = "ME" }) {
        val side = LETTER_DP.dp.toPx()
        val room = ROOM_DP.dp.toPx()
        translate(room, room) { neonShape(side) }
        // The E is the same shape turned a quarter anticlockwise about its own middle.
        translate(room + side + LETTER_GAP_DP.dp.toPx(), room) { rotate(-90f, androidx.compose.ui.geometry.Offset(side / 2f, side / 2f)) { neonShape(side) } }
    }
}

/** The three-stroke shape in a square of [side] pixels: a rounded bar along the top with a stroke down each end and a shorter one in the middle. */
private fun DrawScope.neonShape(side: Float) {
    val corner = side * 0.3f
    val path = Path().apply {
        moveTo(0f, side)
        lineTo(0f, corner)
        quadraticTo(0f, 0f, corner, 0f)
        lineTo(side - corner, 0f)
        quadraticTo(side, 0f, side, corner)
        lineTo(side, side)
        moveTo(side / 2f, 0f)
        lineTo(side / 2f, side * 0.68f)
    }
    fun line(color: Color, width: Float) = drawPath(path, color, style = Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    line(MePurple.copy(alpha = 0.14f), 9f)
    line(MePurple.copy(alpha = 0.28f), 6.5f)
    line(MePurple.copy(alpha = 0.55f), 4.4f)
    line(MePurple, 3f)
    line(Color.White.copy(alpha = 0.7f), 1f)
}
