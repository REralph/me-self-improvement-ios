package com.example.a2

import androidx.compose.ui.graphics.Color
import com.example.a2.data.CalendarInformationSettings
import com.example.a2.ui.calendar.DayEmoji
import com.example.a2.ui.calendar.cellEmojiLine
import com.example.a2.ui.calendar.skinDayLabel
import com.example.a2.ui.theme.HABIT_NEON_MAX
import com.example.a2.ui.theme.TODAY_REST_SCALE
import com.example.a2.ui.theme.habitLineStops
import com.example.a2.ui.vitality.BrowStyle
import com.example.a2.ui.vitality.EyeStyle
import com.example.a2.ui.vitality.MouthStyle
import com.example.a2.ui.vitality.faceFor
import com.example.a2.ui.vitality.moreWord
import com.example.a2.ui.vitality.steps
import com.example.a2.vitality.BAD_HABIT_DAMAGE
import com.example.a2.vitality.GOOD_HABIT_POINTS
import com.example.a2.vitality.HabitFacts
import com.example.a2.vitality.VitalityBand
import com.example.a2.vitality.VitalityLevel
import com.example.a2.vitality.VitalityState
import com.example.a2.vitality.badIds
import com.example.a2.vitality.defaultBadHabitIds
import com.example.a2.vitality.defaultGoodPoints
import com.example.a2.vitality.habitPoints
import com.example.a2.vitality.looksBad
import com.example.a2.vitality.looksGood
import com.example.a2.vitality.openLevel
import com.example.a2.vitality.withHabitPoints
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Which habits are good and which are bad before the user says (the app's own links and the habit's name), the companion's faces, and the small figures the new Calendar page is drawn from. */
class HabitDefaultsTest {
    // The user's own habits, as the phone holds them: only Doomscrolling is linked to break the Streak streak, the others are just named.
    private val streak = HabitFacts(2, true, null, "Streak")
    private val doomscrolling = HabitFacts(3, false, 2, "Doomscrolling")
    private val sweets = HabitFacts(4, false, null, "Sweets")
    private val junk = HabitFacts(5, false, null, "Junk")
    private val gym = HabitFacts(6, false, null, "Gym")
    private val drink = HabitFacts(7, false, null, "Drink")
    private val all = listOf(streak, doomscrolling, sweets, junk, gym, drink)

    @Test fun theRedGreenAndPurpleHabitsAreBadAndTheGymIsGoodWithoutAnyoneSayingSo() {
        val state = VitalityState()
        assertEquals(setOf(3L, 4L, 5L, 7L), defaultBadHabitIds(all))
        assertEquals(setOf(3L, 4L, 5L, 7L), state.badIds(all))
        listOf(doomscrolling, sweets, junk, drink).forEach { assertEquals(-BAD_HABIT_DAMAGE, state.habitPoints(it, all), it.name) }
        assertEquals(GOOD_HABIT_POINTS, state.habitPoints(gym, all))
    }

    @Test fun theNameDecidesWholeWordsOnly() {
        assertTrue(looksGood("Gym"))
        assertTrue(looksGood("🏋️ Gym session"))
        assertTrue(looksGood("Running"))
        assertTrue(looksGood("Morning walk"))
        assertTrue(looksGood("Reading"))
        assertFalse(looksGood("Drunk"), "'run' inside another word is nothing")
        assertTrue(looksBad("Sweets"))
        assertTrue(looksBad("Late drinks"))
        assertTrue(looksBad("Smoking"))
        assertTrue(looksBad("Takeaways"))
        assertFalse(looksBad("Gym drinks"), "a name that looks good is never bad, whatever else is in it")
    }

    @Test fun aHabitThatLooksGoodIsNeverBadEvenIfItBreaksTheStreak() {
        val running = HabitFacts(9, false, 2, "Running")
        assertFalse(9L in defaultBadHabitIds(all + running))
        assertEquals(GOOD_HABIT_POINTS, defaultGoodPoints(running))
    }

    @Test fun aHabitWithNothingToGoOnIsNotScoredUntilTheUserSaysSo() {
        val photos = HabitFacts(10, false, null, "Photos")
        assertEquals(0, VitalityState().habitPoints(photos, all + photos))
        assertEquals(0, defaultGoodPoints(photos))
    }

    @Test fun theChoiceInTheGearStillWinsAndGoingBackToTheUsualTakesItBack() {
        val withZero = VitalityState().withHabitPoints(gym, 0, all)
        assertEquals(0, withZero.habitPoints(gym, all), "the user can say the gym isn't scored")
        val back = withZero.withHabitPoints(gym, GOOD_HABIT_POINTS, all)
        assertEquals(GOOD_HABIT_POINTS, back.habitPoints(gym, all))
        assertTrue(back.habitSizes.isEmpty(), "the usual value is not stored: ${back.habitSizes}")
        val bigger = VitalityState().withHabitPoints(sweets, -25, all)
        assertEquals(-25, bigger.habitPoints(sweets, all))
    }

    // ---- the companion's faces ----

