package com.example.a2.ui.calendar

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.a2.ui.theme.SectionTitle
import com.example.a2.ui.theme.rememberEmojiColor
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.a2.ui.theme.emojiGlow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.example.a2.ui.theme.NEON_WORD_LINE_THICKNESS
import com.example.a2.ui.theme.neonUnderline
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.care.DoseState
import com.example.a2.care.Slot
import com.example.a2.ui.theme.NeonCheck
import com.example.a2.ui.theme.NeonGreen
import com.example.a2.ui.theme.NeonTick
import com.example.a2.ui.theme.NeonVerticalDivider

// The sections of the Calendar page below the month (2026-11-27), drawn from plain values: the Supplements (the day's tablets, close together), the Skin care (one row: the evening before, the day's, the next), the To
// do list and the Record (the day's habits: press one to record it, hold it for its figures), each under its own title box (2026-12-13). Plain Compose + Material3 with no Android classes, so the desktop project can draw them at phone size in its tests. They hold no data: the
// stateful pieces in UpcomingSection.kt, CareCards.kt and CalendarScreen.kt read the phone's records and hand these what to draw and what to do when something is pressed. They have no box round them — the page puts
// a line of white neon between one section and the next.

/** How the controls of the sections get their Reference-mode number (the phone's `refId`): the page passes one in, everywhere else it draws nothing. */
val LocalSectionRef = staticCompositionLocalOf<(String) -> Modifier> { { Modifier } }

@Composable
private fun ref(id: String): Modifier = LocalSectionRef.current(id)

private val NegativeRed = Color(0xFFEB5757)

/** The room beside and above what is in a section under the month, in dp: close to the edges and to the lines of white neon, to save room (2026-12-14; it was 14 and 4). */
internal const val SECTION_SIDE_DP = 6
internal const val SECTION_PAD_DP = 1

/** The side of the small round buttons in the section headers (the "+", the gear): smaller than a card's 30 dp so the headers stay a thin row. */
internal const val SECTION_BUTTON_DP = 26

@Composable
internal fun SectionButton(glyph: String, modifier: Modifier = Modifier, width: Dp = SECTION_BUTTON_DP.dp, onClick: () -> Unit) {
    Box(
        modifier = modifier.width(width).height(SECTION_BUTTON_DP.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(glyph, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface) }
}

/** A points figure as text: "+5" for what is earned, "−15" (a real minus sign) for what a bad habit costs, "0" for something that isn't scored. */
internal fun pointsText(points: Int): String = when {
    points < 0 -> "−${-points}"
    points == 0 -> "0"
    else -> "+$points"
}

/** The points something is worth, as a small muted "+5" beside (or under) it — for a dose, earned only when it is taken, never twice; for a bad habit a red-tinted "−15". */
@Composable
internal fun PointsTag(points: Int, modifier: Modifier = Modifier) {
    Text(
        pointsText(points),
        style = MaterialTheme.typography.labelSmall,
        color = if (points < 0) NegativeRed.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        maxLines = 1,
        softWrap = false,
        modifier = modifier,
    )
}

/** The colour of a time of day's name on the Supplements section (the desktop's): morning a pale gold, midday orange, evening a periwinkle blue, training a teal. */
internal fun Slot.tint(): Color = when (this) {
    Slot.MORNING -> Color(0xFFE9C46A)
    Slot.MIDDAY -> Color(0xFFF4A261)
    Slot.EVENING -> Color(0xFF7B9CFF)
    Slot.TRAINING -> Color(0xFF4FD1C5)
}

/** A time of day's name as the Supplements section writes it: one short word. */
internal fun Slot.shortName(): String = when (this) {
    Slot.MORNING -> "MORNING"
    Slot.MIDDAY -> "MIDDAY"
    Slot.EVENING -> "EVENING"
    Slot.TRAINING -> "TRAINING"
}

// ---- Tasks and Skin care side by side ----

/** One line of the Tasks list as it is drawn: what it is, how far off, how strongly (a repeating thing far from its day is dim) and whether it is overdue. [key] is what a press reports. */
internal data class TaskRowView(val key: String, val emoji: String?, val title: String, val time: String?, val label: String, val overdue: Boolean, val strength: Float)

/**
 * The row under the month: the Tasks on the left and the Skin care on the right, a line of neon standing between them. Each half is [left] / [right]; they share the width and the height of the taller one.
 */
@Composable
internal fun TasksAndSkinRow(left: @Composable () -> Unit, right: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(modifier = Modifier.weight(1f).padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)) { left() }
        NeonVerticalDivider()
        Box(modifier = Modifier.weight(1f).padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp)) { right() }
    }
}

