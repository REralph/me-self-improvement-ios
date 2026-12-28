package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.FlowRow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import com.example.a2.ui.theme.NeonWordButton
import com.example.a2.ui.theme.neonWordStyle
import com.example.a2.ui.theme.emojiGlow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

// The 👾 countdown: the section it drops down — a card with the time left and, under it, the words that pick how it counts: Pick date drops down a month calendar to choose a day on, and the time is typed
// over its own words. It is shown by the 👾 beside the phone in the Calendar's top row. Only Compose and Material3 here (no Android classes, no app theme), so the
// desktop project can compile this very file and draw it at phone size — see its DayOffCountdownContentTest.

/** The green of the 👾 button and the countdown. */
val CountdownGreen = Color(0xFF4CAF50)

/** Everything the section says, as plain text, worked out by the caller from the countdown (see data/DayOffCountdown.kt). */
data class DayOffCountdownUi(
    /** The time left: "1 month 26 days 6 hours 49 minutes", "2 days 4 hours 12 minutes", or "Now". */
    val headline: String,
    /** The same in hours and minutes when it is a day or more ("52 hours 12 minutes"), else null. */
    val total: String?,
    /** What it counts to: "until Friday 20 November at 12:00". */
    val until: String,
    /** Where that came from: the next days off from the work times, Sunday because none was found, or a date the user picked. */
    val source: String,
    /** The day it counts to (filled in on the calendar): the date picked, or the next days off. */
    val pickerDate: LocalDate,
    /** The time of day the time box shows. */
    val pickerTime: LocalTime,
    /** The day it counts to by itself when nothing is picked, the next days off (the calendar's 👾); the same as [pickerDate] until a date is picked. */
    val automaticDate: LocalDate,
    /** Today: days before it can't be picked, and the month the arrows stop at. */
    val today: LocalDate,
    /** Whether the user picked a date (Use automatic is offered), or it is working the date out itself. */
    val isPicked: Boolean,
)

/** How big the 👾 beside the phone at the right of the Calendar's top row is, in dp (the jelly phone's button is as wide), and its alien in sp. */
const val DAY_OFF_TOP_BUTTON_DP = 36
private const val DAY_OFF_TOP_ALIEN_SP = 19

/**
 * The 👾 beside the jelly phone at the right of the Calendar's top row (0.1.12): just the alien. On 2026-11-29 it moved to a chip on the Habits section (the top row's first 👾, 0.1.8, retired); on 2026-12-02 it came
 * back beside the phone ("the alien should be beside the phone"), and on 2026-12-07 the chip was taken away (0.3.4, retired). It shows and hides the countdown section under the top row. [open] lights it while the section is
 * down by a purple neon round the alien and nothing else — no circle, no box. It tells the flying 👾 where it is, to take off from.
 */
@Composable
fun DayOffCountdownButton(onClick: () -> Unit, modifier: Modifier = Modifier, open: Boolean = false) {
    val flight = LocalDayOffFlight.current
    Box(
        modifier = modifier
            .size(DAY_OFF_TOP_BUTTON_DP.dp)
            .onGloballyPositioned { flight?.home = it.boundsInRoot() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClick() }
            .semantics {
                role = Role.Button
                contentDescription = if (open) "Hide the countdown to my next days off" else "Countdown to my next days off"
            },
        contentAlignment = Alignment.Center,
    ) {
        Text("👾", fontSize = DAY_OFF_TOP_ALIEN_SP.sp, modifier = Modifier.emojiGlow(open, DayOffPurple))
    }
}

// ---- the time box ----

