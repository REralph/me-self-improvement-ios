package me

import android.content.Context
import com.example.a2.care.BEGUN_SUPPLEMENTS
import com.example.a2.care.CareRepository
import com.example.a2.care.CareState
import com.example.a2.care.SkinState
import com.example.a2.care.Supplement
import com.example.a2.care.VitaminState
import com.example.a2.care.WorkSchedule
import com.example.a2.care.planRoutine
import com.example.a2.care.planZinc
import com.example.a2.care.vitaminEntries
import com.example.a2.data.AppDatabase
import com.example.a2.data.CalendarEvent
import com.example.a2.data.CalendarExtrasRepository
import com.example.a2.data.CustomHabit
import com.example.a2.data.CustomHabitCheckIn
import com.example.a2.data.CustomHabitLog
import com.example.a2.data.Dream
import com.example.a2.data.HabitDisplayValue
import com.example.a2.data.HabitNote
import com.example.a2.data.LifeSettingsRepository
import com.example.a2.data.RecurringTask
import com.example.a2.data.RecurringTaskCompletion
import com.example.a2.data.RepeatUnit
import java.time.LocalDate

/** Made-up records for the pictures: half a year of habits, skin care, supplements, things to do and dreams. Nobody's real data. */
object Sample {
    suspend fun fill(context: Context, today: LocalDate = LocalDate.now()) {
        val gymDays = habits(context, today)
        thingsToDo(context, today)
        dreams(context, today)
        care(context, today, gymDays)
        LifeSettingsRepository.getInstance(context).setDateOfBirth(today.minusYears(28).minusMonths(4))
    }

    private suspend fun habits(context: Context, today: LocalDate): Set<LocalDate> {
        val dao = AppDatabase.getInstance(context).customHabitDao()
        dao.allHabitsOnce().forEach { dao.deleteHabit(it) } // the ones the app puts in by itself
        val counted = setOf(HabitDisplayValue.LAST_TIME, HabitDisplayValue.TOTAL)
        val streak = dao.insertHabit(
            CustomHabit(emoji = "🔥", name = "Streak", nickname = "Streak", colorArgb = 0xFF81D4FA.toInt(), isStreakHabit = true, displayValues = setOf(HabitDisplayValue.STREAK)),
        )
        // Each habit with the days it was done, counted back from today (0).
        val others: List<Pair<CustomHabit, (Int) -> Boolean>> = listOf(
            CustomHabit(emoji = "🏋️", name = "Gym", nickname = "Gym", colorArgb = 0xFFFFB74D.toInt(), displayValues = counted) to { back -> back % 7 in setOf(1, 3, 5) },
            CustomHabit(emoji = "📖", name = "Reading", nickname = "Reading", colorArgb = 0xFF9CCC65.toInt(), displayValues = counted) to { back -> back % 5 in setOf(1, 2) },
            CustomHabit(emoji = "🍕", name = "Takeaway", nickname = "Takeaway", colorArgb = 0xFFE57373.toInt(), breaksStreakOfHabitId = streak, displayValues = counted) to { back -> back % 17 == 9 },
            CustomHabit(emoji = "🧘", name = "Meditating", nickname = "Meditating", colorArgb = 0xFF5C6BC0.toInt(), displayValues = counted) to { back -> back % 3 == 1 },
            CustomHabit(emoji = "🤸", name = "Morning stretches", nickname = "Morning stretches", colorArgb = 0xFF26A69A.toInt(), displayValues = counted) to { back -> back % 4 == 0 },
        )
        others.forEachIndexed { at, (habit, doneOn) ->
            val id = dao.insertHabit(habit.copy(sortOrder = at + 1))
            for (back in 0..DAYS) if (doneOn(back)) dao.insertLog(CustomHabitLog(today.minusDays(back.toLong()).toEpochDay(), id))
            if (habit.name == "Reading") AppDatabase.getInstance(context).habitNoteDao().upsert(HabitNote(id, "Ten pages before bed. It makes falling asleep easier.", selected = true))
        }
        for (back in 0..DAYS) dao.markCheckedIn(CustomHabitCheckIn(today.minusDays(back.toLong()).toEpochDay()))
        return (0..DAYS).filter { others.first().second(it) }.map { today.minusDays(it.toLong()) }.toSet()
    }