/** How faded the red "7 days" of an overdue thing is (2026-12-13: "-69 brightness"), and how far the ticks of the To do list stand in from the right edge, in dp. */
internal const val OVERDUE_ALPHA = 0.69f
private const val TICK_INSET_DP = 6

/**
 * The To do box: its title, the fold arrow and, at the top right, one button (✎＋) that adds a task or an event or changes when the repeating things show up (2026-12-13: there was a "+" beside the title, a pencil, and a
 * row of the repeating things with a second "+" at the bottom). Under it the list — each row is its emoji in full colour, the title with how far off it is on the same line (an overdue one in red) and a tick that marks
 * it done, a little in from the right edge. [doneNote] says so when a tick would record another day than today.
 */
@Composable
internal fun TasksHalf(
    rows: List<TaskRowView>,
    doneNote: String?,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAdd: () -> Unit,
    onRowClick: (String) -> Unit,
    onTick: (String) -> Unit,
    modifier: Modifier = Modifier,
    // "When recurring things show up", in the menu of the button at the top right (which things keep reminding, and from how many days before).
    onEdit: (() -> Unit)? = null,
    menuOpen: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(menuOpen) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = SECTION_BUTTON_DP.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("To do", modifier = Modifier.clickable(onClick = onToggleExpanded).then(ref("0.3.1")))
            Text(if (expanded) "▴" else "▾", fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp).clip(CircleShape).clickable(onClick = onToggleExpanded).padding(horizontal = 6.dp, vertical = 4.dp))
            Spacer(Modifier.weight(1f))
            Box {
                SectionButton("✎＋", modifier = ref("0.14.10"), width = 46.dp, onClick = { menu = true })
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(modifier = ref("0.14.11"), text = { Text("Add a task or event") }, onClick = { menu = false; onAdd() })
                    if (onEdit != null) DropdownMenuItem(modifier = ref("0.14.12"), text = { Text("When recurring things show up") }, onClick = { menu = false; onEdit() })
                }
            }
        }
        if (expanded) {
            if (doneNote != null) Text(doneNote, style = MaterialTheme.typography.labelSmall, color = colors.primary, modifier = Modifier.padding(top = 2.dp))
            if (rows.isEmpty()) {
                Text("Nothing to do", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            } else {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().alpha(row.strength).clickable { onRowClick(row.key) }.then(ref("0.14.4")),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // One line each (2026-12-14): the emoji by the edge, the title (cut with "…", never wrapped), how far off it is, and an event's time, all beside one another.
                        if (row.emoji != null) Text(row.emoji, fontSize = 15.sp, maxLines = 1, softWrap = false, modifier = Modifier.padding(end = 5.dp))
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Text(row.title, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Text(
                                if (row.overdue) row.label.removeSuffix(" overdue") else row.label,
                                fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, softWrap = false,
                                fontWeight = if (row.overdue) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (row.overdue) colors.error.copy(alpha = OVERDUE_ALPHA) else colors.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                            row.time?.let { Text(it, fontSize = 10.sp, lineHeight = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp)) }
                        }
                        NeonTick(done = false, box = 28.dp, modifier = ref("0.14.5"), onClick = { onTick(row.key) })
                        Spacer(Modifier.width(TICK_INSET_DP.dp))
                    }
                }
            }
        }
    }
}

/** One product choice for an evening: its short code ("N"), its name, its colour and whether it is the one in use. [key] is what choosing it reports. */
internal data class SkinChoiceView(val key: String, val letter: String, val label: String, val color: Color, val current: Boolean)

/** The evening either side of the one shown: its short name and colour. */
internal data class SkinSideView(val short: String, val color: Color)

