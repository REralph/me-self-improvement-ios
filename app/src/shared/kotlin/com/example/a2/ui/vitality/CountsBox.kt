package com.example.a2.ui.vitality

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.theme.NeonGreen
import com.example.a2.vitality.*

// The counts box at the top of the Vitality card (2026-12-22; the rows and their words are in Counts.kt). The same file on the phone and the desktop apart from the package and import lines.

private val CountsShape = RoundedCornerShape(10.dp)

/** The width of the emoji column, and the three headings beside it. */
private val COUNT_EMOJI_WIDTH = 30.dp
private val COUNT_HEADINGS = listOf("SINCE", "DAYS LEFT", "NEXT")

/**
 * The box (this is [refBase].37): a row a habit, told apart by its emoji alone — how long since it was last done (or days in a row), then for the rotation's the days left and the next day it may be done, else its
 * total where it is set to show one. Nothing at all with no [rows].
 */
@Composable
internal fun CountsBox(rows: List<CountRow>, refBase: String, modifier: Modifier = Modifier) {
    if (rows.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val faint = colors.onSurfaceVariant.copy(alpha = 0.75f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .panelRef("$refBase.37", "Counts: since, days left and next")
            .background(Color.White.copy(alpha = 0.04f), CountsShape)
            .border(1.dp, Color.White.copy(alpha = 0.20f), CountsShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.width(COUNT_EMOJI_WIDTH))
            COUNT_HEADINGS.forEach { heading ->
                Text(heading, fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, color = faint, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
            }
        }
        rows.forEach { row ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(row.emoji, fontSize = 18.sp, lineHeight = 22.sp, maxLines = 1, softWrap = false, modifier = Modifier.width(COUNT_EMOJI_WIDTH))
                CountCell(row.sinceText(), row.sinceNote(), if (row.streakDays != null) NeonGreen else colors.onSurface, faint, Modifier.weight(1f))
                val again = row.again
                if (again != null) {
                    val open = if (again.inDays == 0) NeonGreen else colors.onSurface
                    CountCell(row.leftText(), "", open, faint, Modifier.weight(1f))
                    CountCell(row.nextText(), row.nextNote(), open, faint, Modifier.weight(1f))
                } else {
                    Text(row.totalText(), fontSize = 10.sp, lineHeight = 12.sp, color = faint, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.weight(2f))
                }
            }
        }
    }
}

/** One figure of a row, with a small line under it when there is one. */
@Composable
private fun CountCell(figure: String, note: String, color: Color, noteColor: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(figure, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false)
        if (note.isNotEmpty()) Text(note, fontSize = 10.sp, lineHeight = 12.sp, color = noteColor, maxLines = 1, softWrap = false)
    }
}
