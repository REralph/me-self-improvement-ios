package com.example.a2

import com.example.a2.data.CustomHabit
import com.example.a2.data.HabitSeedStore
import com.example.a2.data.NewHabit
import com.example.a2.data.OLD_DRINK_EMOJI
import com.example.a2.data.STARTER_HABITS
import com.example.a2.data.WINE_EMOJI
import com.example.a2.data.applyHabitSeeds
import com.example.a2.data.planHabitSeeds
import com.example.a2.vitality.GOOD_HABIT_POINTS
import com.example.a2.vitality.HabitFacts
import com.example.a2.vitality.defaultGoodPoints
import com.example.a2.vitality.looksGood
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** The habits ME puts in once (2026-12-02): Meditating and Morning stretches, and the Drink habit's 🥃 turned into a 🍷 — and nothing the user made or chose is touched. */
class HabitSeedsTest {
    // The user's own habits, as the phone holds them.
    private fun habit(id: Long, emoji: String, name: String, order: Int, color: Int = 0xFF000000.toInt(), streak: Boolean = false) =
        CustomHabit(id = id, emoji = emoji, name = name, nickname = name, colorArgb = color, sortOrder = order, isStreakHabit = streak)

    private fun theUsersHabits() = listOf(
        habit(2, "🔥", "Streak", 0, 0xFF81D4FA.toInt(), streak = true),
        habit(3, "📱", "Doomscrolling", 0, 0xFFF44336.toInt()),
        habit(4, "🍬", "Sweets", 0, 0xFF4CAF50.toInt()),
        habit(5, "🍟", "Junk", 0, 0xFF9C27B0.toInt()),
        habit(6, "🏋️", "Gym", 4, 0xFFFDD835.toInt()),
        habit(7, OLD_DRINK_EMOJI, "Drink", 5, 0xFFFB8C00.toInt()),
    )

    /** A habits table in memory that does what the real one does with the calls the seeding makes. */
    private class FakeStore(var habits: List<CustomHabit>) : HabitSeedStore {
        val created = mutableListOf<Pair<NewHabit, Int>>()
        override suspend fun habits(): List<CustomHabit> = habits
        override suspend fun create(seed: NewHabit, sortOrder: Int, breaksStreakOf: Long?) {
            created += seed to sortOrder
            habits = habits + CustomHabit(id = 100L + habits.size, emoji = seed.emoji, name = seed.name, nickname = seed.name, colorArgb = seed.colorArgb, sortOrder = sortOrder, breaksStreakOfHabitId = breaksStreakOf)
        }
        override suspend fun changeEmoji(habitId: Long, from: String, to: String) {
            habits = habits.map { if (it.id == habitId && it.emoji == from) it.copy(emoji = to) else it }
        }
    }

    @Test fun theUsersHabitsGetMeditatingAndMorningStretchesAfterTheLastOneAndTheDrinkGlassBecomesWine() {
        val store = FakeStore(theUsersHabits())
        val result = runBlocking { applyHabitSeeds(store) }
        assertEquals(listOf("Meditating", "Morning stretches"), result.created)
        assertTrue(result.emojiChanged)
        assertEquals(listOf("🧘" to 6, "🤸" to 7), store.created.map { it.first.emoji to it.second }, "after the last habit's place (Drink is 5): 6 and 7")
        assertEquals(WINE_EMOJI, store.habits.first { it.name == "Drink" }.emoji, "a glass of wine, not the tumbler of ice")
        assertEquals("🍷", WINE_EMOJI)
        assertEquals(8, store.habits.size, "six habits and the two new ones")
    }

    @Test fun doingItAgainFindsNothingLeftToDo() {
        val store = FakeStore(theUsersHabits())
        runBlocking { applyHabitSeeds(store) }
        val again = runBlocking { applyHabitSeeds(store) }
        assertEquals(emptyList(), again.created, "no second Meditating")
        assertEquals(false, again.emojiChanged)
        assertEquals(8, store.habits.size)
    }

    @Test fun aHabitTheUserAlreadyHasUnderASimilarNameIsNotDoubled() {
        val own = theUsersHabits() + habit(20, "🧘‍♂️", "Meditation", 6) + habit(21, "🤸", "Stretching", 7)
        assertEquals(emptyList(), planHabitSeeds(own).create, "Meditation covers Meditating and Stretching covers Morning stretches")
        val oneOfThem = theUsersHabits() + habit(20, "🙏", "Daily meditation", 6)
        assertEquals(listOf("Morning stretches"), planHabitSeeds(oneOfThem).create.map { it.name }, "only the one that is missing is added")
        // A word that merely contains the start of the others' names is not a match: a "Meditative walk" is meditative... but "Premeditated" is not a meditation habit.
        assertEquals(listOf("Meditating", "Morning stretches"), planHabitSeeds(theUsersHabits() + habit(22, "⚖️", "Premeditated things", 6)).create.map { it.name })
    }

    @Test fun aDrinkEmojiTheUserChoseIsNeverTouched() {
        listOf("🍺", "🍷", "🍻", "💧").forEach { chosen ->
            val habits = theUsersHabits().map { if (it.name == "Drink") it.copy(emoji = chosen) else it }
            assertNull(planHabitSeeds(habits).drink, "$chosen was chosen: it stays")
            val store = FakeStore(habits)
            runBlocking { applyHabitSeeds(store) }
            assertEquals(chosen, store.habits.first { it.name == "Drink" }.emoji)
        }
    }

    @Test fun onlyTheDrinkHabitsTumblerBecomesWineNotAnotherHabitsTumbler() {
        val habits = theUsersHabits() + habit(30, OLD_DRINK_EMOJI, "Whisky collection", 6)
        assertEquals(7L, planHabitSeeds(habits).drink?.id, "the Drink habit")
        val store = FakeStore(habits)
        runBlocking { applyHabitSeeds(store) }
        assertEquals(OLD_DRINK_EMOJI, store.habits.first { it.id == 30L }.emoji, "a habit that has nothing to do with drinking keeps its glass")
    }

    @Test fun withNoHabitsAtAllTheTwoAreTheFirstAndSecond() {
        val store = FakeStore(emptyList())
        runBlocking { applyHabitSeeds(store) }
        assertEquals(listOf(0, 1), store.created.map { it.second })
    }

    @Test fun theNewHabitsEarnPointsByTheirNamesLikeAnyGoodHabitAndHaveColoursNoHabitHasYet() {
        STARTER_HABITS.forEach { starter ->
            assertTrue(looksGood(starter.name), "${starter.name} looks like a good habit to the scoring rules")
            assertEquals(GOOD_HABIT_POINTS, defaultGoodPoints(HabitFacts(99, false, null, starter.name)), "and earns the usual points until the user chooses")
        }
        val taken = theUsersHabits().map { it.colorArgb }
        STARTER_HABITS.forEach { assertTrue(it.colorArgb !in taken, "${it.name}'s colour is not another habit's") }
        assertTrue(STARTER_HABITS[0].colorArgb != STARTER_HABITS[1].colorArgb, "and the two differ")
        assertEquals(listOf("🧘", "🤸"), STARTER_HABITS.map { it.emoji })
    }
}