/** The Skin care row as it is drawn: the day's evening ([dayLabel], written only in the menu that changes it — the date header above says the day), what goes on it, where it stands, and the choices for changing it. */
internal data class SkinHalfView(
    val dayLabel: String,
    val isToday: Boolean,
    val letter: String,
    val label: String,
    val color: Color,
    val rest: Boolean,
    val skipped: Boolean,
    val done: Boolean,
    val tickable: Boolean,
    val choices: List<SkinChoiceView>,
    /** Whether this evening was picked by hand (so "Follow the plan again" is offered). */
    val picked: Boolean,
    /** [label] as short as the row needs it ("Vit C"). */
    val short: String = label,
    /** The last evening before it with something on, and the next one after it. */
    val before: SkinSideView? = null,
    val after: SkinSideView? = null,
    /** The day, as a number: the row slides the right way when it changes. */
    val day: Long = 0L,
    /** The rest nights between [before] and the day, and between the day and [after]: each one's day of the month, drawn as an "R" (2026-12-16). */
    val restBefore: List<Int> = emptyList(),
    val restAfter: List<Int> = emptyList(),
    /** The day's own date when it is a rest night ("Sat 13"). */
    val restDay: String = "",
    /** The UV for today, tomorrow and the day after (null = not forecast); empty = no forecast at all. */
    val uv: List<UvView?> = emptyList(),
    /** The evenings after the day, for the drop-down under the title. */
    val next: List<SkinNextView> = emptyList(),
    /** A rest evening that has come: a faint tick that asks what was used after all. */
    val askUsed: Boolean = false,
    /** The day's own evening when it was missed (empty otherwise), and those among the rest nights either side that were: each gets a red "!" (2026-12-23). */
    val missed: List<SkinMissedView> = emptyList(),
    val missedBefore: List<SkinMissedView> = emptyList(),
    val missedAfter: List<SkinMissedView> = emptyList(),
)

/** A missed evening: its day, as a number and in words ("Tue 22"), and what was meant to go on it ([key] is what recording it reports). */
internal data class SkinMissedView(val day: Long, val date: String, val key: String, val letter: String, val name: String, val color: Color)

/** A UV figure in the colour of its band. */
internal data class UvView(val figure: Int, val color: Color)

/** One coming evening in the drop-down: its day ("Thu 17"), what goes on it and that day's UV. */
internal data class SkinNextView(val date: String, val letter: String, val name: String, val color: Color, val rest: Boolean, val uv: UvView?, val missed: SkinMissedView? = null, val today: Boolean = false)

/** The ✓ of a rest evening that has come, fainter than one waiting to be ticked. */
private const val SKIN_REST_TICK_ALPHA = 0.18f

/** The soft red of the "!" beside an evening that was missed (2026-12-23). */
private val SKIN_MISSED_RED = Color(0xFFFF7A6B)

/** "R" and "Rest" are a shade quieter than a product (2026-12-23: "not that faded … 75%", as on the PC). */
private const val SKIN_REST_ALPHA = 0.75f

/** "Today" instead of the present day's date, with a thin line of white neon under it (2026-12-23, as on the PC). */
@Composable
private fun SkinToday(fontSize: TextUnit, modifier: Modifier = Modifier) {
    Text("Today", fontSize = fontSize, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false, modifier = modifier.neonUnderline(thickness = NEON_WORD_LINE_THICKNESS).padding(bottom = 1.dp))
}