/** "08:30" — how a time is written in the time box. */
fun clockText(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

/**
 * What is typed in the time box, laid out as a time as the digits come: only digits are kept (at most four) and the colon goes in by itself — "830" becomes "8:30",
 * "0830" becomes "08:30", "17" stays "17". Three digits whose first two are a possible hour ("173") wait for the fourth: "17:3".
 */
fun formatTypedTime(typed: String): String {
    val digits = typed.filter { it.isDigit() }.take(4)
    return when (digits.length) {
        3 -> if (digits.substring(0, 2).toInt() <= 23) "${digits.substring(0, 2)}:${digits[2]}" else "${digits[0]}:${digits.substring(1)}"
        4 -> "${digits.substring(0, 2)}:${digits.substring(2)}"
        else -> digits
    }
}

/** Whether [text] is a whole clock time as the time box lays it out — one or two hour digits, a colon and two minute digits — ready to be used the moment it is typed. */
fun isCompleteClockText(text: String): Boolean = Regex("""\d{1,2}:\d{2}""").matches(text)

/**
 * The time [text] means, or null if it isn't one: "8:30", "08:30", "830", "0830", "8.30", "8 30", "17" (17:00), "8:5" (08:05). Hours 0–23, minutes 0–59.
 */
fun parseClockTime(text: String): LocalTime? {
    val parts = text.trim().split(Regex("[:.\\s]+")).filter { it.isNotEmpty() }
    val (hour, minute) = when {
        parts.size == 2 && parts.all { it.length in 1..2 && it.all(Char::isDigit) } -> parts[0].toInt() to parts[1].toInt()
        parts.size == 1 && parts[0].all(Char::isDigit) -> when (parts[0].length) {
            1, 2 -> parts[0].toInt() to 0
            3 -> parts[0].substring(0, 1).toInt() to parts[0].substring(1).toInt()
            4 -> parts[0].substring(0, 2).toInt() to parts[0].substring(2).toInt()
            else -> return null
        }
        else -> return null
    }
    return if (hour in 0..23 && minute in 0..59) LocalTime.of(hour, minute) else null
}

/** What is typed but is not a time of day ("25:99") is written in this red. */
private val TimeWrong = Color(0xFFFF5252)

/**
 * "🕒 08:30", one of the card's words (0.28.5). Press it and the time itself becomes a place to type in (0.28.3), all of it selected, with a ✓ to its right (0.28.6) — nothing drops down and nothing lights under it
 * (2026-12-14: "from the clock itself, I'm able to change the text and the button will be on the right of it"). Number keys; the colon puts itself in. A whole time — "830" or "0830" — is used at once, so
 * what is counted to changes as the last digit goes in; Done or the ✓ finishes (a short "17" counts as 17:00). One digit typed on to a whole time starts a new one. [time] is what is in use; [onTime] is told
 * each new one; [ref] gives the parts their Reference-mode numbers.
 */
@Composable
fun TimeWord(time: LocalTime, onTime: (LocalTime) -> Unit, modifier: Modifier = Modifier, ref: (id: String, name: String) -> Modifier = { _, _ -> Modifier }) {
    // Written as the desktop writes its words (2026-12-21): the date line's style at the card's size.
    val words = neonWordStyle()
    var editing by remember { mutableStateOf(false) }
    if (!editing) {
        val shown = clockText(time)
        Box(
            modifier = modifier
                .height(30.dp)
                .then(ref("0.28.5", "Time button"))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { editing = true }
                .semantics { role = Role.Button; contentDescription = "The time of day to count to: $shown — press to type another" }
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) { Text("🕒 $shown", style = words, maxLines = 1, softWrap = false) }
        return
    }

    var field by remember { mutableStateOf(TextFieldValue(clockText(time), TextRange(0, 5))) }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    /** Uses what is there now, if it is a time, and goes back to the words. */
    fun finish() {
        if (!editing) return
        editing = false
        parseClockTime(field.text)?.let { if (it != time) onTime(it) }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        focus.requestFocus()
        keyboard?.show()
    }
    val wrong = isCompleteClockText(field.text) && parseClockTime(field.text) == null
    // The place to type is exactly as wide as the time it stands in for (and a little for the cursor), and the ✓ takes no room of its own: so the card's words never move when the time is pressed.
    val measurer = rememberTextMeasurer()
    val fieldWidth = with(LocalDensity.current) { measurer.measure("00:00", words, maxLines = 1, softWrap = false).size.width.toDp() } + 2.dp
    Row(modifier = modifier.height(30.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("🕒 ", style = words, maxLines = 1, softWrap = false)
        BasicTextField(
            value = field,
            onValueChange = { changed ->
                val before = field.text
                if (changed.text == before) {
                    field = changed // only the cursor moved
                } else {
                    // One digit typed on to a whole time starts a new time instead of being lost off the end of it.
                    val typed = if (isCompleteClockText(before) && changed.text.length == before.length + 1) {
                        changed.text.getOrNull(before.indices.firstOrNull { before[it] != changed.text[it] } ?: before.length)?.takeIf { it.isDigit() }
                    } else {
                        null
                    }
                    val shown = formatTypedTime(typed?.toString() ?: changed.text)
                    val whole = isCompleteClockText(shown)
                    field = TextFieldValue(shown, if (whole) TextRange(0, shown.length) else TextRange(shown.length))
                    if (whole) parseClockTime(shown)?.let(onTime)
                }
            },
            modifier = Modifier
                .width(fieldWidth)
                .focusRequester(focus)
                .onFocusChanged { state ->
                    if (focused && !state.isFocused) finish()
                    focused = state.isFocused
                }
                .then(ref("0.28.3", "Time box")),
            singleLine = true,
            textStyle = if (wrong) words.copy(color = TimeWrong) else words,
            cursorBrush = SolidColor(Color.White),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { finish() }),
        )
        Box(Modifier.width(0.dp).wrapContentSize(Alignment.CenterStart, unbounded = true)) {
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(30.dp)
                    .then(ref("0.28.6", "Time done button"))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() }
                    .semantics { role = Role.Button; contentDescription = "Use this time" },
                contentAlignment = Alignment.Center,
            ) { Text("✓", style = words, maxLines = 1) }
        }
    }
}

