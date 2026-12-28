package com.example.a2.ui.calendar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.ui.theme.refId
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/** How tall the Calendar's top row is, and how big its menu button is. */
internal const val CALENDAR_HEADER_HEIGHT_DP = 46
internal const val CALENDAR_HEADER_ICON_DP = 36

/** The seconds alone (2026-12-16): the phone's own clock, just above, already says the hour and the minute. */
private val secondsFmt = DateTimeFormatter.ofPattern("ss")

/** The white neon of the date and the seconds. */
private val HeaderGlow = Shadow(color = Color.White.copy(alpha = 0.85f), blurRadius = 14f)

/** The sizes the date and the seconds are written at on the top row, in sp: the biggest that fits, never below the smallest. */
private const val HEADER_MAX_SP = 14f
private const val HEADER_MIN_SP = 9f

/** The room between the seconds and the day on the top row, in dp. */
private const val HEADER_CLOCK_GAP_DP = 8

/**
 * The Calendar's one top row (2026-12-14): the menu; the seconds, under the phone's own clock; today's day in short and its date, then the month in view — "MON 14th December(12)  2026" — in white neon
 * (tap it for today; the hour and minute went on 2026-12-16). With another day picked it names that day instead ([headerTitle], 2026-12-16; it took over from the date header under the month, 0.36); the jelly phone (glowing while the phone is connected to the PC; it opens the Desktop link page) and the 👾 (the days-off countdown). The Today button is gone: the date is it; the year
 * and the months of a life are on the Life tab below. Reference mode: menu 0.1.1, date 0.1.3, phone 0.1.7, 👾 0.1.12, clock 0.1.13 (Today 0.1.5 is retired, with 0.1.2, 0.1.4, 0.1.6 and 0.1.10).
 */
@Composable
internal fun CalendarTopBar(
    month: YearMonth,
    today: LocalDate,
    selected: LocalDate,
    dayOffOpen: Boolean,
    onDayOff: () -> Unit,
    onMenuClick: () -> Unit,
    onToday: () -> Unit,
    clock: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
    val currentClock by rememberUpdatedState(clock)
    var now by remember { mutableStateOf(clock()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = currentClock()
            delay(1_000L - now.nano / 1_000_000L + 10L)
        }
    }
    Row(modifier = Modifier.fillMaxWidth().height(CALENDAR_HEADER_HEIGHT_DP.dp).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onMenuClick, modifier = Modifier.size(CALENDAR_HEADER_ICON_DP.dp).refId("0.1.1")) { Icon(Icons.Filled.Menu, contentDescription = "Menu") }
        HeaderLine(date = smallMonthNumber(headerTitle(month, today, selected)), seconds = secondsFmt.format(now), onClick = onToday, modifier = Modifier.weight(1f))
        DayOffCountdownButton(onClick = onDayOff, open = dayOffOpen, modifier = Modifier.padding(end = 2.dp).refId("0.1.12"))
    }
}

/**
 * The seconds and then the date on one row, from the left, both at the biggest size from [HEADER_MAX_SP] down that fits the room (the seconds are measured as "00", so the size does not change as they go by).
 */
@Composable
private fun HeaderLine(date: AnnotatedString, seconds: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = TextStyle(color = Color.White, fontWeight = FontWeight.SemiBold, shadow = HeaderGlow)
    BoxWithConstraints(
        modifier = modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Go to today", onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        val measurer = rememberTextMeasurer()
        val gap = with(LocalDensity.current) { HEADER_CLOCK_GAP_DP.dp.roundToPx() }
        var size = HEADER_MAX_SP
        fun width(sp: Float) = measurer.measure(date, style.copy(fontSize = sp.sp), maxLines = 1, softWrap = false).size.width + gap +
            measurer.measure("00", style.copy(fontSize = sp.sp), maxLines = 1, softWrap = false).size.width
        while (size > HEADER_MIN_SP && width(size) > constraints.maxWidth) size -= 0.5f
        Row {
            Text(seconds, style = style.copy(fontSize = size.sp, fontWeight = FontWeight.Medium), maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline().refId("0.1.13"))
            Spacer(Modifier.width(HEADER_CLOCK_GAP_DP.dp))
            Text(date, style = style.copy(fontSize = size.sp), maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline().refId("0.1.3"))
        }
    }
}

/** [title] with the month's number in brackets drawn very small. */
internal fun smallMonthNumber(title: String): AnnotatedString = buildAnnotatedString {
    val open = title.indexOf('(')
    val close = title.indexOf(')')
    if (open < 0 || close < open) {
        append(title)
    } else {
        append(title.substring(0, open))
        withStyle(SpanStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium)) { append(title.substring(open, close + 1)) }
        append(title.substring(close + 1))
    }
}