    @Test fun everyMoodHasItsOwnFaceAndSleepIsClosedEyes() {
        val faces = VitalityBand.entries.map { faceFor(it) } + faceFor(null)
        assertEquals(faces.size, faces.distinct().size, "no two moods look the same")
        assertEquals(MouthStyle.GRIN, faceFor(VitalityBand.RADIANT).mouth)
        assertEquals(EyeStyle.HAPPY, faceFor(VitalityBand.RADIANT).eyes)
        assertEquals(MouthStyle.SMILE, faceFor(VitalityBand.STRONG).mouth)
        assertEquals(MouthStyle.FROWN, faceFor(VitalityBand.DRAINED).mouth)
        assertTrue(faceFor(VitalityBand.DRAINED).sweat)
        assertEquals(EyeStyle.DIZZY, faceFor(VitalityBand.OUT_COLD).eyes)
        val asleep = faceFor(null)
        assertEquals(EyeStyle.CLOSED, asleep.eyes)
        assertTrue(asleep.zzz)
        assertEquals(BrowStyle.WORRIED, faceFor(VitalityBand.DRAINED).brows)
    }

    // ---- the Vitality card's words ----

    @Test fun theFoldButtonSaysWhatItWillDo() {
        assertEquals("More ▾", moreWord(VitalityLevel.SUMMARY))
        assertEquals("Less ▴", moreWord(VitalityLevel.FULL))
        assertEquals("Open", moreWord(VitalityLevel.ONE_ROW))
    }

    @Test fun theCardOpensAsTheSimpleFrontUnlessTheUserChoseOtherwise() {
        assertEquals(VitalityLevel.SUMMARY, VitalityState().openLevel())
        assertEquals(VitalityLevel.FULL, VitalityState(level = "FULL").openLevel())
        assertEquals(VitalityLevel.ONE_ROW, VitalityState(collapsed = true).openLevel())
    }

    @Test fun theHelpWindowShowsTheRealFigures() {
        assertEquals("+10 → +20 → +30", steps(10))
        assertEquals("−15 → −30 → −45 → −60", steps(-15))
    }

    // ---- the Calendar page ----

    @Test fun theHabitLinesShareTheLineEquallyBetweenTheColoursAndNeverMoreThanSix() {
        val a = Color.Red
        val b = Color.Green
        val c = Color.Blue
        assertTrue(habitLineStops(emptyList()).isEmpty())
        assertEquals(listOf(0f to a, 1f to a), habitLineStops(listOf(a)), "one habit: a plain line in its colour")
        val three = habitLineStops(listOf(a, b, c))
        assertEquals(listOf(a, a, b, b, c, c), three.map { it.second })
        assertEquals(0f, three.first().first)
        assertEquals(1f, three.last().first)
        assertEquals(HABIT_NEON_MAX * 2, habitLineStops(List(9) { a }).size, "at most six are laid out")
    }

    @Test fun theDayJustLeftIsNamedFromMidnightToSixOnly() {
        // 2026-12-07: "it's already gone to the 8th, but I was just in the 7th and I'm still awake" — a fainter white light (it was a frame until 12-09) stays on the 7th until 6 a.m.
        fun at(day: Int, hour: Int, minute: Int = 0) = java.time.LocalDateTime.of(2026, 12, day, hour, minute)
        val seventh = java.time.LocalDate.of(2026, 12, 7)
        assertEquals(seventh, com.example.a2.data.lastNightOf(at(8, 0)), "from the stroke of midnight")
        assertEquals(seventh, com.example.a2.data.lastNightOf(at(8, 5, 59)))
        assertEquals(null, com.example.a2.data.lastNightOf(at(8, 6)), "gone at six")
        assertEquals(null, com.example.a2.data.lastNightOf(at(7, 23, 59)), "and not before midnight")
        assertTrue(com.example.a2.data.LAST_NIGHT_STRENGTH < com.example.a2.ui.theme.TODAY_LIGHT, "slightly faded: even at the right-hand edge of its box, where it is strongest, it is fainter than today's light")
    }


    @Test fun aCellShowsTwoEmojiOrTheFirstAndHowManyMore() {
        assertEquals(listOf("🧴", "💧"), cellEmojiLine(listOf(DayEmoji("🧴", false), DayEmoji("💧", true))))
        assertEquals(listOf("🧴", "+2"), cellEmojiLine(listOf(DayEmoji("🧴", false), DayEmoji("💧", true), DayEmoji("✂️", false))))
    }

    @Test fun anEveningOfTheSkinCareIsNamedByItsDay() {
        val today = LocalDate.of(2026, 11, 27)
        // The sections no longer say their day (2026-12-09: the date header above them does, see DayLightTest); the menu that changes an evening still names it.
        assertEquals("Fri 27 Nov", skinDayLabel(today))
        assertEquals("Thu 26 Nov", skinDayLabel(today.minusDays(1)))
        assertEquals("Mon 30 Nov", skinDayLabel(today.plusDays(3)))
    }

    @Test fun theJournalAndTheSupplementsStartClosed() {
        val settings = CalendarInformationSettings()
        assertFalse(settings.journalExpanded)
        assertFalse(settings.supplementsExpanded)
        assertNotEquals(settings, settings.copy(journalExpanded = true))
    }
}
