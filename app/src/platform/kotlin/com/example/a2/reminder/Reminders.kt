package com.example.a2.reminder

import android.content.Context
import com.example.a2.data.CalendarEvent
import com.example.a2.data.NO_TIME_MINUTE
import com.example.a2.data.RecurringTask
import java.time.LocalDate
import java.time.ZoneId
import me.Notifications

private const val DEFAULT_REMINDER_MINUTE = 9 * 60

/** Asks the phone for one notification, [daysBefore] days before [epochDay] (at 09:00 unless the thing has its own time). Null, or a time gone by, asks for none. */
private fun remind(id: String, title: String, epochDay: Long, daysBefore: Int?, minuteOfDay: Int) {
    Notifications.cancel(id)
    if (daysBefore == null) return
    val minute = if (minuteOfDay == NO_TIME_MINUTE) DEFAULT_REMINDER_MINUTE else minuteOfDay
    val at = LocalDate.ofEpochDay(epochDay).minusDays(daysBefore.toLong()).atStartOfDay().plusMinutes(minute.toLong()).atZone(ZoneId.systemDefault())
    val seconds = (at.toInstant().toEpochMilli() - System.currentTimeMillis()) / 1000
    val whenItIs = when (daysBefore) { 0 -> "Today"; 1 -> "Tomorrow"; else -> "In $daysBefore days" }
    if (seconds > 0) Notifications.schedule(id, title, whenItIs, seconds)
}

object ReminderScheduler {
    fun schedule(context: Context, event: CalendarEvent) =
        remind("event-${event.id}", event.title, event.dateEpochDay, event.reminderDaysBefore.takeUnless { event.isRecurringPaused }, event.startMinuteOfDay)
    fun cancel(context: Context, eventId: Long) = Notifications.cancel("event-$eventId")
}

object TaskReminderScheduler {
    fun schedule(context: Context, task: RecurringTask) =
        remind("task-${task.id}", task.name, task.nextDueDateEpochDay, task.reminderDaysBefore, task.reminderTimeMinuteOfDay)
    fun cancel(context: Context, taskId: Long) = Notifications.cancel("task-$taskId")
}
