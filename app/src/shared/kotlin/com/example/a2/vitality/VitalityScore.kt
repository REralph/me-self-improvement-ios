package com.example.a2.vitality

import com.example.a2.care.DoseState
import java.time.LocalDate
import kotlin.math.roundToInt

// The Vitality card's SCORE and where its points go (2026-11-30, the user, voice: "remove the percentage and add the score, keep it as a number even if it goes from 100 to 10,000, so we can understand
// where I'm losing points and where I'm gaining them"). Plain functions of plain values, unit-tested; nothing here draws. (The row of the companion's moods on the last days and the ladder of moods, also asked for that day, were taken off the
// card on 2026-12-07 — "that's not needed anymore" — and their functions went with them.)
//
//  * A day is worth up to 100 points (see VitalityPoints.kt), and the gym, meditating and stretching go on top of that (2026-12-25). The SCORE is what every recorded day has banked, added up and never rescaled — it keeps climbing with the days, so it can reach thousands.
//    Today counts only what has really been done so far: a dose still to take, or tonight's skin care, earns nothing until it is ticked (the companion's mood and the squares still count them as coming, so he isn't sad at breakfast).
//  * "Where the points go" lists, for a stretch of days, what earned points and what lost them — a dose missed, the evening's skin care skipped, a recurring thing late or overdue, a bad habit.

/** The most days the score counts back (about three years); the squares and the rank still use only the last [VITALITY_DAYS]. */
const val SCORE_MAX_DAYS = 1100

// ---- a day's points so far ----

/** The day's parts as they stand NOW: like [DayVitality.parts], but a dose still to take and tonight's skin care (today's) earn nothing until they are done. */
internal fun DayVitality.partsSoFar(): List<PointPart> = buildList {
    if (due > 0) add(PointPart(PartKind.VITAMINS, VITAMIN_WEIGHT, vitaminFractionSoFar))
    skin?.let { s -> add(PointPart(PartKind.SKIN, SKIN_WEIGHT, when (s) { DoseState.TAKEN -> 1.0; DoseState.NOT_TAKEN -> if (SKIN_KEY in excused) 1.0 else 0.0; else -> 0.0 })) }
    if (chores.isNotEmpty()) add(PointPart(PartKind.CHORES, CHORE_WEIGHT, chores.map { if (it.state == ChoreState.MISSED && it.name in excused) 1.0 else it.credit }.average()))
}

/**
 * The same arithmetic as [pointShares] — the parts' 100 points shared out in whole numbers, then each part's earned share — for any list of parts, with one difference: a part that earned nothing is never handed a stray
 * point by the rounding (when 62.5 and 37.5 are rounded to 63 and 37, the 38 earned by a part worth 37.5 used to leave its extra point with a part that had earned none). A test checks the two otherwise agree.
 */
internal fun sharesOf(parts: List<PointPart>): List<PointShare> {
    if (parts.isEmpty()) return emptyList()
    val weight = parts.sumOf { it.weight }.toDouble()
    val possible = parts.map { 100.0 * it.weight / weight }
    val possibleInt = shareOut(possible, 100)
    val earned = parts.mapIndexed { i, p -> possible[i] * p.earned }
    val caps = possibleInt.mapIndexed { i, cap -> if (parts[i].earned > 0.0) cap else 0 }
    val earnedInt = shareOut(earned, earned.sum().roundToInt(), caps = caps)
    return parts.mapIndexed { i, p -> PointShare(p.kind, earnedInt[i], possibleInt[i]) }
}

/** The points the day has earned before the habits, the gym and the bonus things, counting what is still to take today as taken (what the day's score counts): all 100 when nothing was on it. */
internal val DayVitality.earnedOptimistic: Int
    get() = sharesOf(parts).let { shares -> if (shares.isEmpty()) 100 else shares.sumOf { it.earned } }

/** The day's 100 points shared out as they stand now: what each part has earned so far, out of what it can give. */
fun DayVitality.pointSharesSoFar(): List<PointShare> = sharesOf(partsSoFar())

/**
 * The points the day has BANKED (null for a day with no record): what has really been earned — the vitamins taken (or forgiven), the skin care done, the recurring things settled, the bonus things and the other good
 * habits, less the bad habits, kept to 100 — and then the gym, meditating and stretching on top. For a day gone by it is the day's [DayVitality.score]; for today it is less until the rest is done.
 */
fun DayVitality.bankedPoints(): Int? {
    if (!hasRecord) return null
    val shares = pointSharesSoFar()
    return total(if (shares.isEmpty()) 100 else shares.sumOf { it.earned })
}

/** The points today can still earn (a dose still to take, tonight's skin care): what [DayVitality.score] counts as coming, less what is banked. 0 for a day gone by. */
fun DayVitality.toEarn(): Int = ((score ?: 0) - (bankedPoints() ?: 0)).coerceAtLeast(0)

