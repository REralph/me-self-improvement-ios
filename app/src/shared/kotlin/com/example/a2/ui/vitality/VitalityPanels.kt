package com.example.a2.ui.vitality

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.theme.NeonGreen
import com.example.a2.vitality.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// The Vitality card's newer pieces (2026-12-01), the same file on the phone and the desktop apart from the package and import lines (each app has its own PanelRef.kt that gives them their Reference-mode numbers):
//  * DayStatusBlock: the day selected on the Calendar: its points, and what earned and lost them ("clicking different dates should change the Vitality status to show what that day was");
//  * ScoreLines: the score as lines, green for what was earned and red going back for what bad habits took off: the day, 3 days, 7 days and a longer stretch;
//  * NextPanel: what has not been taken lately, what is needed now and what to change, in one place;
//  * CompanionWithRelatives: the small "a week ago" him at the top left of the companion and the small "could be" him at the bottom right.
// Plain Compose and Material3, so the desktop project can draw the phone's copy at phone size in its tests.

private val PanelGold = Color(0xFFF2C94C)

/** The colour a day's total is written in: green from 70 of 100, amber from 40, red below. */
internal fun dayTotalColour(total: Int): Color = when {
    total >= 70 -> Color(0xFF69F0AE)
    total >= 40 -> PanelGold
    else -> DamageRed
}

/** The size of the two small portraits beside the companion. */
internal const val MINI_MOOD_DP = 32

// ---- the selected day ----

/**
 * The block above the card's other figures that says what the day selected on the Calendar was ([day] is the record's entry for [date], null before the record began): its heading and the day's total — one number out of
 * 100 (2026-12-07; "banked" and "short" apart, .30.3, are gone) — then each thing that earned points (green) or lost them (red). [upTo] is the score the record had added up to by then. [refBase] is "1.15" on the
 * desktop and "0.33" on the phone (this block is .30).
 */
@Composable
internal fun DayStatusBlock(day: DayVitality?, date: LocalDate, today: LocalDate, upTo: Int?, refBase: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val cell = day?.cellPoints()
    val lines = remember(day, date, today) { statusLines(day, date, today) }
    Column(modifier = modifier.fillMaxWidth().padding(bottom = 10.dp).panelRef("$refBase.30", "Selected day"), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(statusHeading(date, today), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (cell != null) {
                Row(modifier = Modifier.panelRef("$refBase.30.2", "The day's total"), verticalAlignment = Alignment.Bottom) {
                    Text(if (date == today) "So far " else "Total ", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false)
                    Text("${cell.plus}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = dayTotalColour(cell.plus), maxLines = 1, softWrap = false)
                    Text(" / $DAY_POINTS", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false)
                }
            }
        }
        lines.forEach { line ->
            Text(
                line.text,
                style = MaterialTheme.typography.labelSmall,
                color = when (line.tone) {
                    StatusTone.GAIN -> NeonGreen.copy(alpha = 0.85f)
                    StatusTone.LOSS -> DamageRed
                    StatusTone.NEUTRAL -> colors.onSurfaceVariant
                },
            )
        }
        if (upTo != null && day?.hasRecord == true) {
            Text("Score up to this day: ${scoreText(upTo)} points", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.8f), modifier = Modifier.padding(top = 2.dp).panelRef("$refBase.30.1", "Score up to this day"))
        }
    }
}

// ---- the score lines ----

/** The longer stretches the fourth line goes through when it is pressed. */
internal val LONGER_PERIODS: List<VitalityPeriod> = listOf(VitalityPeriod.MONTH, VitalityPeriod.THREE_MONTHS, VitalityPeriod.ALL)

/** The stretch the fourth line shows: the one chosen if it is a longer one, else a month. */
internal fun longerPeriod(chosen: VitalityPeriod): VitalityPeriod = if (chosen in LONGER_PERIODS) chosen else VitalityPeriod.MONTH

/** The longer stretch after [current] (a month, 3 months, all, and round again). */
internal fun nextLonger(current: VitalityPeriod): VitalityPeriod = LONGER_PERIODS[(LONGER_PERIODS.indexOf(current) + 1).mod(LONGER_PERIODS.size)]

private val LINE_DAY = DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.UK)

