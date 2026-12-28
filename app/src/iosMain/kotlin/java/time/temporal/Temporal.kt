package java.time.temporal

import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime

interface TemporalAccessor

/** Anything on the calendar or the clock. */
interface Temporal : TemporalAccessor {
    fun datePart(): LocalDate? = when (this) {
        is LocalDate -> this
        is LocalDateTime -> toLocalDate()
        is ZonedDateTime -> toLocalDate()
        else -> null
    }
    fun timePart(): LocalTime? = when (this) {
        is LocalTime -> this
        is LocalDateTime -> toLocalTime()
        is ZonedDateTime -> toLocalTime()
        else -> null
    }
}

fun interface TemporalAdjuster {
    fun adjust(date: LocalDate): LocalDate
}

object TemporalAdjusters {
    private fun forward(date: LocalDate, day: DayOfWeek): Long = (day.value - date.dayOfWeek.value).mod(7).toLong()
    private fun back(date: LocalDate, day: DayOfWeek): Long = (date.dayOfWeek.value - day.value).mod(7).toLong()

    fun nextOrSame(day: DayOfWeek) = TemporalAdjuster { it.plusDays(forward(it, day)) }
    fun previousOrSame(day: DayOfWeek) = TemporalAdjuster { it.minusDays(back(it, day)) }
    fun next(day: DayOfWeek) = TemporalAdjuster { it.plusDays(forward(it, day).let { n -> if (n == 0L) 7L else n }) }
    fun previous(day: DayOfWeek) = TemporalAdjuster { it.minusDays(back(it, day).let { n -> if (n == 0L) 7L else n }) }
    fun firstDayOfMonth() = TemporalAdjuster { it.withDayOfMonth(1) }
    fun lastDayOfMonth() = TemporalAdjuster { it.withDayOfMonth(it.lengthOfMonth()) }
}

enum class ChronoUnit(internal val nanos: Long) {
    NANOS(1), MILLIS(1_000_000), SECONDS(1_000_000_000), MINUTES(60_000_000_000), HOURS(3_600_000_000_000), DAYS(86_400_000_000_000),
    WEEKS(0), MONTHS(0), YEARS(0);

    /** How many whole units there are from [start] to [end]: negative when [end] is earlier, and never rounded up. */
    fun between(start: Temporal, end: Temporal): Long = when {
        start is LocalDate -> dates(start, LocalDate.from(end))
        start is YearMonth -> YearMonth.from(end).index.minus(start.index).let { if (this == YEARS) it / 12 else if (this == MONTHS) it else throw DateTimeException("No $this between months") }
        start is LocalTime -> (LocalTime.from(end).toNanoOfDay() - start.toNanoOfDay()) / nanos
        start is LocalDateTime && end is LocalDateTime -> moments(start, end)
        start is LocalDateTime && end is ZonedDateTime -> moments(start, end.toLocalDateTime())
        start is ZonedDateTime && end is ZonedDateTime ->
            if (this >= DAYS) moments(start.toLocalDateTime(), end.withZoneSameInstant(start.zone).toLocalDateTime()) else instants(start.toInstant(), end.toInstant())
        start is Instant && end is Instant -> instants(start, end)
        else -> throw DateTimeException("No $this between $start and $end")
    }

    private fun dates(start: LocalDate, end: LocalDate): Long = when (this) {
        DAYS -> end.toEpochDay() - start.toEpochDay()
        WEEKS -> (end.toEpochDay() - start.toEpochDay()) / 7
        MONTHS -> start.monthsUntil(end)
        YEARS -> start.monthsUntil(end) / 12
        else -> throw DateTimeException("A date has no $this")
    }

    private fun moments(start: LocalDateTime, end: LocalDateTime): Long {
        if (this < DAYS) return whole(end.epochSecondAsUtc() - start.epochSecondAsUtc(), end.nano - start.nano)
        val day = end.toLocalDate()
        val whole = when {
            day > start.toLocalDate() && end.toLocalTime() < start.toLocalTime() -> day.minusDays(1)
            day < start.toLocalDate() && end.toLocalTime() > start.toLocalTime() -> day.plusDays(1)
            else -> day
        }
        return dates(start.toLocalDate(), whole)
    }

    private fun instants(start: Instant, end: Instant): Long =
        if (this > DAYS) throw DateTimeException("No $this between two moments") else whole(end.epochSecond - start.epochSecond, end.nano - start.nano)

    /** [seconds] and [nano] (which may pull the other way) as whole units. */
    private fun whole(seconds: Long, nano: Int): Long {
        val s = if (seconds > 0 && nano < 0) seconds - 1 else if (seconds < 0 && nano > 0) seconds + 1 else seconds
        val n = if (seconds > 0 && nano < 0) nano + 1_000_000_000L else if (seconds < 0 && nano > 0) nano - 1_000_000_000L else nano.toLong()
        return if (nanos >= 1_000_000_000) s / (nanos / 1_000_000_000) else s * (1_000_000_000 / nanos) + n / nanos
    }
}
