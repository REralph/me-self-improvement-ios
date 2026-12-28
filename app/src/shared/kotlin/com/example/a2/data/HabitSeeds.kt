package com.example.a2.data

import android.content.Context
import com.example.a2.vitality.ROTATION_CYCLE
import com.example.a2.vitality.ROTATION_SEEDS
import com.example.a2.vitality.RotationKind
import com.example.a2.vitality.RotationSeed
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Habits ME puts in by itself, once (2026-12-02: "add meditating and morning stretches", and "the emoji for drinking is a bit different — a glass of wine"). The habits live on this phone (the desktop reads them from
// here), so this is where they are made: after the update, the next time ME starts it adds the two good habits and swaps the Drink habit's 🥃 — which Windows draws as a plain glass of ice — for a 🍷.
//
//  * 🧘 Meditating and 🤸 Morning stretches go in after the habits already there, shown in the Information with their last time and total; a habit the user already has under such a name (Meditation, Stretching, ...)
//    means that one is not added again.
//  * The Drink habit's 🥃 becomes 🍷 — only while it is still the 🥃 it was made with, so an emoji the user chose themselves is never touched.
//  * It happens once on a phone (a marker in the preferences), so a habit the user deletes later does not come back.
// What each one is worth is the app's own guess from its name (+10 for a good habit — see looksGood), until the user sets it on the Vitality card.
//
// Since 2026-12-07, separately and also once: the habit the rotation (vitality/Rotation.kt) needs and the phone has not got, put in so that it can be recorded when its month comes. It breaks the streak like the rotation's other habits.

/** One habit to put in: its [emoji], [name], colour and the [keyword] a habit already there must not start a word with (so Meditation counts as Meditating). */
data class NewHabit(val emoji: String, val name: String, val colorArgb: Int, val keyword: String)

/** The habits put in once. */
val STARTER_HABITS: List<NewHabit> = listOf(
    // Colours that no habit has yet: an indigo for the calm one, a teal for the morning one (the others are light blue, red, green, purple, yellow and orange) — the user can change them in Edit Habit.
    NewHabit("🧘", "Meditating", 0xFF5C6BC0.toInt(), keyword = "meditat"),
    NewHabit("🤸", "Morning stretches", 0xFF26A69A.toInt(), keyword = "stretch"),
)

/** The emoji the Drink habit was made with, and the one that takes its place. */
const val OLD_DRINK_EMOJI = "🥃"
const val WINE_EMOJI = "🍷"

/** What there is to do: the habits to [create], and the Drink habit whose emoji to change (null: nothing to change). */
data class HabitSeedPlan(val create: List<NewHabit>, val drink: CustomHabit?)

private fun wordsOf(name: String): List<String> = name.lowercase(Locale.ROOT).split(Regex("[^a-z]+")).filter { it.isNotEmpty() }

/** Works out what to do for the habits [habits] the phone has now. Pure, so the rules are unit-tested. */
fun planHabitSeeds(habits: List<CustomHabit>): HabitSeedPlan {
    val create = STARTER_HABITS.filter { starter -> habits.none { habit -> wordsOf(habit.name).any { it.startsWith(starter.keyword) } } }
    val drink = habits.firstOrNull { habit -> habit.emoji == OLD_DRINK_EMOJI && wordsOf(habit.name).any { it.startsWith("drink") || it.startsWith("alcohol") } }
    return HabitSeedPlan(create, drink)
}

/**
 * The habits the rotation needs that [habits] has not got — only where one of the rotation's habits is there already, so nothing is put on a phone that has nothing to do with it. A habit of the same kind under another name counts.
 */
fun planRotationSeeds(habits: List<CustomHabit>, seeds: List<RotationSeed> = ROTATION_SEEDS, cycle: List<RotationKind> = ROTATION_CYCLE): List<NewHabit> {
    val own = habits.filter { !it.isStreakHabit }
    if (own.none { habit -> cycle.any { !it.isRest && it.matches(habit.name) } }) return emptyList()
    return seeds.filter { seed ->
        val kind = cycle.firstOrNull { !it.isRest && it.matches(seed.name) }
        own.none { habit -> wordsOf(habit.name).any { it.startsWith(seed.keyword) } || kind?.matches(habit.name) == true }
    }.map { NewHabit(it.emoji, it.name, it.colorArgb, it.keyword) }
}

/** What the seeding needs from the database (so it can be tried without one). */
interface HabitSeedStore {
    suspend fun habits(): List<CustomHabit>

    /** Puts [seed] in at [sortOrder]; [breaksStreakOf] is the streak habit a day of it ends the run of (null: none). */
    suspend fun create(seed: NewHabit, sortOrder: Int, breaksStreakOf: Long? = null)

    /** Changes the emoji of habit [habitId] from [from] to [to], only if it still is [from]. */
    suspend fun changeEmoji(habitId: Long, from: String, to: String)
}

/** What was done, for the tests and the log. */
data class HabitSeedResult(val created: List<String>, val emojiChanged: Boolean)

/** Does the plan for the habits the [store] has: creates what is missing (sort order after the last habit) and changes the Drink emoji. Doing it again finds nothing left to do. */
suspend fun applyHabitSeeds(store: HabitSeedStore): HabitSeedResult {
    val habits = store.habits()
    val plan = planHabitSeeds(habits)
    var order = (habits.maxOfOrNull { it.sortOrder } ?: -1) + 1
    plan.create.forEach { store.create(it, order++) }
    plan.drink?.let { store.changeEmoji(it.id, OLD_DRINK_EMOJI, WINE_EMOJI) }
    return HabitSeedResult(plan.create.map { it.name }, plan.drink != null)
}

/** Puts the rotation's missing habits after the last one, each breaking the streak habit's run. Returns their names. Doing it again finds nothing left to do. */
suspend fun applyRotationSeeds(store: HabitSeedStore, seeds: List<RotationSeed> = ROTATION_SEEDS, cycle: List<RotationKind> = ROTATION_CYCLE): List<String> {
    val habits = store.habits().withEffectiveStreakDesignation()
    val create = planRotationSeeds(habits, seeds, cycle)
    val streak = habits.firstOrNull { it.isStreakHabit }
    var order = (habits.maxOfOrNull { it.sortOrder } ?: -1) + 1
    create.forEach { store.create(it, order++, streak?.id) }
    return create.map { it.name }
}

/** The real store: the phone's own habits table. */
private class RoomHabitSeedStore(private val dao: CustomHabitDao) : HabitSeedStore {
    private val repository = CustomHabitRepository(dao)

    override suspend fun habits(): List<CustomHabit> = dao.allHabitsOnce()

    override suspend fun create(seed: NewHabit, sortOrder: Int, breaksStreakOf: Long?) {
        repository.createHabit(
            emoji = seed.emoji,
            name = seed.name,
            nickname = seed.name,
            colorArgb = seed.colorArgb,
            showInInformation = true,
            sortOrder = sortOrder,
            breaksStreakOfHabitId = breaksStreakOf,
            displayValues = setOf(HabitDisplayValue.LAST_TIME, HabitDisplayValue.TOTAL),
        )
    }

    override suspend fun changeEmoji(habitId: Long, from: String, to: String) {
        dao.changeEmoji(habitId, to, from)
    }
}

object HabitSeeds {
    private const val PREFS = "habit_seeds"
    private const val DONE = "meditating_stretches_wine_2026_12_02"
    private const val ROTATION_DONE = "rotation_habit_2026_12_07"

    /** Does each seeding the first time it is called on this phone, and never again. Safe to call at every start; never throws. */
    suspend fun seedOnce(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val waiting = listOf<Pair<String, suspend (HabitSeedStore) -> Unit>>(
            DONE to { store -> applyHabitSeeds(store) },
            ROTATION_DONE to { store -> applyRotationSeeds(store) },
        ).filterNot { (marker, _) -> prefs.getBoolean(marker, false) }
        if (waiting.isEmpty()) return
        withContext(Dispatchers.IO) {
            waiting.forEach { (marker, seed) ->
                runCatching { seed(RoomHabitSeedStore(AppDatabase.getInstance(context.applicationContext).customHabitDao())) }
                    .onSuccess { prefs.edit().putBoolean(marker, true).apply() }
            }
        }
    }
}
