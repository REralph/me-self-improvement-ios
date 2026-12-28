package com.example.a2.ui.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.theme.SELECT_FILL_ALPHA
import com.example.a2.ui.theme.habitNeon
import com.example.a2.ui.theme.refId
import com.example.a2.ui.theme.selectedDay
import com.example.a2.ui.theme.todayRestSize
import com.example.a2.vitality.CellPoints
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

// The Calendar's month grid, in the style of the Fourth Better app's calendar — rounded day cells, the day number at the top and the work times underneath — but in a2's own colours (everything here comes from
// MaterialTheme, nothing is hard-coded). Takes plain values only, so it knows nothing about habits, events or Fourth Better: CalendarScreen turns those into habit colours and [CellWork]. What is written inside a
// cell is DayCellBody.kt.

/** Compact: the number row (16 dp) plus two lines of work times (2 x 11 dp), and a little air. */
internal val CalendarCellHeight: Dp = 46.dp

/** "Mon Tue … Sun", as in Fourth Better (not capitals). Weeks start on Monday, like the grid. Tight against the month's first row (2026-11-27: it was 2 dp above and below). */
@Composable
internal fun CalendarWeekdayRow() {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
        ).forEach { day ->
            Text(
                text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * One day. The day number at the top left, the day's task and event emoji at the top right and, under the number, the shift's start (in the accent colour) and end (dimmer) — or a small OFF on a day known to be off
 * (see [DayCellBody]). The day's habits are two lines of neon down its left and right edges in the habit colours ([habitColors]; see ui/theme/HabitNeon.kt) — they replaced the dots (2026-11-27) as on the desktop.
 *
 * A lit day RISES (2026-11-28): its box lifts a little and a soft white light comes up round it, from under the box (see ui/theme/SelectedDay.kt) — it is no longer filled in blue and outlined; its fill is a faint white.
 * How much of that light the box has is [light] (ui/theme/DayLight.kt): on today while today is picked; pick another day and it flies there, lighting that box in full with a white neon glow ([neon]), today keeping a
 * little less. Today
 * has its number in the accent colour, and from midnight to 6 a.m. the day just left keeps a fainter light of its own. A day with a shift gets a faint card tint. The [flash] is the brief highlight the Today button
 * plays on today's cell.
 */
@Composable
internal fun CalendarDayCell(
    day: Int,
    isToday: Boolean,
    // How much of the white light this box has, 0 to 1 (DayLight.kt): today's, the day picked's, and the day just left in the small hours (under half).
    light: Float,
    flash: Boolean,
    habitColors: List<Color>,
    work: CellWork?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emojis: List<DayEmoji> = emptyList(),
    // The day the 👾 countdown goes to (2026-11-29): the 👾 lands in its bottom corner, glowing purple, with a purple light inside the whole box (12-09; it was a green ring round it).
    dayOffMarker: Boolean = false,
    // What the day banked and fell short of (2026-11-30): "+85" in green and "−15" in red at the cell's top right; null for a day with no record (before ticking began, or still to come).
    points: CellPoints? = null,
    // Which edges of the cell face the white month line (see monthLineEdges): those sides of the cell are a little smaller, so the line has air on both sides (2026-12-01).
    monthLine: MonthLineEdges = MonthLineEdges(),
    // The Calendar page's month is low (CalendarSquish.kt, 2026-12-22): a lower cell and less room beside the month line. [compact] (number and points only) is not used by the page.
    height: Dp = CalendarCellHeight,
    lineMargin: Dp = MONTH_LINE_MARGIN_DP.dp,
    compact: Boolean = false,
    // How strong the white neon glow of a picked day is on this box, 0 to 1 (2026-12-16).
    neon: Float = 0f,
    // The day just left, in the small hours (2026-12-21): its light is the fainter kind that is strongest at the right-hand edge, next to today, and fades off to the left (ui/theme/SelectedDay.kt).
    trailing: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    // The more of the light a box has, the more it rises and the whiter its fill. The light's own move eases it (DayLight.kt), so the fill follows it straight; only the Today button's flash fades by itself.
    val lit = light > 0.001f
    val plain = if (work?.hasShift == true) colors.onSurface.copy(alpha = 0.06f) else Color.Transparent
    val fill = if (lit) Color.White.copy(alpha = plain.alpha + (SELECT_FILL_ALPHA - plain.alpha) * light) else plain
    val flashFill by animateColorAsState(if (flash) colors.tertiary.copy(alpha = 0.45f) else Color.Transparent, animationSpec = tween(500), label = "dayCellFlash")

    Box(
        modifier = modifier
            .padding(
                start = 1.5.dp + (if (monthLine.start) lineMargin else 0.dp), top = 1.5.dp + (if (monthLine.top) lineMargin else 0.dp),
                end = 1.5.dp + (if (monthLine.end) lineMargin else 0.dp), bottom = 1.5.dp + (if (monthLine.bottom) lineMargin else 0.dp),
            )
            .height(height)
            // Today's cell is always a little bigger than the others.
            .todayRestSize(isToday)
            // A lit day (today, and the day picked) rises a very little (the cells are 3 dp apart: 1.5 dp of padding each) and its white light comes up inside it: first, so that everything on the cell goes up with it.
            .selectedDay(lit, corner = 8.dp, gap = 3.dp, fade = light, neon = neon, trailing = trailing)
            .clip(shape)
            // (The day just left is whiter towards its right-hand side only, like its light.)
            .then(if (trailing) Modifier.background(Brush.horizontalGradient(listOf(plain, fill))) else Modifier.background(fill))
            .background(flashFill)
            // The day the countdown goes to has a purple light inside its box.
            .dayOffGlow(8.dp, enabled = dayOffMarker)
            .habitNeon(habitColors, corner = 8.dp)
            .clickable(onClick = onClick)
            .refId("0.1.9"),
    ) {
        DayCellBody(day = day, isToday = isToday, work = work, emojis = emojis, points = points, compact = compact, dayOffMarker = dayOffMarker)
    }
}
