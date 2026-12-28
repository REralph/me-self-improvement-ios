package me

import android.content.Context
import android.content.SharedPreferences
import com.example.a2.data.AppDatabase
import com.example.a2.data.CalendarEvent
import com.example.a2.data.CalendarEventCompletion
import com.example.a2.data.CustomHabit
import com.example.a2.data.CustomHabitLog
import com.example.a2.data.CustomHabitTotalCount
import com.example.a2.data.Dream
import com.example.a2.data.DreamStatus
import com.example.a2.data.HabitNote
import com.example.a2.data.RecurringTask
import com.example.a2.data.RecurringTaskCompletion
import com.example.a2.data.RepeatUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** What is recorded has to be there the next time the app opens: each test closes the file and opens it again. */
class StorageTest {
    private val day = 20_800L
    private val db get() = AppDatabase.getInstance(MeApplication)
    private fun habit(name: String, order: Int = 0) = CustomHabit(emoji = "📖", name = name, nickname = name, colorArgb = 1, sortOrder = order)

    private fun closeAndOpen() {
        SharedPreferences.forgetAll()
        AppDatabase.reopen()
    }

    @BeforeTest fun empty() {
        Files.useSampleFolder()
        closeAndOpen()
    }

    @Test fun habitsAndTheirDays() = runBlocking {
        val walk = db.customHabitDao().insertHabit(habit("Walk", order = 2))
        val read = db.customHabitDao().insertHabit(habit("Read", order = 1))
        for (d in listOf(day, day, day + 3)) db.customHabitDao().insertLog(CustomHabitLog(d, read))
        closeAndOpen()
        val dao = db.customHabitDao()
        assertEquals(listOf("Read", "Walk"), dao.allHabitsOnce().map { it.name })
        assertEquals(listOf(CustomHabitTotalCount(read, 2)), dao.totalCountPerHabit().first(), "the same day twice is one day")
        assertEquals(day + 3, dao.lastLoggedPerHabit().first().single().lastDate)
        dao.deleteLog(day, read)
        dao.updateHabit(dao.allHabitsOnce().first { it.id == walk }.copy(name = "Long walk"))
        closeAndOpen()
        assertEquals(listOf(CustomHabitLog(day + 3, read)), db.customHabitDao().logsInRange(day, day + 9).first())
        assertEquals(listOf("Read", "Long walk"), db.customHabitDao().allHabitsOnce().map { it.name })
    }

    @Test fun aHabitTakesItsDaysAndNotesWithIt() = runBlocking {
        val ids = listOf("Read", "Walk").map { db.customHabitDao().insertHabit(habit(it)) }
        for (id in ids) {
            db.customHabitDao().insertLog(CustomHabitLog(day, id))
            db.habitNoteDao().upsert(HabitNote(id, "- a note", selected = true))
        }
        db.customHabitDao().deleteHabit(db.customHabitDao().allHabitsOnce().first { it.id == ids[0] })
        closeAndOpen()
        assertEquals(listOf(ids[1]), db.customHabitDao().logsForDateFlow(day).first().map { it.habitId })
        assertNull(db.habitNoteDao().noteFor(ids[0]))
        assertEquals("- a note", db.habitNoteDao().noteFor(ids[1])?.text)
        assertNotEquals(ids[0], db.customHabitDao().insertHabit(habit("Swim")), "a number is never used twice")
    }