/**
 * The Skin care, one row (2026-12-13): the last evening used on the left, the day's in the middle — its short code and name, or an "R" on a rest night — the next one on the right, and a tick at
 * the far end when it can have been done (today and earlier). Rest nights in between are an "R" each, with the day of the month under it. Nothing in the row is faded, and an evening that was missed has a slightly red "!"
 * beside its "R" (or "Rest"), which lists what was meant to go on and records it (2026-12-23). A press on the title drops down the coming evenings, and the UV for today,
 * tomorrow and the day after sits in the middle of the title (2026-12-16). HOLD the day's to change it for that evening (the later evenings are planned again at once). The row slides as the date header's day changes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SkinHalf(
    view: SkinHalfView,
    onTick: () -> Unit,
    onChoose: (String) -> Unit,
    onFollowPlan: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    menuOpen: Boolean = false,
    moreOpen: Boolean = false,
    /** What was used on a rest evening, chosen from its faint tick. */
    onUsed: (String) -> Unit = {},
    /** A missed evening put back, chosen from its red "!". */
    onRecord: (SkinMissedView) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    var choosing by remember { mutableStateOf(menuOpen) }
    var asking by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(moreOpen) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = SECTION_BUTTON_DP.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(modifier = Modifier.clickable { more = !more }.then(ref("0.23.16")), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Skin care")
                Text(if (more) "▴" else "▾", fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp))
            }
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) { UvStrip(view.uv, ref("0.23.18")) }
            // The pencil (2026-12-01): change the product for this evening (the same choices as holding its name), or add one back.
            if (!view.choices.isEmpty()) SectionButton("✎", modifier = Modifier.padding(end = 4.dp).then(ref("0.23.11")), onClick = { choosing = true })
            SectionButton("⚙", modifier = ref("0.23.6"), onClick = onSettings)
        }
        AnimatedContent(
            targetState = view,
            contentKey = { it.day },
            transitionSpec = {
                val way = if (targetState.day > initialState.day) 1 else -1
                (slideInHorizontally(tween(320)) { way * it / 2 } + fadeIn(tween(320))) togetherWith (slideOutHorizontally(tween(320)) { -way * it / 2 } + fadeOut(tween(220))) using SizeTransform(clip = true)
            },
            label = "skinRow",
        ) { shown ->
            val evening = "Evening of ${shown.dayLabel}" // the heading of the menus that change it: the date header above says the day everywhere else
            Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // The two sides share what the day in the middle leaves, so its name is never squeezed, however many rest nights there are.
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    SkinSide(shown.before, TextAlign.End, Modifier.weight(1f).then(ref("0.23.12")))
                    RestMarks(shown.restBefore, shown.missedBefore, ref("0.23.14"), ref("0.23.22"), onRecord)
                }
                Box(contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            // Holding it opens the choices; a plain press does nothing, so a finger passing over it cannot change the evening.
                            .combinedClickable(onClick = {}, onLongClick = { choosing = true })
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                            .then(ref("0.23.1")),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (shown.rest) {
                            val quiet = colors.onSurface.copy(alpha = SKIN_REST_ALPHA)
                            Text("R", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = quiet, maxLines = 1)
                            if (shown.restDay.isNotEmpty() && shown.isToday) SkinToday(11.sp, Modifier.padding(start = 6.dp))
                            else if (shown.restDay.isNotEmpty()) Text(shown.restDay, fontSize = 11.sp, maxLines = 1, softWrap = false, color = quiet, modifier = Modifier.padding(start = 6.dp))
                            if (shown.missed.isNotEmpty()) MissedMark(shown.missed, Modifier.padding(start = 2.dp).then(ref("0.23.21")), onRecord = onRecord)
                        } else {
                            NeonLetter(shown.letter, shown.color, width = if (shown.letter.length > 1) 26.dp else 20.dp, height = 20.dp, size = if (shown.letter.length > 1) 13.sp else 16.sp, strength = if (shown.skipped) 0.45f else 1f)
                            Text(shown.short, fontSize = 13.sp, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold, color = colors.onSurface, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    DropdownMenu(expanded = choosing && shown.day == view.day, onDismissRequest = { choosing = false }) {
                        Text(evening, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        shown.choices.forEach { choice ->
                            SkinChoiceItem(choice, ref("0.23.3")) { onChoose(choice.key); choosing = false }
                        }
                        if (shown.picked) {
                            DropdownMenuItem(modifier = ref("0.23.4"), text = { Text("Follow the plan again", color = colors.primary) }, onClick = { onFollowPlan(); choosing = false })
                        }
                    }
                }
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // With the coming evenings dropped down they say what follows, so the row does not say it a second time (2026-12-23).
                    if (!more) {
                        RestMarks(shown.restAfter, shown.missedAfter, ref("0.23.15"), ref("0.23.23"), onRecord)
                        SkinSide(shown.after, TextAlign.Start, Modifier.weight(1f).then(ref("0.23.13")))
                    }
                }
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    if (shown.tickable) NeonTick(done = shown.done, box = 34.dp, modifier = ref("0.23.2"), onClick = onTick)
                    // A rest evening that has come: the faint tick asks what was used after all, and records it (a rest night had nothing to press).
                    else if (shown.askUsed) {
                        Box(modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).clickable { asking = true }.then(ref("0.23.19")), contentAlignment = Alignment.Center) {
                            NeonCheck(done = false, presumed = false, size = 19.dp, idle = Color.White.copy(alpha = SKIN_REST_TICK_ALPHA))
                        }
                        DropdownMenu(expanded = asking && shown.day == view.day, onDismissRequest = { asking = false }) {
                            Text("$evening — what did you use?", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                            shown.choices.filter { it.letter != "R" }.forEach { choice ->
                                SkinChoiceItem(choice, ref("0.23.20")) { onUsed(choice.key); asking = false }
                            }
                        }
                    }
                }
            }
            }
        }
        // The coming evenings, dropped down from the title.
        if (more) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                view.next.forEach { evening -> SkinNextRow(evening, ref("0.23.17"), onRecord) }
            }
        }
    }
}