// ---- the score ----

/** What a day is worth at most: the score is read "out of" this many points for each day that counts. */
const val DAY_POINTS = 100

/** The Vitality score: every recorded day's banked points added up. */
fun vitalityTotal(days: List<DayVitality>): Int = days.sumOf { it.bankedPoints() ?: 0 }

/**
 * The stretches of days the score is read over (the buttons under the number; 2026-11-30, "let's make it out of... within three days or one week"): every day is worth up to [DAY_POINTS], so n days are worth up to n x 100 —
 * 100, 300, 700, 3,000, 9,000. [days] is null for "All": every day since the record began. [phrase] finishes "points ...".
 */
enum class VitalityPeriod(val label: String, val days: Int?, val phrase: String) {
    DAY("Today", 1, "today"),
    THREE_DAYS("3 days", 3, "in the last 3 days"),
    WEEK("Week", 7, "in the last 7 days"),
    MONTH("Month", 30, "in the last 30 days"),
    THREE_MONTHS("3 months", 90, "in the last 90 days"),
    ALL("All", null, "since the record began"),
    ;

    companion object {
        /** The stretch the card opens on until the user chooses. */
        val DEFAULT = WEEK
    }
}

/**
 * The points gathered over a [period] out of what they could have been: [gathered] is what the days banked, [possible] is [DAY_POINTS] for each of the [recordedDays] in the stretch that has a record (a day with none —
 * before ticking began — is not counted against you), [toEarn] what today can still add if today is in the stretch, [since] the first recorded day of the stretch.
 */
data class PeriodScore(val period: VitalityPeriod, val gathered: Int, val possible: Int, val recordedDays: Int, val toEarn: Int, val since: LocalDate?)

/** [record] (oldest first, ending today) read over [period]. */
fun periodScore(record: List<DayVitality>, period: VitalityPeriod): PeriodScore {
    val window = period.days?.let { record.takeLast(it) } ?: record
    val scored = window.filter { it.hasRecord }
    return PeriodScore(
        period, gathered = scored.sumOf { it.bankedPoints() ?: 0 }, possible = scored.size * DAY_POINTS, recordedDays = scored.size,
        toEarn = window.lastOrNull()?.takeIf { it.hasRecord }?.toEarn() ?: 0, since = scored.firstOrNull()?.date,
    )
}

// ---- the score as a line ----

/**
 * The score drawn as a line (2026-12-14): [earned] is the green one, [takenOff] the red one that goes back from its end (what bad habits cost), [total] where that leaves it, and [possible] the line's full length.
 * The total is the green less the red, never below 0.
 */
data class ScoreLine(val earned: Int, val takenOff: Int, val total: Int, val possible: Int)

/** One day's line (null for a day with no record). The red is all that the day's bad habits cost, so it shows even on a day that had less than that to lose; what went over the day's 100 is left out of the green, except what goes on top of it. */
fun DayVitality.scoreLine(): ScoreLine? = bankedPoints()?.let { banked ->
    val shares = pointSharesSoFar().let { s -> if (s.isEmpty()) DAY_POINTS else s.sumOf { it.earned } }
    ScoreLine((minOf(shares + within, DAY_POINTS + habitCost) + onTop).coerceAtLeast(0), habitCost, banked, DAY_POINTS)
}

/** A stretch of days: the days' totals and their green added up; the red is what really came off, so that the green less the red is those totals. */
fun scoreLineOver(days: List<DayVitality>): ScoreLine {
    val lines = days.mapNotNull { it.scoreLine() }
    val earned = lines.sumOf { it.earned }
    val total = lines.sumOf { it.total }
    return ScoreLine(earned, earned - total, total, lines.size * DAY_POINTS)
}

/** What a day's cell in the Calendar says (2026-11-30): [plus] the points the day has banked and [minus] the points it is short of 100 — what was missed or taken off; what today can still earn is not counted as short. */
data class CellPoints(val plus: Int, val minus: Int)

/** The cell's points for the day (null for a day with no record, or one still to come). */
fun DayVitality.cellPoints(): CellPoints? = bankedPoints()?.let { banked -> CellPoints(banked, (DAY_POINTS - banked - toEarn()).coerceAtLeast(0)) }

/** The score up to and including each day: every recorded day's banked points added up, running along [record] (oldest first). */
fun runningTotals(record: List<DayVitality>): Map<LocalDate, Int> {
    var sum = 0
    val out = LinkedHashMap<LocalDate, Int>(record.size)
    record.forEach { day ->
        sum += day.bankedPoints() ?: 0
        out[day.date] = sum
    }
    return out
}

/** The points banked over the last [VITALITY_RECENT_DAYS] days. */
fun weekBanked(days: List<DayVitality>): Int = days.takeLast(VITALITY_RECENT_DAYS).sumOf { it.bankedPoints() ?: 0 }

