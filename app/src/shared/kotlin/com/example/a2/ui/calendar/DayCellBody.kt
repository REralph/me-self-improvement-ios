package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.vitality.dayTotalColour
import com.example.a2.vitality.CellPoints

// What is written inside one day of the month grid (2026-11-27): the day number at the top left, the day's task and event emoji at the top right (under the day's points, from 2026-11-30), and the shift's times underneath on the left. Where the habit dots used to
// sit there are no dots any more — the day's habits are two lines of neon down its left and right edges (ui/theme/HabitNeon.kt), so the middle is left to the words. Plain Compose with no Android classes, so the desktop
// project can draw it at phone size in its tests; the frame, the fill and the neon are put round it by CalendarDayCell (MonthCalendarDesign.kt).

/** One emoji on a day: [done] means full colour, otherwise it is shaded (still to do). */
data class DayEmoji(val emoji: String, val done: Boolean)

/** How faint an emoji is drawn while what it stands for is not done yet (the desktop's strength: 75% since 2026-12-22; it was 33.6%). */
const val SHADED_EMOJI_ALPHA = 0.75f

/** How many emoji a month cell has room for; a day with more shows the first one and "+n". */
const val MAX_CELL_EMOJI = 2

/** What a month cell shows of [emojis]: at most [MAX_CELL_EMOJI] entries — the first ones, or the first one and "+n" for the rest. */
fun cellEmojiLine(emojis: List<DayEmoji>): List<String> = when {
    emojis.size <= MAX_CELL_EMOJI -> emojis.map { it.emoji }
    else -> listOf(emojis.first().emoji, "+${emojis.size - 1}")
}

/** How far in from the cell's left and right edges its words start, leaving room for the neon lines at the edges. */
internal val DAY_CELL_SIDE_PADDING: Dp = 6.5.dp

/** A cell narrower than this (a small phone) has no room for a second emoji beside the shift's times: only the first is drawn. */
internal val DAY_CELL_TIGHT_WIDTH: Dp = 47.dp

/** Narrower than this is a cell that has given up room to the month line: its points lose their "pts". */
internal val DAY_CELL_NARROW_WIDTH: Dp = 58.dp

/** The nearest to the right edge the points and the emoji go when the day number or the shift's times need the room (they sit [DAY_CELL_SIDE_PADDING] in where there is room). */
private val DAY_CELL_CORNER: Dp = 3.dp

/**
 * The day's total in the top right corner of its cell (2026-12-07, "a grand total point of the day" — it was "+85" over "−15" since 11-30): what the day banked, out of 100, with a tiny "pts" so it is not read as a date; green from
 * 70, amber from 40, red below. Today's is what has been banked so far. At 100 the "pts" is left off: three figures are no date, and the narrowest cell has no room for both.
 */
@Composable
internal fun CellPointsLabel(points: CellPoints, modifier: Modifier = Modifier, unit: Boolean = true) {
    Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
        val colour = dayTotalColour(points.plus)
        Text("${points.plus}", color = colour.copy(alpha = 0.95f), fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        if (unit && points.plus < 100) Text("pts", color = colour.copy(alpha = 0.7f), fontSize = 5.5.sp, lineHeight = 8.sp, maxLines = 1, softWrap = false)
    }
}

/**
 * The inside of a day's cell: the number ([isToday] makes it bold and in the accent colour) at the top left; at the top right the day's [points] (see [CellPointsLabel]) and, one under the other beneath them, the emoji, at most
 * two lines (a third and later ones become "+n"), shaded while what they stand for is still to do and in full colour once it is done; and under the number, on the left, the shift's start time (in the accent colour) and end
 * (dimmer) — or a small OFF on a day known to be off. [sidePadding] is the space kept free at the left and right (more on today's cell, whose frame is thicker). Nothing lies on anything else (2026-12-13: an emoji sat on the
 * times): beside the times the emoji is smaller and nearer the edge, and on the countdown's day ([dayOffMarker]) there is one emoji and the 👾 sits low in the bottom right corner (in the middle of a squished cell).
 */