/** One product in an evening's menu: its coloured code and its name, ticked when it is the one in use. */
@Composable
private fun SkinChoiceItem(choice: SkinChoiceView, modifier: Modifier, onClick: () -> Unit) {
    DropdownMenuItem(
        modifier = modifier,
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeonLetter(choice.letter, choice.color, width = if (choice.letter.length > 1) 26.dp else 18.dp, height = 18.dp, size = if (choice.letter.length > 1) 12.sp else 14.sp)
                Text(
                    choice.label + if (choice.current) "  ✓" else "",
                    fontWeight = if (choice.current) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        },
        onClick = onClick,
    )
}

/** The UV for today, tomorrow and the day after, each in its band's colour, today's in bold; nothing without a forecast. */
@Composable
private fun UvStrip(days: List<UvView?>, modifier: Modifier) {
    if (days.isEmpty()) return
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text("UV", fontSize = 10.sp, color = grey, maxLines = 1, softWrap = false, modifier = Modifier.padding(end = 5.dp))
        days.forEachIndexed { at, day ->
            if (at > 0) Text("·", fontSize = 12.sp, color = grey.copy(alpha = 0.6f), modifier = Modifier.padding(horizontal = 4.dp))
            Text(
                day?.figure?.toString() ?: "–",
                fontSize = if (at == 0) 14.sp else 12.sp,
                fontWeight = if (at == 0) FontWeight.Bold else FontWeight.SemiBold,
                color = day?.color?.copy(alpha = if (at == 0) 1f else 0.85f) ?: grey,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** The rest nights between two evenings: an "R" for each (three or more are one "R" and how many), the day of the month under it, and a red "!" after them when any of them was in fact missed. */
@Composable
private fun RestMarks(days: List<Int>, missed: List<SkinMissedView>, modifier: Modifier, markModifier: Modifier, onRecord: (SkinMissedView) -> Unit) {
    if (days.isEmpty()) return
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = SKIN_REST_ALPHA)
    Row(modifier = modifier.padding(horizontal = 2.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        (if (days.size <= 2) days.map { it.toString() } else listOf("×${days.size}")).forEach { under ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 13.dp)) {
                Text("R", fontSize = 13.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = ink, maxLines = 1)
                Text(under, fontSize = 8.sp, lineHeight = 9.sp, color = ink, maxLines = 1, softWrap = false)
            }
        }
        if (missed.isNotEmpty()) MissedMark(missed, markModifier, onRecord = onRecord)
    }
}

/**
 * The slightly red "!" beside an "R" or "Rest" that is really a missed evening (2026-12-23: "an exclamation mark beside the rest … the item that was meant to be on it, and then I can click on it"): a tap lists what was
 * meant to go on, and pressing it there records it as used that evening ([onRecord]). One "!" can stand for several evenings (the rest marks). [height] is how tall its touch area is.
 */
@Composable
private fun MissedMark(missed: List<SkinMissedView>, modifier: Modifier, height: Dp = 28.dp, onRecord: (SkinMissedView) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    Box(modifier = modifier.size(width = 20.dp, height = height).clip(RoundedCornerShape(8.dp)).clickable { asking = true }, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.size(15.dp).clip(CircleShape).background(SKIN_MISSED_RED.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Text("!", fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight.ExtraBold, color = SKIN_MISSED_RED)
        }
        DropdownMenu(expanded = asking, onDismissRequest = { asking = false }) {
            Text("Missed. Used it? Tap to put it back", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            missed.forEach { evening ->
                DropdownMenuItem(
                    modifier = ref("0.23.25"),
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NeonLetter(evening.letter, evening.color, width = if (evening.letter.length > 1) 26.dp else 18.dp, height = 18.dp, size = if (evening.letter.length > 1) 12.sp else 14.sp)
                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                Text(evening.name, fontWeight = FontWeight.Bold)
                                Text(evening.date, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    onClick = { asking = false; onRecord(evening) },
                )
            }
        }
    }
}

/** A product's letter written as neon in its colour, with nothing behind it (2026-12-21, as on the PC). */
@Composable
private fun NeonLetter(letter: String, color: Color, width: Dp, height: Dp, size: TextUnit, strength: Float = 1f) {
    val glow = with(LocalDensity.current) { 1.dp.toPx() }
    val written = LocalTextStyle.current.copy(fontSize = size, lineHeight = size, fontWeight = FontWeight.ExtraBold)
    // Like a neon tube: a wide soft halo painted behind (paint only, so there is still one letter on the screen), then the bright letter with a tight glow of its own.
    val halo = rememberTextMeasurer().measure(letter, written.copy(color = color.copy(alpha = strength), shadow = Shadow(color.copy(alpha = strength), blurRadius = 16f * glow)), softWrap = false, maxLines = 1)
    Box(
        Modifier.size(width, height).drawBehind { drawText(halo, topLeft = Offset((this.size.width - halo.size.width) / 2f, (this.size.height - halo.size.height) / 2f)) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            letter,
            style = written.copy(color = lerp(color, Color.White, 0.2f).copy(alpha = strength.coerceAtLeast(0.45f)), shadow = Shadow(color.copy(alpha = strength), blurRadius = 6f * glow)),
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** One coming evening: its day, its letter and name (or "Rest", with the red "!" if it was missed) and that day's UV. */
@Composable
private fun SkinNextRow(evening: SkinNextView, modifier: Modifier, onRecord: (SkinMissedView) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.width(54.dp)) {
            if (evening.today) SkinToday(12.sp) else Text(evening.date, fontSize = 12.sp, lineHeight = 16.sp, color = colors.onSurfaceVariant, maxLines = 1, softWrap = false)
        }
        NeonLetter(evening.letter, evening.color, width = if (evening.letter.length > 1) 22.dp else 16.dp, height = 16.dp, size = if (evening.letter.length > 1) 11.sp else 13.sp)
        Row(modifier = Modifier.weight(1f).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(evening.name, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, color = if (evening.rest) colors.onSurface.copy(alpha = SKIN_REST_ALPHA) else colors.onSurface, modifier = Modifier.weight(1f, fill = false))
            evening.missed?.let { MissedMark(listOf(it), Modifier.padding(start = 2.dp).then(ref("0.23.24")), height = 20.dp, onRecord = onRecord) }
        }
        evening.uv?.let { Text("UV ${it.figure}", fontSize = 11.sp, lineHeight = 16.sp, color = it.color.copy(alpha = 0.85f), maxLines = 1, softWrap = false) }
    }
}

/** An evening either side of the day's: only its short name, in its colour. */
@Composable
private fun SkinSide(side: SkinSideView?, align: TextAlign, modifier: Modifier) {
    Text(side?.short.orEmpty(), fontSize = 12.sp, maxLines = 1, softWrap = false, textAlign = align, color = side?.color ?: Color.Transparent, modifier = modifier.padding(horizontal = 4.dp))
}

// ---- Record ----

/**
 * One habit of the Record: its emoji and colour, whether it is recorded on the day, what it is worth there (null for a habit with no figure), its line of figures and, for a few, a neon colour of their own. A minus
 * habit that can have a break carries its mark ([breakMark], "⏳ 84d") and the days chosen ([breakDays]).
 */
internal data class JournalHabitView(
    val id: Long, val emoji: String, val color: Color, val on: Boolean, val points: Int?, val figures: String = "", val glow: Color? = null, val breakMark: String? = null, val breakDays: Int = 0,
)

/**
 * The Record (2026-12-13: the Journal and the Habits box in one, so no habit is shown twice): the day's habits as emoji — press one to record it on the day picked, press it again to take that back, with what it is worth
 * under it (green, or red for a bad habit). HOLD one to see its figures (streak, last time, total: what the Habits box showed) under the row; hold it again to put them away. The ✎ opens Habit Notes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecordSection(
    open: Boolean,
    onToggle: () -> Unit,
    habits: List<JournalHabitView>,
    onHabit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onNotes: (() -> Unit)? = null,
    heldAtFirst: Long? = null,
    // The lengths a break can be given (days and words), and what a choice does.
    breakChoices: List<Pair<Int, String>> = emptyList(),
    onBreak: (Long, Int) -> Unit = { _, _ -> },
) {
    val colors = MaterialTheme.colorScheme
    var held by rememberSaveable { mutableStateOf(heldAtFirst) }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_DP.dp, vertical = SECTION_PAD_DP.dp)) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = SECTION_BUTTON_DP.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Record", modifier = Modifier.clickable(onClick = onToggle).then(ref("0.35.1")))
            Text(if (open) "▴" else "▾", fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp).clip(CircleShape).clickable(onClick = onToggle).padding(horizontal = 6.dp, vertical = 4.dp))
            Spacer(Modifier.weight(1f))
            if (onNotes != null) SectionButton("✎", modifier = ref("0.3.3"), onClick = onNotes)
        }
        if (open) {
            if (habits.isEmpty()) {
                Text("Nothing to record yet.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.then(ref("0.35.2"))) {
                    habits.forEach { habit -> RecordButton(habit, breakChoices, onBreak = { onBreak(habit.id, it) }, onClick = { onHabit(habit.id) }, onHold = { held = if (held == habit.id) null else habit.id }) }
                }
                habits.firstOrNull { it.id == held }?.takeIf { it.figures.isNotEmpty() }?.let { habit ->
                    Text(habit.figures, style = MaterialTheme.typography.bodySmall, color = habit.color, modifier = Modifier.padding(top = 3.dp).then(ref("0.3.6")))
                }
            }
        }
    }
}

/** One habit of the Record: only its emoji, with a neon round it in the colour most of the emoji is while it is recorded on the day (no box — see emojiGlow), with what it is worth under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordButton(habit: JournalHabitView, breakChoices: List<Pair<Int, String>>, onBreak: (Int) -> Unit, onClick: () -> Unit, onHold: () -> Unit) {
    val glow = habit.glow ?: rememberEmojiColor(habit.emoji, habit.color)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick, onLongClick = onHold)
                .padding(vertical = 3.dp, horizontal = 8.dp)
                .then(ref("0.35.4")),
            contentAlignment = Alignment.Center,
        ) { Text(habit.emoji, fontSize = 20.sp, lineHeight = 23.sp, maxLines = 1, softWrap = false, modifier = Modifier.emojiGlow(habit.on, glow).alpha(if (habit.on) 1f else 0.7f)) }
        if (habit.points != null) HabitPointsTag(habit.points)
        if (habit.breakMark != null) BreakMark(habit.breakMark, habit.breakDays, breakChoices, onBreak)
    }
}

/** The mark under a minus habit (2026-12-25): tap it to say how long to wait before the next time. */
@Composable
private fun BreakMark(mark: String, breakDays: Int, choices: List<Pair<Int, String>>, onChoose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(contentAlignment = Alignment.Center) {
        Text(
            mark, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false,
            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { open = true }.padding(horizontal = 4.dp, vertical = 2.dp).then(ref("0.35.5")),
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text("Break before the next time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            choices.forEach { (days, words) ->
                DropdownMenuItem(text = { Text(words) }, trailingIcon = { if (days == breakDays) Text("✓") }, onClick = { open = false; onChoose(days) })
            }
        }
    }
}

/** What a habit is worth, under its emoji: green "+10", or red "−15" for a bad one. */
@Composable
private fun HabitPointsTag(points: Int) {
    Text(
        pointsText(points), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
        color = when {
            points > 0 -> Color(0xFF4ADE80)
            points < 0 -> NegativeRed
            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        },
    )
}

// ---- Supplements ----

/** One dose of the day as the Supplements drop-down draws it: [key] is what a press reports; [mix] is what a mixture is made of, in small type under its name (the morning shot's; empty for the others). */
internal data class DoseView(val key: String, val name: String, val slot: Slot, val state: DoseState, val points: Int, val mix: String = "")

/** An unticked supplement's ✓: a faint green, so it can be seen (the desktop's SUPPLEMENT_IDLE_TICK). */
private val SUPPLEMENT_IDLE_TICK = Color(0xFF39FF14).copy(alpha = 0.4f)

/**
 * The Supplements drop-down: closed it is one thin row — the name and how many of the day's doses are taken (the day is the header above the sections); open it lists the doses by the time of day they are taken (morning, midday, evening, training),
 * each time of day's name at the left and its tablets beside it as small chips that run along the row and wrap on to the next — close together, no air between the lines. Press a chip to tick that dose (press it
 * again to take the tick back); a day still to come has no ticks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SupplementsSection(
    open: Boolean,
    onToggle: () -> Unit,
    doses: List<DoseView>,
    tickable: Boolean,
    onDose: (String) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    // A + beside the ⚙ (2026-12-01): add a supplement of your own (it opens the settings window, where the form is).
    onAdd: (() -> Unit)? = null,
    // Whether it can be folded away: another day than today's always shows its whole list, so what was taken on it is seen.
    foldable: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val taken = doses.count { it.state.countsAsTaken }
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SECTION_SIDE_DP.dp, vertical = SECTION_PAD_DP.dp)) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = SECTION_BUTTON_DP.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.weight(1f).heightIn(min = SECTION_BUTTON_DP.dp).clip(RoundedCornerShape(8.dp)).then(if (foldable) Modifier.clickable(onClick = onToggle) else Modifier).then(ref("0.24.8")),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionTitle("Supplements")
                if (doses.isNotEmpty()) {
                    Text(
                        "$taken of ${doses.size}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                        color = if (taken == doses.size) NeonGreen else colors.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (foldable) Text(if (open) "▴" else "▾", fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
            }
            if (onAdd != null) SectionButton("+", modifier = Modifier.padding(end = 4.dp).then(ref("0.24.13")), onClick = onAdd)
            SectionButton("⚙", modifier = ref("0.24.11"), onClick = onSettings)
        }
        if (open) {
            if (doses.isEmpty()) Text("Nothing to take on this day", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp).then(ref("0.24.9")))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.then(ref("0.24.12"))) {
                Slot.entries.forEach { slot ->
                    val inSlot = doses.filter { it.slot == slot }
                    if (inSlot.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                slot.shortName(), fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, color = slot.tint(), maxLines = 1, softWrap = false,
                                modifier = Modifier.width(52.dp).padding(top = 6.dp),
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(1.dp), modifier = Modifier.weight(1f)) {
                                inSlot.forEach { dose -> DoseChip(dose, tickable, onClick = { onDose(dose.key) }) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoseChip(dose: DoseView, tickable: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val taken = dose.state == DoseState.TAKEN
    // No box round it (2026-12-14): its name, its points and its tick.
    Row(
        modifier = Modifier
            .heightIn(min = 24.dp)
            .clip(RoundedCornerShape(6.dp))
            .then(if (tickable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(end = 2.dp)
            .then(ref("0.24.10")),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = if (dose.mix.isEmpty()) 0.dp else 3.dp)) {
            Text(
                dose.name, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                color = if (dose.state == DoseState.NOT_TAKEN) colors.onSurfaceVariant else colors.onSurface,
            )
            // What the morning shot is a mixture of (2026-11-29): one group, one tick — the words are the same as on the desktop.
            if (dose.mix.isNotEmpty()) {
                Text(dose.mix, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 2, color = colors.onSurfaceVariant, modifier = Modifier.widthIn(max = 210.dp))
            }
        }
        PointsTag(dose.points)
        if (tickable) NeonCheck(done = taken, presumed = dose.state == DoseState.PRESUMED, size = 14.dp, idle = SUPPLEMENT_IDLE_TICK)
    }
}
