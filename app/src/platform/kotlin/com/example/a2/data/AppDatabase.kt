package com.example.a2.data

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.Files
import me.Messages

/** Everything that is recorded, as it is saved. */
@Serializable
internal data class Records(
    val lastId: Long = 0,
    val habits: List<CustomHabit> = emptyList(),
    val habitLogs: List<CustomHabitLog> = emptyList(),
    val checkIns: List<CustomHabitCheckIn> = emptyList(),
    val habitNotes: List<HabitNote> = emptyList(),
    val events: List<CalendarEvent> = emptyList(),
    val eventCompletions: List<CalendarEventCompletion> = emptyList(),
    val tasks: List<RecurringTask> = emptyList(),
    val taskCompletions: List<RecurringTaskCompletion> = emptyList(),
    val dreams: List<Dream> = emptyList(),
)

/**
 * The same questions the Android app asks its database, answered from one JSON file (me-data.json, in the app's own folder). The records are kept
 * in memory; every change is shown at once and then written, whole and in one step, so a file is never left half written. A file that can't be
 * read is put aside under another name, never written over.
 */
class AppDatabase private constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val records = MutableStateFlow(load())
    private val writing = Mutex()

    private fun load(): Records {
        val text = Files.read(FILE) ?: return Records()
        return runCatching { json.decodeFromString<Records>(text) }.getOrElse {
            Files.write("me-data-unreadable.json", text)
            Records()
        }
    }

    private suspend fun <T> change(make: (Records) -> Pair<Records, T>): T = writing.withLock {
        val (next, answer) = make(records.value)
        if (next !== records.value) {
            records.value = next
            val saved = withContext(NonCancellable + Dispatchers.Default) { Files.write(FILE, json.encodeToString(Records.serializer(), next)) }
            if (!saved) Messages.show("This could not be saved. The iPhone may be full.")
        }
        answer
    }

    private suspend fun edit(make: (Records) -> Records) = change { make(it) to Unit }
    private fun <T> watch(read: (Records) -> T): Flow<T> = records.map(read).distinctUntilChanged()

    /** Adds something with the next number, or puts it in the place of the one that has its number already. */
    private fun <T> Records.put(item: T, id: Long, list: List<T>, idOf: (T) -> Long, numbered: (Long) -> T, save: Records.(List<T>) -> Records): Pair<Records, Long> {
        val own = if (id != 0L) id else lastId + 1
        val rest = if (id != 0L) list.filterNot { idOf(it) == id } else list
        return copy(lastId = maxOf(lastId, own)).save(rest + numbered(own)) to own
    }

    private fun <T> List<T>.swap(item: T, same: (T) -> Boolean): List<T> = map { if (same(it)) item else it }

    /** The days a workout was recorded: any habit whose name or emoji says so. */
    fun trainedDays(): Flow<Set<LocalDate>> = watch { r ->
        val gym = r.habits.filter { h -> "🏋" in h.emoji || TRAINING.any { it in h.name.lowercase() } }.map { it.id }.toSet()
        r.habitLogs.filter { it.habitId in gym }.map { LocalDate.ofEpochDay(it.dateEpochDay) }.toSet()
    }

    fun customHabitDao(): CustomHabitDao = object : CustomHabitDao {
        private fun Records.sorted() = habits.sortedWith(compareBy({ it.sortOrder }, { it.id }))
        override fun allHabits() = watch { it.sorted() }
        override suspend fun allHabitsOnce() = records.value.sorted()
        override suspend fun insertHabit(habit: CustomHabit): Long = change { r -> r.put(habit, habit.id, r.habits, { it.id }, { habit.copy(id = it) }) { copy(habits = it) } }
        override suspend fun updateHabit(habit: CustomHabit) = edit { r -> r.copy(habits = r.habits.swap(habit) { it.id == habit.id }) }
        override suspend fun changeEmoji(habitId: Long, emoji: String, onlyIfEmoji: String): Int = change { r ->
            val found = r.habits.firstOrNull { it.id == habitId && it.emoji == onlyIfEmoji } ?: return@change r to 0
            r.copy(habits = r.habits.swap(found.copy(emoji = emoji)) { it.id == habitId }) to 1
        }
        override suspend fun deleteHabit(habit: CustomHabit) = edit { r ->
            r.copy(
                habits = r.habits.filterNot { it.id == habit.id },
                habitLogs = r.habitLogs.filterNot { it.habitId == habit.id },
                habitNotes = r.habitNotes.filterNot { it.habitId == habit.id },
            )
        }
        override fun logsInRange(startEpochDay: Long, endEpochDay: Long) = watch { r -> r.habitLogs.filter { it.dateEpochDay in startEpochDay..endEpochDay } }
        override fun logsForDateFlow(epochDay: Long) = watch { r -> r.habitLogs.filter { it.dateEpochDay == epochDay } }
        override suspend fun deleteLog(epochDay: Long, habitId: Long) = edit { r -> r.copy(habitLogs = r.habitLogs.filterNot { it.dateEpochDay == epochDay && it.habitId == habitId }) }
        override suspend fun insertLog(log: CustomHabitLog) = edit { r -> if (log in r.habitLogs) r else r.copy(habitLogs = r.habitLogs + log) }
        override fun lastLoggedPerHabit() = watch { r -> r.habitLogs.groupBy { it.habitId }.map { (id, logs) -> CustomHabitLastLogged(id, logs.maxOf { it.dateEpochDay }) } }
        override fun totalCountPerHabit() = watch { r -> r.habitLogs.groupBy { it.habitId }.map { (id, logs) -> CustomHabitTotalCount(id, logs.size) } }
        override suspend fun markCheckedIn(checkIn: CustomHabitCheckIn) = edit { r -> if (checkIn in r.checkIns) r else r.copy(checkIns = r.checkIns + checkIn) }
        override fun checkedInCountFlow(epochDay: Long) = watch { r -> r.checkIns.count { it.dateEpochDay == epochDay } }
        override suspend fun checkedInCount(epochDay: Long): Int = records.value.checkIns.count { it.dateEpochDay == epochDay }
        override fun earliestTrackedDateFlow() = watch { r -> (r.habitLogs.map { it.dateEpochDay } + r.checkIns.map { it.dateEpochDay }).minOrNull() }
    }

    fun habitNoteDao(): HabitNoteDao = object : HabitNoteDao {
        override fun allNotes() = watch { it.habitNotes }
        override suspend fun noteFor(habitId: Long): HabitNote? = records.value.habitNotes.firstOrNull { it.habitId == habitId }
        override suspend fun upsert(note: HabitNote) = edit { r -> r.copy(habitNotes = r.habitNotes.filterNot { it.habitId == note.habitId } + note) }
    }

    fun eventDao(): EventDao = object : EventDao {
        private val byTime = compareBy<CalendarEvent>({ it.dateEpochDay }, { it.startMinuteOfDay })
        override fun eventDatesInRange(startEpochDay: Long, endEpochDay: Long) = watch { r -> r.events.map { it.dateEpochDay }.filter { it in startEpochDay..endEpochDay }.distinct() }
        override fun eventsInRange(startEpochDay: Long, endEpochDay: Long) = watch { r -> r.events.filter { it.dateEpochDay in startEpochDay..endEpochDay }.sortedWith(byTime) }
        override fun activeEvents() = watch { r -> r.events.filter { !it.completed }.sortedWith(byTime) }
        override suspend fun count(): Int = records.value.events.size
        override suspend fun byId(id: Long): CalendarEvent? = records.value.events.firstOrNull { it.id == id }
        override suspend fun overdueRecurringEvents(epochDay: Long): List<CalendarEvent> =
            records.value.events.filter { it.repeatIntervalDays != null && !it.isRecurringPaused && it.dateEpochDay < epochDay }
        override suspend fun insert(event: CalendarEvent): Long = change { r -> r.put(event, event.id, r.events, { it.id }, { event.copy(id = it) }) { copy(events = it) } }
        override suspend fun insertAll(events: List<CalendarEvent>) = events.forEach { insert(it) }
        override suspend fun update(event: CalendarEvent) = edit { r -> r.copy(events = r.events.swap(event) { it.id == event.id }) }
        override suspend fun delete(event: CalendarEvent) = edit { r ->
            r.copy(events = r.events.filterNot { it.id == event.id }, eventCompletions = r.eventCompletions.filterNot { it.eventId == event.id })
        }
        override suspend fun insertCompletion(completion: CalendarEventCompletion) {
            change { r -> r.put(completion, completion.id, r.eventCompletions, { it.id }, { completion.copy(id = it) }) { copy(eventCompletions = it) } }
        }
        override fun allCompletionsWithEvent() = watch { r ->
            val events = r.events.associateBy { it.id }
            r.eventCompletions.sortedWith(compareByDescending<CalendarEventCompletion> { it.completedDateEpochDay }.thenByDescending { it.id })
                .mapNotNull { done -> events[done.eventId]?.let { CalendarEventCompletionWithEvent(done, it) } }
        }
    }

    fun recurringTaskDao(): RecurringTaskDao = object : RecurringTaskDao {
        override fun activeTasks() = watch { r -> r.tasks.filter { it.isActive }.sortedWith(compareBy({ it.nextDueDateEpochDay }, { it.id })) }
        override fun allTasks() = watch { r -> r.tasks.sortedBy { it.name } }
        override suspend fun allTasksOnce(): List<RecurringTask> = records.value.tasks
        override suspend fun insert(task: RecurringTask): Long = change { r -> r.put(task, task.id, r.tasks, { it.id }, { task.copy(id = it) }) { copy(tasks = it) } }
        override suspend fun update(task: RecurringTask) = edit { r -> r.copy(tasks = r.tasks.swap(task) { it.id == task.id }) }
        override suspend fun deleteById(taskId: Long) = edit { r ->
            r.copy(tasks = r.tasks.filterNot { it.id == taskId }, taskCompletions = r.taskCompletions.filterNot { it.taskId == taskId })
        }
        override suspend fun deleteCompletionsFor(taskId: Long) = edit { r -> r.copy(taskCompletions = r.taskCompletions.filterNot { it.taskId == taskId }) }
        override suspend fun insertCompletion(completion: RecurringTaskCompletion) {
            change { r -> r.put(completion, completion.id, r.taskCompletions, { it.id }, { completion.copy(id = it) }) { copy(taskCompletions = it) } }
        }
        override fun allCompletionsWithTask() = watch { r ->
            val tasks = r.tasks.associateBy { it.id }
            r.taskCompletions.sortedWith(compareByDescending<RecurringTaskCompletion> { it.completedDateEpochDay }.thenByDescending { it.id })
                .mapNotNull { done -> tasks[done.taskId]?.let { RecurringTaskCompletionWithTask(done, it) } }
        }
    }

    fun dreamDao(): DreamDao = object : DreamDao {
        private val newest = compareByDescending<Dream> { it.dateEpochDay }.thenByDescending { it.recordedTime }
        override fun dreamsByStatus(status: DreamStatus) = watch { r -> r.dreams.filter { it.status == status }.sortedWith(newest) }
        override fun dreamsForDateByStatus(status: DreamStatus, epochDay: Long) =
            watch { r -> r.dreams.filter { it.status == status && it.dateEpochDay == epochDay }.sortedByDescending { it.recordedTime } }
        override fun byId(id: Long) = watch { r -> r.dreams.firstOrNull { it.id == id } }
        override suspend fun singleByStatus(status: DreamStatus): Dream? = records.value.dreams.firstOrNull { it.status == status }
        override suspend fun insert(dream: Dream): Long = change { r -> r.put(dream, dream.id, r.dreams, { it.id }, { dream.copy(id = it) }) { copy(dreams = it) } }
        override suspend fun update(dream: Dream) = edit { r -> r.copy(dreams = r.dreams.swap(dream) { it.id == dream.id }) }
        override suspend fun delete(dream: Dream) = edit { r -> r.copy(dreams = r.dreams.filterNot { it.id == dream.id }) }
    }

    companion object {
        private const val FILE = "me-data.json"
        private val TRAINING = listOf("gym", "workout", "training", "weights")
        private var instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase = instance ?: AppDatabase().also { instance = it }

        /** Opens the file again from the start (tests). */
        internal fun reopen(): AppDatabase = AppDatabase().also { instance = it }
    }
}