/**
 * The score as lines (2026-12-14: "a straight line, and the more points I get the green line increases to out of 100 … if I get anything red there'll be a red line going backwards"): the day picked on the Calendar,
 * then the last 3 days (out of 300), the last 7 (out of 700) and a fourth that goes through a month, 3 months and everything since the record began when it is pressed. Each line is green for what was earned, with its
 * points above; a red line goes back from the green's end by what bad habits took off, with its points above; the total stands at the right. Line n is [refBase].31.n.
 */
@Composable
internal fun ScoreLines(record: List<DayVitality>, day: DayVitality?, date: LocalDate, today: LocalDate, longer: VitalityPeriod, onLonger: (VitalityPeriod) -> Unit, refBase: String, modifier: Modifier = Modifier) {
    val stretches = listOf(VitalityPeriod.THREE_DAYS, VitalityPeriod.WEEK, longer)
    val dayLine = remember(day) { day?.scoreLine() }
    val lines = remember(record, longer) { stretches.map { period -> scoreLineOver(record.takeLast(period.days ?: record.size)) } }
    val toEarn = if (date == today) day?.toEarn() ?: 0 else 0
    Column(modifier = modifier.fillMaxWidth().padding(top = 12.dp).panelRef("$refBase.31", "Score lines"), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ScoreRow(if (date == today) "Today" else date.format(LINE_DAY), dayLine, if (toEarn > 0) "$toEarn to earn" else null, Modifier.panelRef("$refBase.31.1", "Score: the day"))
        lines.forEachIndexed { i, line ->
            val period = stretches[i]
            val pressable = i == lines.lastIndex
            ScoreRow(
                if (period == VitalityPeriod.WEEK) "7 days" else period.label, line.takeIf { it.possible > 0 }, if (pressable) "tap: next" else null,
                Modifier.then(if (pressable) Modifier.clip(RoundedCornerShape(8.dp)).clickable { onLonger(nextLonger(longer)) } else Modifier).panelRef("$refBase.31.${i + 2}", "Score: ${period.label}"),
            )
        }
    }
}

/** One line of the score: its name (and a hint) on the left, the line with its points in the middle, the total on the right. With no record at all: a bare line and a dash. */
@Composable
private fun ScoreRow(label: String, line: ScoreLine?, hint: String?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.width(66.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false)
            if (hint != null) Text(hint, fontSize = 9.sp, lineHeight = 10.sp, color = colors.onSurfaceVariant.copy(alpha = 0.65f), maxLines = 1, softWrap = false)
        }
        Column(modifier = Modifier.weight(1f)) {
            // A total above its "of" (what goes on top of 100) is drawn against all that was earned, so that what was taken off still has a length.
            val full = (line?.let { if (it.total > it.possible) it.total + it.takenOff else it.possible } ?: 0).coerceAtLeast(1).toFloat()
            val green = ((line?.earned ?: 0) / full).coerceIn(0f, 1f)
            if (line != null) PointsOver("+${scoreText(line.earned)}", green, NeonGreen)
            Canvas(modifier = Modifier.fillMaxWidth().height(7.dp)) {
                val y = size.height / 2
                drawLine(Color.White.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round)
                if (green > 0f) drawLine(NeonGreen, Offset(0f, y), Offset(size.width * green, y), 4.dp.toPx(), StrokeCap.Round)
            }
            if (line != null && line.takenOff > 0) {
                // It goes back from where the green ends to where the total is (from nought when there was less than that to take).
                val back = (line.total / full).coerceIn(0f, 1f)
                val from = ((line.total + line.takenOff) / full).coerceIn(back, 1f)
                PointsOver("−${scoreText(line.takenOff)}", from, DamageRed)
                Canvas(modifier = Modifier.fillMaxWidth().height(9.dp)) {
                    val y = size.height / 2
                    val tip = size.width * back
                    val head = 4.dp.toPx()
                    drawLine(DamageRed, Offset(size.width * from, y), Offset(tip, y), 3.dp.toPx(), StrokeCap.Round)
                    drawPath(Path().apply { moveTo(tip - head / 2, y); lineTo(tip + head, y - head); lineTo(tip + head, y + head); close() }, DamageRed)
                }
            }
        }
        Column(modifier = Modifier.width(56.dp), horizontalAlignment = Alignment.End) {
            Text(if (line == null) "—" else scoreText(line.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = VitalityBlue, maxLines = 1, softWrap = false)
            Text(if (line == null) "no record" else "of ${scoreText(line.possible)}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.8f), maxLines = 1, softWrap = false)
        }
    }
}