    private suspend fun thingsToDo(context: Context, today: LocalDate) {
        val db = AppDatabase.getInstance(context)
        suspend fun task(name: String, every: Int, unit: RepeatUnit, dueIn: Long, done: List<Int> = emptyList()) {
            val id = db.recurringTaskDao().insert(
                RecurringTask(name = name, startDateEpochDay = today.minusDays(60).toEpochDay(), nextDueDateEpochDay = today.plusDays(dueIn).toEpochDay(), repeatInterval = every, repeatUnit = unit, showDaysBefore = 14),
            )
            done.forEach { back ->
                val day = today.minusDays(back.toLong()).toEpochDay()
                db.recurringTaskDao().insertCompletion(RecurringTaskCompletion(taskId = id, completedDateEpochDay = day, dueDateEpochDay = day))
            }
        }
        task("Water plants", 3, RepeatUnit.DAYS, dueIn = 0, done = listOf(3, 6, 9, 12, 15))
        task("Change bed sheets", 2, RepeatUnit.WEEKS, dueIn = 1, done = listOf(13))
        task("Clean the bathroom", 1, RepeatUnit.WEEKS, dueIn = 3, done = listOf(4, 11))
        task("Renew gym membership", 1, RepeatUnit.MONTHS, dueIn = 12)

        fun at(hour: Int, minute: Int) = hour * 60 + minute
        db.eventDao().insertAll(
            listOf(
                CalendarEvent(title = "Dentist", dateEpochDay = today.plusDays(2).toEpochDay(), startMinuteOfDay = at(10, 30)),
                CalendarEvent(title = "Team call", dateEpochDay = today.plusDays(4).toEpochDay(), startMinuteOfDay = at(14, 0)),
                CalendarEvent(title = "Cinema", dateEpochDay = today.plusDays(6).toEpochDay(), startMinuteOfDay = at(19, 15)),
                CalendarEvent(title = "Birthday dinner", dateEpochDay = today.plusDays(16).toEpochDay(), startMinuteOfDay = at(18, 30)),
            ),
        )
        val emojis = listOf("Water plants" to "💧", "Change bed sheets" to "🛏️", "Clean the bathroom" to "🧽", "Renew gym membership" to "🎫", "Dentist" to "🦷", "Team call" to "📞", "Cinema" to "🎬", "Birthday dinner" to "🎂")
        CalendarExtrasRepository.getInstance(context).update { extras -> emojis.fold(extras) { now, (title, emoji) -> now.withEmoji(title, emoji) } }
    }

    private suspend fun dreams(context: Context, today: LocalDate) {
        val told = listOf(
            Triple(1, "Flying over the city", "I could glide between the rooftops just by leaning forward. The river below was glowing blue, and I landed on a bridge that wasn't there before."),
            Triple(4, "The endless library", "Every shelf opened onto another room. Someone had left notes in the margins, and they were in my handwriting."),
            Triple(9, "Underwater train", "The train went under the sea and nobody seemed surprised. Whales swam past the windows at every station."),
            Triple(17, "A garden on the roof", "The plants were taller than the building. I was looking for a door that a cat kept moving."),
            Triple(26, "Late for an exam", "The corridors kept getting longer, but the exam turned out to be drawing a map of an island."),
        )
        val dao = AppDatabase.getInstance(context).dreamDao()
        told.forEach { (back, title, text) ->
            val day = today.minusDays(back.toLong())
            val woke = day.toEpochDay() * 86_400_000L + 7 * 3_600_000L + back * 60_000L
            dao.insert(Dream(dateEpochDay = day.toEpochDay(), recordedTime = woke, title = title, description = text, createdAt = woke, updatedAt = woke))
        }
    }

    /** Three weeks of the app's own plan, followed on most days. */
    private fun care(context: Context, today: LocalDate, gymDays: Set<LocalDate>) {
        val start = today.minusDays(21)
        val days = generateSequence(start) { it.plusDays(1) }.takeWhile { it.isBefore(today) }.toList()
        var skin = SkinState(startedOn = start, confirmFrom = start)
        for (day in days) {
            val tonight = planRoutine(day, start, 0, skin.log, WorkSchedule.EMPTY, confirmFrom = start).last()
            if (!tonight.restTonight && day != today.minusDays(8)) skin = skin.setEvening(day, tonight.eveningKind, true)
        }
        var vitamins = VitaminState(tickFrom = start, trackedFrom = start)
        BEGUN_SUPPLEMENTS.forEach { vitamins = vitamins.setBegan(it, start) }
        for (day in days + today) {
            val zincTaken = vitamins.marks.filterValues { it[Supplement.ZINC] == true }.keys
            val zinc = planZinc(day, start, zincTaken, vitamins.settings, tickFrom = start)
            val due = vitaminEntries(day, day, vitamins.settings, day in gymDays, zinc, emptyMap(), start).filter { it.scheduledByDefault }.map { it.supplement }
            // All but one now and then, and only the first two so far today.
            val taken = if (day == today) due.take(2) else due.filterIndexed { at, _ -> (day.toEpochDay() + at) % 13 != 0L }
            taken.forEach { vitamins = vitamins.setMark(day, it, true) }
        }
        CareRepository.getInstance(context).change { CareState(skin, vitamins) }
    }

    private const val DAYS = 200
}