/** How the score reads: with thousands separated by a comma — 1,874 — and a real minus sign if it is ever below nought. */
fun scoreText(points: Int): String = (if (points < 0) "−" else "") + java.text.NumberFormat.getIntegerInstance(java.util.Locale.UK).format(kotlin.math.abs(points.toLong()))

// ---- where the points went ----

/** What kind of thing moved the points. */
enum class MoveKind { VITAMIN, SKIN, CHORE, GOOD_HABIT, GYM, BONUS, BAD_HABIT }

/** One line of "where the points go": what the card calls the thing ([label]), how many points it moved ([points], always positive — which list it is in says which way) and on how many days ([times]). */
data class PointMove(val kind: MoveKind, val label: String, val points: Int, val times: Int = 1)

/**
 * Where the points of a day, or of a stretch of days, went: [gained] what was earned, [lost] what was missed or taken off (a dose not taken, skin care not done, a recurring thing late or overdue — what it would have earned —
 * and each bad habit's cost) and [toEarn] what today can still earn. Biggest first.
 */
data class PointMoves(val gained: List<PointMove>, val lost: List<PointMove>, val toEarn: List<PointMove>) {
    val gainedPoints: Int get() = gained.sumOf { it.points }
    val lostPoints: Int get() = lost.sumOf { it.points }
    val toEarnPoints: Int get() = toEarn.sumOf { it.points }
}

private val NO_MOVES = PointMoves(emptyList(), emptyList(), emptyList())

/** What a dose is worth in sharing its part out (never negative); [allEqual] when every dose is worth nothing, so they count the same. */
private fun DayVitality.doseWeights(names: List<String>, allEqual: Boolean): List<Double> = names.map { if (allEqual) 1.0 else doseWeight(it).toDouble() }

/** Splits [total] over [names] by their weights, in whole numbers that add up to [total] (nothing for an empty list). */
private fun DayVitality.splitByWeight(total: Int, names: List<String>, allEqual: Boolean): List<Int> {
    if (names.isEmpty() || total <= 0) return List(names.size) { 0 }
    val w = doseWeights(names, allEqual)
    val sum = w.sum()
    if (sum <= 0.0) return shareOut(List(names.size) { total.toDouble() / names.size }, total)
    return shareOut(w.map { total * it / sum }, total)
}

/** The recurring things' share of the day split between them as it stands now: each one's points earned and the most it could have given, in the order of [DayVitality.chores]. */
internal fun DayVitality.choreSharesSoFar(): List<Pair<Int, Int>> {
    val share = pointSharesSoFar().firstOrNull { it.kind == PartKind.CHORES } ?: return emptyList()
    val each = share.possible.toDouble() / chores.size
    val possible = shareOut(List(chores.size) { each }, share.possible)
    val earned = chores.mapIndexed { i, c -> possible[i] * (if (c.state == ChoreState.MISSED && c.name in excused) 1.0 else c.credit) }
    return shareOut(earned, share.earned, caps = possible).zip(possible)
}

/**
 * Where one day's points went (nothing for a day with no record). The vitamins' share is split between the doses by what each is worth, the skin care and each recurring thing take theirs, then the gym, the bonus things and
 * the good habits add and the bad habits take off — and where the day hit the top (100) or the bottom (0) the extras or the costs are cut back, so that the gained points less the bad habits' costs are exactly [bankedPoints].
 * The gym, meditating and stretching go on top of the 100, so they are never cut.
 */
