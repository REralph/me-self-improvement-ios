package com.example.a2.ui.vitality

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.theme.NeonGreen
import com.example.a2.ui.theme.emojiGlow
import com.example.a2.vitality.*

// Where the rotation is (2026-12-07): this month and the six after it — each the emoji of what it is for, this one glowing — the days used this month against the limit, in a word how it is going, anything done
// that is not this month's, and when each kind comes round again. NOT SHOWN since 2026-12-09 (it stood at the top of the Vitality card and the user asked for it not to be displayed); kept so that it can be put
// back. The rules are in Rotation.kt; the same file on the phone and the desktop apart from the package and import lines.

private val RotationAmber = Color(0xFFF2C94C)

/** The most dots the days-used row draws. */
private const val ROTATION_DOTS = 8

/** The panel (this is [refBase].35): [board] is where the rotation is today. */
@Composable
internal fun RotationPanel(board: RotationBoard, refBase: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val tone = when (board.verdict) {
        RotationVerdict.ON_PLAN -> NeonGreen
        RotationVerdict.AT_LIMIT -> RotationAmber
        RotationVerdict.OVER, RotationVerdict.OFF_PLAN -> DamageRed
    }
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 10.dp).panelRef("$refBase.35", "Rotation"), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(board.heading(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.panelRef("$refBase.35.1", "Rotation: this month"))
        Row(modifier = Modifier.fillMaxWidth().panelRef("$refBase.35.2", "Rotation: the months")) {
            board.months.forEachIndexed { i, month ->
                val current = i == 0
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.size(30.dp).emojiGlow(current, Color(month.colorArgb)), contentAlignment = Alignment.Center) {
                        Text(month.emoji, fontSize = if (current) 19.sp else 14.sp, lineHeight = 21.sp, maxLines = 1, softWrap = false, modifier = Modifier.alpha(if (current) 1f else 0.62f))
                    }
                    Text(
                        month.label(),
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = if (current) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().panelRef("$refBase.35.3", "Rotation: days used"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!board.now.kind.isRest) RotationDots(board.used, board.limit, Color(board.now.colorArgb))
            Text(board.countLine(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(board.verdictText(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tone, maxLines = 1, softWrap = false, modifier = Modifier.panelRef("$refBase.35.4", "Rotation: how it is going"))
        }
        board.strays.forEach { Text(it.text(), style = MaterialTheme.typography.labelSmall, color = DamageRed) }
        if (!board.hasHabit) Text("No ${board.now.kind.word} habit yet — add one on the phone to record it.", style = MaterialTheme.typography.labelSmall, color = RotationAmber)
        Text(board.nextText(), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, modifier = Modifier.panelRef("$refBase.35.5", "Rotation: what comes next"))
    }
}

/** A dot for each day of the limit, filled as they are used; a day over it is red. */
@Composable
private fun RotationDots(used: Int, limit: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(maxOf(used, limit).coerceAtMost(ROTATION_DOTS)) { i ->
            val over = i >= limit
            val fill = when {
                over -> DamageRed
                i < used -> color
                else -> Color.Transparent
            }
            Box(modifier = Modifier.size(9.dp).background(fill, CircleShape).border(1.dp, if (over) DamageRed else color, CircleShape))
        }
    }
}