/** [text] above a line, ending where the part it belongs to ends ([at], 0 to 1), but never so near the start that it is cut off. */
@Composable
private fun PointsOver(text: String, at: Float, color: Color) {
    Box(modifier = Modifier.fillMaxWidth(at.coerceAtLeast(0.2f))) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false, modifier = Modifier.align(Alignment.CenterEnd))
    }
}

// ---- to do next ----

/**
 * What to do next, in one place instead of scattered lines: what has NOT BEEN TAKEN lately (the doses missed most, as small red tags), what is NEEDED NOW (the recurring things such as the water change, the doses still to take,
 * tonight's skin care, the bonus things) and WHAT TO CHANGE (the biggest things the week lost: start these, stop those, with the points a week each would give back and where that would put him). [needsLimit] and
 * [changesLimit] are how many of each the short version lists. The sections are [refBase].32.1, .2 and .3.
 */
@Composable
internal fun NextPanel(
    skipped: List<Pair<String, Int>>,
    needs: List<Need>,
    projection: WeekProjection?,
    refBase: String,
    modifier: Modifier = Modifier,
    needsLimit: Int = 8,
    changesLimit: Int = 3,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth().padding(top = 12.dp).panelRef("$refBase.32", "To do next"), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelSection("⏳ Not taken lately", "$refBase.32.1", "Not taken lately") {
            if (skipped.isEmpty()) Text("✅ Nothing skipped", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant) else SkippedTags(skipped)
        }
        PanelSection("📌 Needed now", "$refBase.32.2", "Needed now") {
            if (needs.isEmpty()) {
                Text("✅ Nothing needed right now", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            } else {
                needs.take(needsLimit).forEach { need ->
                    Text(
                        need.text,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (need.urgent) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            need.urgent -> DamageRed
                            need.kind == NeedKind.BONUS -> PanelGold
                            else -> colors.onSurface
                        },
                    )
                }
                if (needs.size > needsLimit) Text("…and ${needs.size - needsLimit} more", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
        PanelSection("🔧 What to change", "$refBase.32.3", "What to change") {
            if (projection == null) {
                Text("✅ Nothing to change — keep it up", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            } else {
                projection.changes.take(changesLimit).forEach { change ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            (if (change.kind == ChangeKind.STOP) "Stop " else "Take ") + change.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (change.kind == ChangeKind.STOP) DamageRed else colors.onSurface,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Text("+${change.points} a week", style = MaterialTheme.typography.labelSmall, color = NeonGreen.copy(alpha = 0.85f), maxLines = 1, softWrap = false)
                    }
                }
                Text(
                    "→ about ${projection.average} a day: ${projection.band.emoji} ${projection.band.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VitalityBlue,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PanelSection(title: String, id: String, name: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().panelRef(id, name), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkippedTags(skipped: List<Pair<String, Int>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        skipped.forEach { (name, times) ->
            Text(
                "$name ×$times",
                style = MaterialTheme.typography.labelSmall,
                color = DamageRed,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).border(1.dp, DamageRed.copy(alpha = 0.55f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

// ---- the small portraits ----

/**
 * The companion's picture with two small portraits of him in its corners (2026-12-01): at the top left how he was a week ago ([past]; nothing when there is no week to look back on) and at the bottom right how he COULD be
 * ([future]: the week with the biggest losses put right, see projectWeek). [content] is the companion himself, COMPANION_DP square.
 */
@Composable
internal fun CompanionWithRelatives(past: VitalityBand?, future: WeekProjection?, refBase: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.size(COMPANION_DP.dp)) {
        content()
        if (past != null) MiniMood(past, "week ago", Modifier.align(Alignment.TopStart).panelRef("$refBase.33", "How I was a week ago"))
        if (future != null) MiniMood(future.band, "could be", Modifier.align(Alignment.BottomEnd).panelRef("$refBase.34", "How I could be"))
    }
}

@Composable
private fun MiniMood(band: VitalityBand, caption: String, modifier: Modifier = Modifier) {
    val poses = LocalPoseLibrary.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(MINI_MOOD_DP.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.32f)), contentAlignment = Alignment.Center) {
            if (poses != null) PoseAvatar(library = poses, band = band, charged = false, damage = 0, animate = false, size = MINI_MOOD_DP.dp, steady = true, act = moodLook(band), acts = listOf(moodLook(band))) else Text(band.emoji, fontSize = 18.sp)
        }
        Text(caption, fontSize = 8.sp, lineHeight = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
    }
}