@Composable
internal fun DayCellBody(
    day: Int,
    isToday: Boolean,
    work: CellWork?,
    emojis: List<DayEmoji>,
    modifier: Modifier = Modifier,
    sidePadding: Dp = DAY_CELL_SIDE_PADDING,
    points: CellPoints? = null,
    pointsModifier: Modifier = Modifier,
    // The month squished (2026-12-13): only the number and the points, so a low cell has room for them.
    compact: Boolean = false,
    dayOffMarker: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // On a narrow cell the shift's times fill the width: the second emoji would run into them, so it is left out.
        val tight = maxWidth < DAY_CELL_TIGHT_WIDTH && work?.start != null
        val hasTimes = !compact && work?.start != null
        val narrow = maxWidth < DAY_CELL_NARROW_WIDTH
        // Nothing lies on anything else: the points and the emoji sit where they always did when there is room, go nearer the edge when the number or the times need it, and the emoji get smaller only after that
        // (all measured with the phone's own letters).
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val style = LocalTextStyle.current
        fun widthOf(text: String, size: TextUnit, weight: FontWeight = FontWeight.Normal): Dp = with(density) { measurer.measure(text, style.copy(fontSize = size, fontWeight = weight), softWrap = false, maxLines = 1).size.width.toDp() }
        val cellWidth = maxWidth
        val timesEnd = if (hasTimes) sidePadding + maxOf(widthOf(work?.start.orEmpty(), 9.5.sp, FontWeight.SemiBold), widthOf(work?.end.orEmpty(), 9.5.sp)) + 0.5.dp else 0.dp
        val pointsEnd = if (points == null) sidePadding else {
            val number = widthOf(day.toString(), 13.sp, if (isToday) FontWeight.Black else FontWeight.SemiBold)
            val label = widthOf("${points.plus}", 9.sp, FontWeight.Bold) + if (!narrow && points.plus < 100) widthOf("pts", 5.5.sp) else 0.dp
            (maxWidth - sidePadding - number - label).coerceIn(DAY_CELL_CORNER, sidePadding)
        }
        // The number and the shift's times take the whole width; the emoji sit over the top right corner (they only meet the times when there is a second one, on the line below).
        Column(modifier = Modifier.fillMaxSize().padding(start = sidePadding, end = sidePadding, top = if (compact) 1.dp else 3.dp)) {
            Text(
                text = day.toString(),
                color = if (isToday) colors.primary else colors.onSurface,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (isToday) FontWeight.Black else FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
            when {
                work == null || compact -> Unit
                work.start != null -> {
                    Text(work.start, color = colors.primary, fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    if (work.end != null) Text(work.end, color = colors.onSurfaceVariant, fontSize = 9.5.sp, lineHeight = 11.sp, maxLines = 1, softWrap = false)
                }
                work.off -> Text("OFF", color = colors.onSurfaceVariant.copy(alpha = 0.8f), fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            }
        }
        if (points != null || emojis.isNotEmpty()) {
            Column(modifier = Modifier.align(Alignment.TopEnd).padding(top = if (compact) 1.dp else 3.dp), horizontalAlignment = Alignment.End) {
                if (points != null) CellPointsLabel(points, Modifier.padding(end = pointsEnd).then(pointsModifier), unit = !narrow)
                if (!compact) cellEmojiLine(emojis).take(if (tight || dayOffMarker) 1 else MAX_CELL_EMOJI).forEachIndexed { index, text ->
                    val isMore = emojis.size > MAX_CELL_EMOJI && index == 1
                    // The first one of a day with no points sits beside the number, with room to spare; any other sits beside the times.
                    var size = 10.sp
                    var end = sidePadding
                    if (hasTimes && (points != null || index > 0)) {
                        val width = widthOf(text, size)
                        val spare = cellWidth - timesEnd - width
                        end = spare.coerceIn(DAY_CELL_CORNER, sidePadding)
                        if (spare < DAY_CELL_CORNER) size *= ((cellWidth - timesEnd - DAY_CELL_CORNER) / width).coerceAtLeast(0.6f)
                    }
                    Text(
                        text = text,
                        fontSize = size,
                        lineHeight = size * 1.2f,
                        maxLines = 1,
                        softWrap = false,
                        color = if (isMore) colors.onSurfaceVariant else colors.onSurface,
                        modifier = Modifier.padding(end = end).alpha(if (isMore || emojis[index].done) 1f else SHADED_EMOJI_ALPHA),
                    )
                }
            }
        }
        // The 👾 sits low in the bottom right corner, small enough beside the times to leave them alone.
        if (dayOffMarker) {
            val size = when {
                compact -> 8.sp
                hasTimes -> 10.sp * ((maxWidth - timesEnd - 1.dp) / widthOf("👾", 10.sp)).coerceIn(0.6f, 1f)
                else -> 12.sp
            }
            DayOffMarker(Modifier.align(Alignment.BottomEnd).padding(end = 1.dp), size = size)
        }
    }
}
