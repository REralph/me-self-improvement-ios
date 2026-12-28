package com.example.a2.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a2.care.CareRepository
import com.example.a2.care.addedDosesOn
import com.example.a2.care.cardName
import com.example.a2.care.supplementState
import com.example.a2.care.DayRoutine
import com.example.a2.care.EveningKind
import com.example.a2.care.RetiredProductsRepository
import com.example.a2.care.UvBasis
import com.example.a2.care.UvForecastRepository
import com.example.a2.care.UvLookup
import com.example.a2.care.UvTier
import com.example.a2.care.Supplement
import com.example.a2.care.availableKinds
import com.example.a2.care.buildWorkSchedule
import com.example.a2.care.mix
import com.example.a2.care.planRoutine
import com.example.a2.care.planZinc
import com.example.a2.care.vitaminEntries
import com.example.a2.care.withoutProducts
import com.example.a2.data.AppDatabase
import com.example.a2.data.WorkSchedule
import com.example.a2.link.linkWorkCoveredDays
import com.example.a2.link.linkWorkShifts
import com.example.a2.ui.theme.DevId
import com.example.a2.ui.theme.refId
import com.example.a2.vitality.VitalityRepository
import com.example.a2.vitality.dosePointsOf
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

// The phone's copies of the desktop Calendar's Skin care card (PC1.5) and Supplements card (PC1.8), as they are drawn since 2026-11-27: the Skin care is a half under the month (one evening at a time, the day
// picked), the Supplements a drop-down under the Journal. Both are drawn from the SAME record ([CareRepository], which the desktop reads and changes through Desktop link)
// with the SAME planners (the care/ package is an identical copy of the desktop's), so what they show is always the same; only the layout is fitted to the smaller screen. What is drawn is in SectionsContent.kt.

private val careDayFmt = DateTimeFormatter.ofPattern("EEE d MMM")

private fun EveningKind.color(): Color = when (this) {
    EveningKind.GLYCOLIC -> Color(0xFFEF8FA8)
    EveningKind.TONER -> Color(0xFFB993F5)
    EveningKind.CALM -> Color(0xFF63C7C1)
    EveningKind.BRIGHTEN -> Color(0xFFF2B866)
    EveningKind.BOTH -> Color(0xFFA3C77B)
    EveningKind.REST -> Color(0xFF9AA0B4)
    EveningKind.ARBUTIN -> Color(0xFF7FB2F0)
}

/** G(lycolic treatment), T(oner), N(iacinamide), A(lpha arbutin), C (Vitamin C), NC (niacinamide with Vitamin C), R(est) — the same codes as on the desktop. */
private fun EveningKind.letter(): String = when (this) {
    EveningKind.GLYCOLIC -> "G"
    EveningKind.TONER -> "T"
    EveningKind.CALM -> "N"
    EveningKind.BRIGHTEN -> "C"
    EveningKind.BOTH -> "NC"
    EveningKind.REST -> "R"
    EveningKind.ARBUTIN -> "A"
}

/** The same as short as the Skin care row needs it (2026-12-13: "a short text form, just enough to understand"). */
private fun EveningKind.short(): String = when (this) {
    EveningKind.GLYCOLIC -> "Findley"
    EveningKind.TONER -> "Toner"
    EveningKind.CALM -> "Niacin."
    EveningKind.BRIGHTEN -> "Vit C"
    EveningKind.BOTH -> "C+Niacin."
    EveningKind.REST -> "R"
    EveningKind.ARBUTIN -> "Arbutin"
}

/** The Fourth Better work times in the planner's own type (it plans around the shifts and the sun). */
internal fun WorkSchedule.forCare() = buildWorkSchedule(linkWorkShifts(this), linkWorkCoveredDays(this))

/** The days a workout was recorded — when the amino acids are taken. */
@Composable
internal fun trainedDays(): Set<LocalDate> {
    val context = LocalContext.current
    val days by produceState(emptySet<LocalDate>(), context) {
        AppDatabase.getInstance(context).trainedDays()
            .collect { value = it }
    }
    return days
}

/** How many evenings after tonight the plan is worked out when a later day is picked (a day further off than that says there is no plan for it). */
internal const val SKIN_MAX_AHEAD_DAYS = 120

/** How far ahead the plan is worked out at the least: tonight and the next two nights (the nights after a change are planned again at once). */
internal const val SKIN_DAYS_AFTER = 2

/** How far past the day shown the plan is worked out, to find the next evening with something on (rest nights in a row are few). */
internal const val SKIN_ROW_AHEAD = 10

