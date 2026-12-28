import com.example.a2.data.CalendarEvent
import com.example.a2.data.RecurringTask
import com.example.a2.data.RepeatUnit
import com.example.a2.reminder.ReminderScheduler
import com.example.a2.reminder.TaskReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import me.MeApplication
import me.Notifications

/** What the iPhone is asked to show, and when. */
class RemindersTest {
    private val today = LocalDate.now()
    private fun event(inDays: Long, daysBefore: Int?, minute: Int = -1, paused: Boolean = false) =
        CalendarEvent(id = 5, title = "Dentist", dateEpochDay = today.plusDays(inDays).toEpochDay(), startMinuteOfDay = minute, reminderDaysBefore = daysBefore, isRecurringPaused = paused)

    private fun secondsUntil(inDays: Long, at: LocalTime) = java.time.Duration.between(ZonedDateTime.now(), today.plusDays(inDays).atTime(at).atZone(java.time.ZoneId.systemDefault())).seconds

    @BeforeTest fun none() = Notifications.waiting.clear()

    @Test fun theDayBeforeAtNine() {
        ReminderScheduler.schedule(MeApplication, event(inDays = 3, daysBefore = 1))
        val (title, text, seconds) = Notifications.waiting.getValue("event-5")
        assertEquals("Dentist" to "Tomorrow", title to text)
        assertTrue(seconds - secondsUntil(2, LocalTime.of(9, 0)) in -2..2, "$seconds")
    }

    @Test fun atTheEventsOwnTime() {
        ReminderScheduler.schedule(MeApplication, event(inDays = 1, daysBefore = 0, minute = 14 * 60 + 30))
        val (_, text, seconds) = Notifications.waiting.getValue("event-5")
        assertEquals("Today", text)
        assertTrue(seconds - secondsUntil(1, LocalTime.of(14, 30)) in -2..2, "$seconds")
    }

    @Test fun noneWhenItIsOffPausedOrPast() {
        for (e in listOf(event(3, null), event(3, 1, paused = true), event(-2, 0), event(1, 5))) {
            ReminderScheduler.schedule(MeApplication, event(inDays = 3, daysBefore = 1)) // one set earlier goes too
            ReminderScheduler.schedule(MeApplication, e)
            assertTrue(Notifications.waiting.isEmpty(), "$e")
        }
    }

    @Test fun tasksHaveTheirOwn() {
        val due = today.plusDays(4).toEpochDay()
        ReminderScheduler.schedule(MeApplication, event(inDays = 3, daysBefore = 1))
        TaskReminderScheduler.schedule(MeApplication, RecurringTask(id = 5, name = "Bins", startDateEpochDay = due, nextDueDateEpochDay = due, repeatInterval = 1, repeatUnit = RepeatUnit.WEEKS, reminderDaysBefore = 2, reminderTimeMinuteOfDay = 20 * 60))
        assertEquals(setOf("event-5", "task-5"), Notifications.waiting.keys)
        assertEquals("In 2 days", Notifications.waiting.getValue("task-5").second)
        TaskReminderScheduler.cancel(MeApplication, 5)
        assertEquals(setOf("event-5"), Notifications.waiting.keys)
    }
}