// ---- the section ----

/**
 * The section that drops down on the Calendar when the 👾 is pressed: a card with the time left in green type and what it counts to, and under it three words written like the date at the top of the Calendar —
 * **Automatic** (count to the next days off), **Pick date** and the time (2026-12-14; they were bubble writing for a day). The one in force has a line of white neon under it, as Reference mode does; while the
 * calendar is down, Pick date is the lit one and Automatic is not. Pick date drops down (everything below moves down with it) a card with the month calendar — your work times in each day, the 👾 on the next days
 * off, a tap on a day picks it ([onPickDate]). The time is typed straight over its own words ([TimeWord], [onChangeTime]); nothing drops down for it. Automatic ([onUseAutomatic]) goes back to the next days off
 * and puts the calendar away. [work] says what each day's cell shows of work; [pickerOpen] is whether the calendar is down and [onTogglePicker] flips it. [ref] gives the controls their Reference-mode numbers
 * (it is the phone app's, so it is passed in).
 */
@Composable
fun DayOffPanel(
    ui: DayOffCountdownUi,
    pickerOpen: Boolean,
    onTogglePicker: () -> Unit,
    work: (LocalDate) -> CellWork?,
    onPickDate: (LocalDate) -> Unit,
    onChangeTime: (LocalTime) -> Unit,
    onUseAutomatic: () -> Unit,
    modifier: Modifier = Modifier,
    ref: (id: String, name: String) -> Modifier = { _, _ -> Modifier },
) {
    val focusManager = LocalFocusManager.current
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CountdownCard {
            // Smaller than it was (2026-11-29: "I don't need it to be that big in the text"): 18 sp, it was 26.
            Text(ui.headline, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold, color = CountdownGreen)
            ui.total?.let { Text("$it in total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Spacer(Modifier.height(2.dp))
            Text(ui.until, style = MaterialTheme.typography.bodyLarge)
            FlowRow(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NeonWordButton(
                    "👾 Automatic", modifier = ref("0.28.4", "Automatic button"), lit = !ui.isPicked && !pickerOpen,
                    description = "Automatic: count to my next days off",
                ) {
                    focusManager.clearFocus() // a time half typed is used first
                    onUseAutomatic()
                    if (pickerOpen) onTogglePicker()
                }
                NeonWordButton(
                    if (pickerOpen) "📅 Hide" else "📅 Pick date", modifier = ref("0.28.1", "Pick date button"), lit = pickerOpen || ui.isPicked,
                    description = if (pickerOpen) "Hide the calendar" else "Pick my own date",
                ) {
                    focusManager.clearFocus()
                    onTogglePicker()
                }
                TimeWord(time = ui.pickerTime, onTime = onChangeTime, ref = ref)
            }
        }
        AnimatedVisibility(visible = pickerOpen, enter = expandVertically(), exit = shrinkVertically()) {
            CountdownCard {
                Text(
                    "Your work times. The 👾 is on your next days off; tap any other day to count to it instead.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                DayOffCalendar(
                    today = ui.today, chosen = ui.pickerDate, automatic = ui.automaticDate, work = work, onDate = onPickDate,
                    modifier = ref("0.28.2", "Day calendar"),
                )
            }
        }
    }
}

/** A rounded, slightly see-through card with a thin edge, like the app's glass cards but made from Material3 alone (so this file stays portable). */
@Composable
private fun CountdownCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        // Said outright: a see-through colour isn't one of the theme's, so Material can't work out which text colour goes on it and would leave black.
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