/**
 * What the evening is called on the Skin care half: its day, date and month, "Wed 9 Dec" — every evening the same way, today's too (2026-12-09: "show me the day, the date and the month, and then beside it the skincare
 * routine"; today's is in bold).
 */
internal fun skinDayLabel(date: LocalDate): String = date.format(careDayFmt)

private val restDayFmt = DateTimeFormatter.ofPattern("EEE d")

/** The rest nights strictly between [from] and [to], oldest first: each is drawn as an "R" between the two evenings. */
internal fun restNights(from: LocalDate, to: LocalDate): List<LocalDate> = (1 until ChronoUnit.DAYS.between(from, to)).map(from::plusDays)

/** How many evenings the drop-down under the Skin care title shows. */
internal const val SKIN_AHEAD_ROWS = 7

/** The colour of a UV figure: the WHO bands (low below 3, moderate 3-5, high 6 and over), as on the desktop. */
private fun uvColor(tier: UvTier): Color = when (tier) {
    UvTier.LOW -> Color(0xFF9FD6A8)
    UvTier.MODERATE -> Color(0xFFF2C14E)
    UvTier.HIGH -> Color(0xFFFF7A6B)
}

/** [date]'s UV figure as it is written, or null when there is only the seasonal guess. */
private fun uvView(uv: UvLookup, date: LocalDate): UvView? = uv.on(date).let { reading ->
    reading.index?.takeIf { reading.basis == UvBasis.FORECAST }?.let { UvView(it.roundToInt(), uvColor(reading.tier)) }
}

/**
 * The Skin care, under the month (DevId 0.23): one row — the last evening used before the day picked on the left, the day picked in the middle (its short code and name, or "R" for a rest night, with a tick when it can
 * have been done: today and earlier) and the next evening on the right (2026-12-13). HOLD the middle to choose another product for that evening (the nights after it are planned again at once, so the routine stays even);
 * a tick is given, and taken back, by pressing it. A night with no tick was not done, and the plan moves on without it (see [planRoutine]).
 */