    @Test fun eventsAndTasks() = runBlocking {
        val event = db.eventDao().insert(CalendarEvent(title = "Dentist", dateEpochDay = day, startMinuteOfDay = 600))
        db.eventDao().insertCompletion(CalendarEventCompletion(eventId = event, completedDateEpochDay = day, dueDateEpochDay = day))
        val task = db.recurringTaskDao().insert(RecurringTask(name = "Water the plants", startDateEpochDay = day, nextDueDateEpochDay = day, repeatInterval = 3, repeatUnit = RepeatUnit.DAYS))
        db.recurringTaskDao().insertCompletion(RecurringTaskCompletion(taskId = task, completedDateEpochDay = day, dueDateEpochDay = day))
        closeAndOpen()
        assertEquals("Dentist", db.eventDao().allCompletionsWithEvent().first().single().event.title)
        assertEquals("Water the plants", db.recurringTaskDao().allCompletionsWithTask().first().single().task.name)
        db.eventDao().update(db.eventDao().byId(event)!!.copy(completed = true))
        db.recurringTaskDao().deleteById(task)
        closeAndOpen()
        assertTrue(db.eventDao().activeEvents().first().isEmpty())
        assertTrue(db.recurringTaskDao().allTasksOnce().isEmpty() && db.recurringTaskDao().allCompletionsWithTask().first().isEmpty())
    }

    @Test fun dreamsAndTheDraft() = runBlocking {
        val dao = db.dreamDao()
        dao.insert(Dream(dateEpochDay = day, title = "Flying", description = "Over the sea"))
        val draft = dao.insert(Dream(dateEpochDay = day + 1, title = "Half remem", status = DreamStatus.DRAFT))
        closeAndOpen()
        assertEquals("Flying", db.dreamDao().dreamsByStatus(DreamStatus.SAVED).first().single().title)
        assertEquals(draft, db.dreamDao().singleByStatus(DreamStatus.DRAFT)?.id)
        db.dreamDao().update(db.dreamDao().singleByStatus(DreamStatus.DRAFT)!!.copy(title = "Half remembered", status = DreamStatus.SAVED))
        closeAndOpen()
        assertEquals(listOf("Half remembered", "Flying"), db.dreamDao().dreamsByStatus(DreamStatus.SAVED).first().map { it.title }, "newest first")
        assertNull(db.dreamDao().singleByStatus(DreamStatus.DRAFT))
    }

    @Test fun aFileThatCannotBeReadIsPutAside() = runBlocking {
        Files.write("me-data.json", "{ half a fi")
        closeAndOpen()
        assertTrue(db.customHabitDao().allHabitsOnce().isEmpty())
        assertEquals("{ half a fi", Files.read("me-data-unreadable.json"))
    }

    @Test fun theFirstHabitsAreAddedOnlyOnce() = runBlocking {
        StarterHabits.addOnce()
        val first = db.customHabitDao().allHabitsOnce()
        assertTrue(first.any { it.isStreakHabit } && first.size >= 4)
        first.forEach { db.customHabitDao().deleteHabit(it) }
        closeAndOpen()
        StarterHabits.addOnce()
        assertTrue(db.customHabitDao().allHabitsOnce().isEmpty(), "habits taken away stay away")
    }

    @Test fun settings() {
        val prefs = MeApplication.getSharedPreferences("test", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("on", true).putInt("n", 7).putLong("big", 1_800_000_000_000).putString("word", "ü ☀").putString("gone", "x").apply()
        prefs.edit().putString("gone", null).apply()
        closeAndOpen()
        val again = MeApplication.getSharedPreferences("test", Context.MODE_PRIVATE)
        assertTrue(again.getBoolean("on", false))
        assertEquals(listOf(7L, 1_800_000_000_000), listOf(again.getInt("n", 0).toLong(), again.getLong("big", 0)))
        assertEquals("ü ☀", again.getString("word", null))
        assertFalse(again.contains("gone"))
    }

    @Test fun theSampleIsWhole() = runBlocking {
        Sample.fill(MeApplication)
        closeAndOpen()
        assertTrue(db.customHabitDao().allHabitsOnce().size >= 4 && db.dreamDao().dreamsByStatus(DreamStatus.SAVED).first().isNotEmpty())
        assertTrue(db.eventDao().activeEvents().first().isNotEmpty() || db.recurringTaskDao().allTasksOnce().isNotEmpty())
    }
}