fun DayVitality.pointMoves(): PointMoves {
    if (!hasRecord) return NO_MOVES
    val gained = mutableListOf<PointMove>()
    val lost = mutableListOf<PointMove>()
    val toEarn = mutableListOf<PointMove>()
    val shares = pointSharesSoFar().associateBy { it.kind }

    shares[PartKind.VITAMINS]?.let { share ->
        val earnedDoses = taken + missed.filter { it in excused }
        val lostDoses = missed.filter { it !in excused }
        val pendingDoses = pending
        val allEqual = (taken + missed + pending).sumOf { doseWeight(it) } == 0
        val remainder = share.possible - share.earned
        val wLost = doseWeights(lostDoses, allEqual).sum()
        val wPending = doseWeights(pendingDoses, allEqual).sum()
        val (lostTotal, pendingTotal) = if (wLost + wPending <= 0.0) 0 to 0 else shareOut(listOf(remainder * wLost / (wLost + wPending), remainder * wPending / (wLost + wPending)), remainder).let { it[0] to it[1] }
        splitByWeight(share.earned, earnedDoses, allEqual).forEachIndexed { i, p -> if (p > 0) gained += PointMove(MoveKind.VITAMIN, earnedDoses[i], p) }
        splitByWeight(lostTotal, lostDoses, allEqual).forEachIndexed { i, p -> if (p > 0) lost += PointMove(MoveKind.VITAMIN, lostDoses[i], p) }
        splitByWeight(pendingTotal, pendingDoses, allEqual).forEachIndexed { i, p -> if (p > 0) toEarn += PointMove(MoveKind.VITAMIN, pendingDoses[i], p) }
    }
    shares[PartKind.SKIN]?.let { share ->
        if (share.earned > 0) gained += PointMove(MoveKind.SKIN, SKIN_KEY, share.earned)
        val rest = share.possible - share.earned
        if (rest > 0) {
            val left = PointMove(MoveKind.SKIN, SKIN_KEY, rest)
            if (skin == DoseState.PLANNED) toEarn.add(left) else lost.add(left) // tonight's is still to earn; an evening gone by without it is lost
        }
    }
    if (chores.isNotEmpty()) choreSharesSoFar().forEachIndexed { i, (earned, possible) ->
        if (earned > 0) gained += PointMove(MoveKind.CHORE, chores[i].name, earned)
        if (possible - earned > 0) lost += PointMove(MoveKind.CHORE, chores[i].name, possible - earned)
    }

    // What is earned within the day's 100 and what comes off it: the other good habits and the bonus things; the bad habits. The 100 is a ceiling, so any excess is taken back off these extras (the last first), and the day
    // is never below 0, so any shortfall comes off the costs. The gym, meditating and stretching go on top and are never cut.
    val extras = mutableListOf<PointMove>()
    val above = mutableListOf<PointMove>()
    goodHabits.forEach { name ->
        val points = (habitPoints[name] ?: 0).takeIf { it > 0 } ?: return@forEach
        when {
            !countsOnTop(name) -> extras += PointMove(MoveKind.GOOD_HABIT, name, points)
            !(gym && isGymHabit(name)) -> above += PointMove(MoveKind.GOOD_HABIT, name, points)
        }
    }
    if (gym) above += PointMove(MoveKind.GYM, "⚡ Gym", gymPoints)
    if (choreBonus > 0) extras += PointMove(MoveKind.CHORE, "Repeating things done", choreBonus)
    bonus.forEach { extras += PointMove(MoveKind.BONUS, it, BONUS_POINTS) }
    val costs = badHabits.map { name -> PointMove(MoveKind.BAD_HABIT, name, (-(habitPoints[name] ?: -BAD_HABIT_DAMAGE)).coerceAtLeast(0)) }.filter { it.points > 0 }.toMutableList()
    val earnedParts = shares.values.sumOf { it.earned }.let { if (shares.isEmpty()) 100 else it }
    val raw = earnedParts + extras.sumOf { it.points } - costs.sumOf { it.points }
    var overflow = (raw - 100).coerceAtLeast(0)
    for (i in extras.indices.reversed()) {
        val cut = minOf(extras[i].points, overflow)
        extras[i] = extras[i].copy(points = extras[i].points - cut)
        overflow -= cut
    }
    var shortfall = (-(raw + above.sumOf { it.points })).coerceAtLeast(0)
    for (i in costs.indices.reversed()) {
        val cut = minOf(costs[i].points, shortfall)
        costs[i] = costs[i].copy(points = costs[i].points - cut)
        shortfall -= cut
    }
    gained += (extras + above).filter { it.points > 0 }
    lost += costs.filter { it.points > 0 }
    return PointMoves(gained, lost, toEarn)
}

/**
 * One line that reconciles the lists with the score: "607 earned − 15 taken off by bad habits = 592 banked" — the bad habits' costs are the only thing under "losing" that comes off the score; the rest is what was never earned. [banked]
 * is the points the same days banked.
 */
fun movesSummary(moves: PointMoves, banked: Int): String {
    val costs = moves.lost.filter { it.kind == MoveKind.BAD_HABIT }.sumOf { it.points }
    return if (costs > 0) "${scoreText(moves.gainedPoints)} earned − ${scoreText(costs)} taken off by bad habits = ${scoreText(banked)} banked" else "${scoreText(moves.gainedPoints)} earned = ${scoreText(banked)} banked"
}

/** Several days' moves added up by thing (the same dose on three days is one line, ×3), biggest first. */
fun pointMovesOver(days: List<DayVitality>): PointMoves {
    fun sum(pick: (PointMoves) -> List<PointMove>): List<PointMove> =
        days.flatMap { pick(it.pointMoves()) }.groupBy { it.kind to it.label }
            .map { (key, moves) -> PointMove(key.first, key.second, moves.sumOf { it.points }, moves.sumOf { it.times }) }
            .sortedWith(compareByDescending<PointMove> { it.points }.thenBy { it.label })
    return PointMoves(sum { it.gained }, sum { it.lost }, sum { it.toEarn })
}