@Composable
fun SkinCareHalf(today: LocalDate, selected: LocalDate, workSchedule: WorkSchedule, onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { CareRepository.getInstance(context) }
    val care by repository.state.collectAsState()
    val work = remember(workSchedule) { workSchedule.forCare() }
    LaunchedEffect(today) {
        repository.change { it.copy(skin = it.skin.ensureStarted(today), vitamins = it.vitamins.ensureStarted(today)) }
    }
    val skin = care.skin
    // The products the user has taken off their list (one list with the desktop's): the plan is worked out and then leaves them out.
    val retired = skin.removed
    // Ones taken off on this phone before the list was shared move into the record, once.
    val ownList = remember { RetiredProductsRepository.getInstance(context) }
    LaunchedEffect(Unit) {
        ownList.retired.value.forEach { product ->
            repository.change { it.copy(skin = it.skin.setRemoved(product, true)) }
            ownList.restore(product)
        }
    }
    // The UV the plan goes by: the forecast for the town the desktop passed on, else the seasonal estimate.
    val sun = remember { UvForecastRepository.getInstance(context) }
    val sunDays by sun.days.collectAsState()
    LaunchedEffect(skin.town) {
        while (true) {
            sun.refresh(skin.town)
            delay(30 * 60_000L)
        }
    }
    val uv = remember(sunDays, today) { sunDays.lookup(System.currentTimeMillis()) }
    // The evening shown is the day picked on the Calendar.
    val shown = selected
    val ahead = (ChronoUnit.DAYS.between(today, shown).toInt() + SKIN_ROW_AHEAD).coerceIn(SKIN_DAYS_AFTER, SKIN_MAX_AHEAD_DAYS)
    val routine = remember(today, skin, work, uv, ahead) { planRoutine(today, skin.startedOn, ahead, skin.log, work, uv, skin.confirmFrom).withoutProducts(retired) }
    val day = routine.firstOrNull { it.date == shown }
    val log = skin.log
    // The evenings either side that had (or will have) something on: rest nights, and nights that were missed, are passed over.
    val before = routine.lastOrNull { it.date.isBefore(shown) && (log.usedOn(it.date) ?: it.eveningKind) != EveningKind.REST && !it.missed }
    val after = routine.firstOrNull { it.date.isAfter(shown) && (log.usedOn(it.date) ?: it.eveningKind) != EveningKind.REST && !it.missed }
    fun side(kind: EveningKind) = SkinSideView(kind.short(), kind.color())
    val beforeView = before?.let { side(log.usedOn(it.date) ?: it.eveningKind) }
    val afterView = after?.let { side(log.usedOn(it.date) ?: it.eveningKind) }
    val nightsBefore = before?.let { restNights(it.date, shown) }.orEmpty()
    val nightsAfter = after?.let { restNights(shown, it.date) }.orEmpty()
    val restBefore = nightsBefore.map { it.dayOfMonth }
    val restAfter = nightsAfter.map { it.dayOfMonth }
    // A missed evening reads "R" or "Rest" with a red "!", which says what was meant to go on and records it (2026-12-23).
    fun missedView(night: DayRoutine) = SkinMissedView(night.date.toEpochDay(), night.date.format(restDayFmt), night.eveningKind.name, night.eveningKind.letter(), night.eveningKind.label, night.eveningKind.color())
    fun missedAmong(nights: List<LocalDate>) = routine.filter { it.missed && it.date in nights }.map(::missedView)
    // The UV for today, tomorrow and the day after, in the middle of the title (none without a forecast).
    val strip = (0L..2L).map { uvView(uv, today.plusDays(it)) }.let { figures -> if (figures.all { it == null }) emptyList() else figures }
    val next = routine.filter { it.date.isAfter(shown) }.take(SKIN_AHEAD_ROWS).map {
        val kind = if (it.missed) EveningKind.REST else log.usedOn(it.date) ?: it.eveningKind
        SkinNextView(it.date.format(restDayFmt), kind.letter(), if (kind == EveningKind.REST) "Rest" else kind.label, kind.color(), kind == EveningKind.REST, uvView(uv, it.date), if (it.missed) missedView(it) else null, today = it.date == today)
    }

    DevId("0.23", "Skin care")
    val view = if (day == null) {
        SkinHalfView(skinDayLabel(shown), shown == today, "", "No plan for this day", EveningKind.REST.color(), rest = true, skipped = false, done = false, tickable = false, choices = emptyList(), picked = false, short = "R", before = beforeView, after = afterView, day = shown.toEpochDay(), restBefore = restBefore, restAfter = restAfter, uv = strip, next = next, missedBefore = missedAmong(nightsBefore), missedAfter = missedAmong(nightsAfter))
    } else {
        val kind = log.usedOn(day.date) ?: day.eveningKind
        val rest = kind == EveningKind.REST
        // An evening nobody ticked counts as a rest night (2026-11-29): it reads "Rest" like one, but its tick stays, so a forgotten evening can still be given late. A red "!" says it was missed (2026-12-23).
        val restLook = rest || day.missed
        SkinHalfView(
            dayLabel = skinDayLabel(day.date),
            isToday = day.date == today,
            letter = kind.letter(),
            label = if (restLook) "Rest" else kind.label,
            color = kind.color(),
            rest = restLook,
            skipped = false,
            done = log.doneOn(day.date),
            tickable = !rest && !day.date.isAfter(today),
            // A rest evening that has come can still have had something on: its faint tick asks what (2026-12-21).
            askUsed = rest && !day.date.isAfter(today),
            choices = availableKinds(retired).map { choice -> SkinChoiceView(choice.name, choice.letter(), choice.label, choice.color(), choice == kind) },
            picked = day.date in log.chosenKinds,
            short = if (restLook) "R" else kind.short(),
            before = beforeView,
            after = afterView,
            day = day.date.toEpochDay(),
            restBefore = restBefore,
            restAfter = restAfter,
            restDay = if (restLook) day.date.format(restDayFmt) else "",
            uv = strip,
            next = next,
            missed = if (day.missed) listOf(missedView(day)) else emptyList(),
            missedBefore = missedAmong(nightsBefore),
            missedAfter = missedAmong(nightsAfter),
        )
    }
    SkinHalf(
        view = view,
        onTick = { day?.let { d -> repository.change { it.copy(skin = it.skin.setEvening(d.date, d.eveningKind, !log.doneOn(d.date))) } } },
        onChoose = { key -> day?.let { d -> repository.change { it.copy(skin = it.skin.chooseEvening(d.date, EveningKind.valueOf(key), today)) } } },
        onFollowPlan = { day?.let { d -> repository.change { it.copy(skin = it.skin.setChosen(d.date, null)) } } },
        onSettings = onSettings,
        modifier = modifier,
        onUsed = { key -> day?.let { d -> repository.change { it.copy(skin = it.skin.setUsed(d.date, EveningKind.valueOf(key))) } } },
        onRecord = { night -> repository.change { it.copy(skin = it.skin.setUsed(LocalDate.ofEpochDay(night.day), EveningKind.valueOf(night.key))) } },
    )
}

/**
 * The Supplements drop-down (DevId 0.24): what to take and when, for the day selected — by the time of day (Morning, Midday, Evening, and Training for the amino acids), by name only, close together — with a tick for each
 * as it is taken, today or late for an earlier day (a day still to come has no ticks). A tick means taken; from the day ticking began a supplement with no tick counts as not taken once its day has passed, and zinc is
 * planned again around a missed dose. Closed, it is one thin row ("3 of 6"). The ⚙ (0.24.11) opens the settings window (0.34): the choices (zinc every day, magnesium tablets, how many days a week the 4,000 IU vitamin D
 * softgel, how many beef organ capsules) — the same ones as on the desktop.
 */
@Composable
fun SupplementsDropdown(today: LocalDate, selected: LocalDate, open: Boolean, onToggle: () -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier, onAdd: (() -> Unit)? = null) {
    val context = LocalContext.current
    val repository = remember { CareRepository.getInstance(context) }
    val care by repository.state.collectAsState()
    // The points the user changed (the Vitality card keeps them): shown as a muted "+5" beside each name.
    val pointsState by remember { VitalityRepository.getInstance(context) }.state.collectAsState()
    val trained = trainedDays()
    val vit = care.vitamins
    val settings = vit.settings
    val zincTaken = vit.marks.filterValues { it[Supplement.ZINC] == true }.keys
    val zincSkipped = vit.marks.filterValues { it[Supplement.ZINC] == false }.keys
    val zinc = remember(today, vit) { planZinc(today, vit.trackedFrom, zincTaken, settings, skipped = zincSkipped, tickFrom = vit.tickFrom) }
    val trainedToday: Boolean? = if (selected <= today) selected in trained else null
    val entries = remember(selected, today, vit, trainedToday) {
        vitaminEntries(selected, today, settings, trainedToday, zinc, vit.marks[selected].orEmpty(), vit.tickFrom)
    }
    // The supplements added with the + button (the same list as on the desktop): one dose, one tick each, kept under "added:" and the dose's key.
    val addedDoses = remember(selected, today, vit) {
        addedDosesOn(vit.added, selected).map { dose ->
            val ticked = dose.key in vit.addedTaken[selected].orEmpty()
            dose to supplementState(selected, today, scheduled = dose.supplement.scheduledOn(selected), mark = if (ticked) true else null, tickFrom = dose.supplement.addedOn)
        }
    }
    val doses = entries.filter { it.state.isOnTheDay }.map { entry ->
        DoseView(entry.supplement.name, entry.supplement.short, entry.supplement.slot, entry.state, dosePointsOf(entry.supplement.short, pointsState.points), mix = entry.supplement.mix)
    } + addedDoses.filter { it.second.isOnTheDay }.map { (dose, state) ->
        DoseView("added:${dose.key}", dose.rowText, dose.slot, state, dosePointsOf(cardName(dose.supplement.name), pointsState.points))
    }

    DevId("0.24", "Supplements")
    SupplementsSection(
        // Another day than today's always shows its whole list (2026-12-13: "it will show me what has been taken on that date").
        open = open || selected != today,
        foldable = selected == today,
        onToggle = onToggle,
        doses = doses,
        tickable = !selected.isAfter(today),
        onDose = { key ->
            if (key.startsWith("added:")) {
                val doseKey = key.removePrefix("added:")
                val ticked = doseKey in vit.addedTaken[selected].orEmpty()
                repository.change { it.copy(vitamins = it.vitamins.setAddedTaken(selected, doseKey, !ticked)) }
                return@SupplementsSection
            }
            entries.firstOrNull { it.supplement.name == key }?.let { entry ->
                repository.change { it.copy(vitamins = it.vitamins.setMark(selected, entry.supplement, if (entry.state == com.example.a2.care.DoseState.TAKEN) null else true)) }
            }
        },
        onSettings = onSettings,
        modifier = modifier,
        onAdd = onAdd,
    )
}

/** A choice with a − and a + around its number, kept within [range]. */
@Composable
internal fun CareStepper(title: String, value: Int, range: IntRange, ref: String = "", onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        CareStepButton("−", value > range.first, "$ref.1") { onChange(value - 1) }
        Text("$value", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(30.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        CareStepButton("+", value < range.last, "$ref.2") { onChange(value + 1) }
    }
}

@Composable
private fun CareStepButton(label: String, enabled: Boolean, ref: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = if (enabled) 0.12f else 0.04f))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).refId(ref),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
    }
}
