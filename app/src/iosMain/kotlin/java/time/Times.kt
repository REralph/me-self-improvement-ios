package java.time

import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.Temporal
import java.time.temporal.TemporalAdjuster

private const val NANOS = 1_000_000_000L
private const val DAY_NANOS = 86_400L * NANOS

class LocalTime private constructor(val hour: Int, val minute: Int, val second: Int, val nano: Int) : Temporal, Comparable<LocalTime> {
    fun toSecondOfDay(): Int = hour * 3600 + minute * 60 + second
    fun toNanoOfDay(): Long = toSecondOfDay() * NANOS + nano
    private fun shifted(nanos: Long): LocalTime = ofNanoOfDay((toNanoOfDay() + nanos % DAY_NANOS).mod(DAY_NANOS))
    fun plusHours(hours: Long): LocalTime = shifted(hours % 24 * 3600 * NANOS)
    fun minusHours(hours: Long): LocalTime = plusHours(-(hours % 24))
    fun plusMinutes(minutes: Long): LocalTime = shifted(minutes % 1440 * 60 * NANOS)
    fun minusMinutes(minutes: Long): LocalTime = plusMinutes(-(minutes % 1440))
    fun plusSeconds(seconds: Long): LocalTime = shifted(seconds % 86_400 * NANOS)
    fun minusSeconds(seconds: Long): LocalTime = plusSeconds(-(seconds % 86_400))
    fun withHour(hour: Int): LocalTime = of(hour, minute, second, nano)
    fun withMinute(minute: Int): LocalTime = of(hour, minute, second, nano)
    fun withSecond(second: Int): LocalTime = of(hour, minute, second, nano)
    fun withNano(nano: Int): LocalTime = of(hour, minute, second, nano)
    fun truncatedTo(unit: ChronoUnit): LocalTime = ofNanoOfDay(toNanoOfDay() / unit.nanos * unit.nanos)
    fun isBefore(other: LocalTime): Boolean = this < other
    fun isAfter(other: LocalTime): Boolean = this > other
    fun atDate(date: LocalDate): LocalDateTime = LocalDateTime.of(date, this)
    fun format(formatter: DateTimeFormatter): String = formatter.format(this)

    override fun compareTo(other: LocalTime): Int = toNanoOfDay().compareTo(other.toNanoOfDay())
    override fun equals(other: Any?): Boolean = other is LocalTime && toNanoOfDay() == other.toNanoOfDay()
    override fun hashCode(): Int = toNanoOfDay().hashCode()
    override fun toString(): String = buildString {
        append(two(hour)).append(':').append(two(minute))
        if (second > 0 || nano > 0) append(':').append(two(second))
        if (nano > 0) append('.').append(
            when {
                nano % 1_000_000 == 0 -> (nano / 1_000_000).toString().padStart(3, '0')
                nano % 1_000 == 0 -> (nano / 1_000).toString().padStart(6, '0')
                else -> nano.toString().padStart(9, '0')
            },
        )
    }

    companion object {
        val MIDNIGHT: LocalTime = LocalTime(0, 0, 0, 0)
        val MIN: LocalTime = MIDNIGHT
        val NOON: LocalTime = LocalTime(12, 0, 0, 0)
        val MAX: LocalTime = LocalTime(23, 59, 59, 999_999_999)

        fun of(hour: Int, minute: Int, second: Int = 0, nanoOfSecond: Int = 0): LocalTime {
            if (hour !in 0..23 || minute !in 0..59 || second !in 0..59 || nanoOfSecond !in 0..999_999_999) throw DateTimeException("No such time: $hour:$minute:$second")
            return LocalTime(hour, minute, second, nanoOfSecond)
        }
        fun ofSecondOfDay(second: Long): LocalTime {
            if (second !in 0 until 86_400L) throw DateTimeException("No such second of the day: $second")
            return ofNanoOfDay(second * NANOS)
        }
        fun ofNanoOfDay(nano: Long): LocalTime {
            if (nano !in 0 until 86_400L * NANOS) throw DateTimeException("No such moment of the day: $nano")
            val seconds = (nano / NANOS).toInt()
            return LocalTime(seconds / 3600, seconds / 60 % 60, seconds % 60, (nano % NANOS).toInt())
        }
        fun now(): LocalTime = LocalDateTime.now().toLocalTime()
        fun from(temporal: Temporal): LocalTime = temporal.timePart() ?: throw DateTimeException("No time in $temporal")
        fun parse(text: CharSequence): LocalTime = parse(text, DateTimeFormatter.ISO_LOCAL_TIME)
        fun parse(text: CharSequence, formatter: DateTimeFormatter): LocalTime = formatter.parseTime(text.toString())
    }
}

class LocalDateTime private constructor(private val date: LocalDate, private val time: LocalTime) : Temporal, Comparable<LocalDateTime> {
    val year: Int get() = date.year
    val month: Month get() = date.month
    val monthValue: Int get() = date.monthValue
    val dayOfMonth: Int get() = date.dayOfMonth
    val dayOfWeek: DayOfWeek get() = date.dayOfWeek
    val dayOfYear: Int get() = date.dayOfYear
    val hour: Int get() = time.hour
    val minute: Int get() = time.minute
    val second: Int get() = time.second
    val nano: Int get() = time.nano

    fun toLocalDate(): LocalDate = date
    fun toLocalTime(): LocalTime = time
    internal fun epochSecondAsUtc(): Long = date.toEpochDay() * 86_400 + time.toSecondOfDay()

    private fun shifted(nanos: Long): LocalDateTime {
        val total = time.toNanoOfDay() + nanos % DAY_NANOS
        return LocalDateTime(date.plusDays(nanos / DAY_NANOS + total.floorDiv(DAY_NANOS)), LocalTime.ofNanoOfDay(total.mod(DAY_NANOS)))
    }
    fun plusDays(days: Long): LocalDateTime = LocalDateTime(date.plusDays(days), time)
    fun minusDays(days: Long): LocalDateTime = plusDays(-days)
    fun plusWeeks(weeks: Long): LocalDateTime = plusDays(weeks * 7)
    fun minusWeeks(weeks: Long): LocalDateTime = plusDays(-weeks * 7)
    fun plusMonths(months: Long): LocalDateTime = LocalDateTime(date.plusMonths(months), time)
    fun minusMonths(months: Long): LocalDateTime = plusMonths(-months)
    fun plusYears(years: Long): LocalDateTime = LocalDateTime(date.plusYears(years), time)
    fun minusYears(years: Long): LocalDateTime = plusYears(-years)
    fun plusHours(hours: Long): LocalDateTime = plusDays(hours / 24).shifted(hours % 24 * 3600 * NANOS)
    fun minusHours(hours: Long): LocalDateTime = plusHours(-hours)
    fun plusMinutes(minutes: Long): LocalDateTime = plusDays(minutes / 1440).shifted(minutes % 1440 * 60 * NANOS)
    fun minusMinutes(minutes: Long): LocalDateTime = plusMinutes(-minutes)
    fun plusSeconds(seconds: Long): LocalDateTime = plusDays(seconds / 86_400).shifted(seconds % 86_400 * NANOS)
    fun minusSeconds(seconds: Long): LocalDateTime = plusSeconds(-seconds)
    fun plusNanos(nanos: Long): LocalDateTime = shifted(nanos)
    fun withHour(hour: Int): LocalDateTime = LocalDateTime(date, time.withHour(hour))
    fun withMinute(minute: Int): LocalDateTime = LocalDateTime(date, time.withMinute(minute))
    fun withSecond(second: Int): LocalDateTime = LocalDateTime(date, time.withSecond(second))
    fun withNano(nano: Int): LocalDateTime = LocalDateTime(date, time.withNano(nano))
    fun withDayOfMonth(day: Int): LocalDateTime = LocalDateTime(date.withDayOfMonth(day), time)
    fun with(time: LocalTime): LocalDateTime = LocalDateTime(date, time)
    fun with(date: LocalDate): LocalDateTime = LocalDateTime(date, time)
    fun with(adjuster: TemporalAdjuster): LocalDateTime = LocalDateTime(date.with(adjuster), time)
    fun truncatedTo(unit: ChronoUnit): LocalDateTime = if (unit == ChronoUnit.DAYS) date.atStartOfDay() else LocalDateTime(date, time.truncatedTo(unit))
    fun atZone(zone: ZoneId): ZonedDateTime = ZonedDateTime.of(this, zone)

    fun isBefore(other: LocalDateTime): Boolean = this < other
    fun isAfter(other: LocalDateTime): Boolean = this > other
    fun until(end: LocalDateTime, unit: ChronoUnit): Long = unit.between(this, end)
    fun format(formatter: DateTimeFormatter): String = formatter.format(this)

    override fun compareTo(other: LocalDateTime): Int = date.compareTo(other.date).let { if (it != 0) it else time.compareTo(other.time) }
    override fun equals(other: Any?): Boolean = other is LocalDateTime && date == other.date && time == other.time
    override fun hashCode(): Int = date.hashCode() * 31 + time.hashCode()
    override fun toString(): String = "${date}T$time"

    companion object {
        fun of(date: LocalDate, time: LocalTime): LocalDateTime = LocalDateTime(date, time)
        fun of(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): LocalDateTime =
            LocalDateTime(LocalDate.of(year, month, day), LocalTime.of(hour, minute, second))
        fun of(year: Int, month: Month, day: Int, hour: Int, minute: Int, second: Int = 0): LocalDateTime = of(year, month.value, day, hour, minute, second)
        fun ofInstant(instant: Instant, zone: ZoneId): LocalDateTime = instant.atZone(zone).toLocalDateTime()
        internal fun ofEpochSecondUtc(second: Long, nano: Int): LocalDateTime =
            LocalDateTime(LocalDate.ofEpochDay(second.floorDiv(86_400L)), LocalTime.ofNanoOfDay(second.mod(86_400L) * NANOS + nano))
        fun now(): LocalDateTime = ZonedDateTime.now().toLocalDateTime()
        fun now(zone: ZoneId): LocalDateTime = ZonedDateTime.now(zone).toLocalDateTime()
        fun parse(text: CharSequence): LocalDateTime = text.toString().split('T', limit = 2).let { (d, t) -> LocalDateTime(LocalDate.parse(d), LocalTime.parse(t)) }
    }
}

class Instant private constructor(val epochSecond: Long, val nano: Int) : Temporal, Comparable<Instant> {
    fun toEpochMilli(): Long = epochSecond * 1000 + nano / 1_000_000
    fun atZone(zone: ZoneId): ZonedDateTime = ZonedDateTime.ofInstant(this, zone)
    fun plusMillis(millis: Long): Instant = ofEpochMilli(epochSecond * 1000 + millis).let { Instant(it.epochSecond, it.nano).plusNanosOf(nano) }
    private fun plusNanosOf(extra: Int): Instant = (nano.toLong() + extra).let { Instant(epochSecond + it / NANOS, (it % NANOS).toInt()) }
    fun minusMillis(millis: Long): Instant = plusMillis(-millis)
    fun plusSeconds(seconds: Long): Instant = Instant(epochSecond + seconds, nano)
    operator fun plus(duration: Duration): Instant = ofEpochSecond(epochSecond + duration.seconds, nano.toLong() + duration.nano)
    fun minusSeconds(seconds: Long): Instant = plusSeconds(-seconds)
    fun isBefore(other: Instant): Boolean = this < other
    fun isAfter(other: Instant): Boolean = this > other
    override fun compareTo(other: Instant): Int = epochSecond.compareTo(other.epochSecond).let { if (it != 0) it else nano.compareTo(other.nano) }
    override fun equals(other: Any?): Boolean = other is Instant && epochSecond == other.epochSecond && nano == other.nano
    override fun hashCode(): Int = epochSecond.hashCode() * 31 + nano
    override fun toString(): String = LocalDateTime.ofEpochSecondUtc(epochSecond, nano).let { t -> if (t.second == 0 && nano == 0) "$t:00Z" else "${t}Z" }

    companion object {
        val EPOCH: Instant = Instant(0, 0)
        fun ofEpochMilli(epochMilli: Long): Instant = Instant(epochMilli.floorDiv(1000L), epochMilli.mod(1000L).toInt() * 1_000_000)
        fun ofEpochSecond(epochSecond: Long, nano: Long = 0): Instant = Instant(epochSecond + nano.floorDiv(NANOS), nano.mod(NANOS).toInt())
        fun now(): Instant = ofEpochMilli(nowEpochMillis())
    }
}

/** A place's clock. Its hours ahead of UTC on a given day come from the phone itself (see Platform.kt). */
open class ZoneId internal constructor(val id: String) {
    internal open fun offsetSeconds(epochSecond: Long): Int = zoneOffsetSeconds(id, epochSecond)
    override fun equals(other: Any?): Boolean = other is ZoneId && id == other.id
    override fun hashCode(): Int = id.hashCode()
    override fun toString(): String = id

    companion object {
        fun systemDefault(): ZoneId = ZoneId(systemZoneId())
        fun of(zoneId: String): ZoneId = when {
            zoneId == "Z" -> ZoneOffset.UTC
            zoneId.startsWith("+") || zoneId.startsWith("-") -> ZoneOffset.of(zoneId)
            else -> ZoneId(zoneId).also { it.offsetSeconds(0) }
        }
    }
}

class ZoneOffset private constructor(val totalSeconds: Int, id: String) : ZoneId(id) {
    override fun offsetSeconds(epochSecond: Long): Int = totalSeconds

    companion object {
        val UTC: ZoneOffset = ZoneOffset(0, "Z")
        fun ofTotalSeconds(seconds: Int): ZoneOffset {
            if (seconds == 0) return UTC
            val a = if (seconds < 0) -seconds else seconds
            return ZoneOffset(seconds, (if (seconds < 0) "-" else "+") + two(a / 3600) + ":" + two(a / 60 % 60) + (if (a % 60 == 0) "" else ":" + two(a % 60)))
        }
        fun ofHours(hours: Int): ZoneOffset = ofTotalSeconds(hours * 3600)
        fun of(id: String): ZoneOffset {
            if (id == "Z") return UTC
            val digits = id.drop(1).filter { it.isDigit() }.padEnd(4, '0')
            val seconds = digits.take(2).toInt() * 3600 + digits.substring(2, 4).toInt() * 60
            return ofTotalSeconds(if (id.startsWith("-")) -seconds else seconds)
        }
    }
}

class ZonedDateTime private constructor(private val local: LocalDateTime, val offset: ZoneOffset, val zone: ZoneId) : Temporal, Comparable<ZonedDateTime> {
    val year: Int get() = local.year
    val month: Month get() = local.month
    val monthValue: Int get() = local.monthValue
    val dayOfMonth: Int get() = local.dayOfMonth
    val dayOfWeek: DayOfWeek get() = local.dayOfWeek
    val hour: Int get() = local.hour
    val minute: Int get() = local.minute
    val second: Int get() = local.second
    val nano: Int get() = local.nano

    fun toLocalDate(): LocalDate = local.toLocalDate()
    fun toLocalTime(): LocalTime = local.toLocalTime()
    fun toLocalDateTime(): LocalDateTime = local
    fun toEpochSecond(): Long = local.epochSecondAsUtc() - offset.totalSeconds
    fun toInstant(): Instant = Instant.ofEpochSecond(toEpochSecond(), local.nano.toLong())
    fun withZoneSameInstant(zone: ZoneId): ZonedDateTime = ofInstant(toInstant(), zone)

    // Days and longer keep the clock time; hours and shorter are real time that passes (the two differ when the clocks change).
    fun plusDays(days: Long): ZonedDateTime = of(local.plusDays(days), zone)
    fun minusDays(days: Long): ZonedDateTime = plusDays(-days)
    fun plusWeeks(weeks: Long): ZonedDateTime = plusDays(weeks * 7)
    fun plusMonths(months: Long): ZonedDateTime = of(local.plusMonths(months), zone)
    fun minusMonths(months: Long): ZonedDateTime = plusMonths(-months)
    fun plusSeconds(seconds: Long): ZonedDateTime = ofInstant(toInstant().plusSeconds(seconds), zone)
    fun minusSeconds(seconds: Long): ZonedDateTime = plusSeconds(-seconds)
    fun plusMinutes(minutes: Long): ZonedDateTime = plusSeconds(minutes * 60)
    fun minusMinutes(minutes: Long): ZonedDateTime = plusSeconds(-minutes * 60)
    fun plusHours(hours: Long): ZonedDateTime = plusSeconds(hours * 3600)
    fun minusHours(hours: Long): ZonedDateTime = plusSeconds(-hours * 3600)
    operator fun plus(duration: Duration): ZonedDateTime = ofInstant(toInstant().plus(duration), zone)
    operator fun minus(duration: Duration): ZonedDateTime = plus(duration.negated())
    fun with(time: LocalTime): ZonedDateTime = of(local.with(time), zone)
    fun with(adjuster: TemporalAdjuster): ZonedDateTime = of(local.with(adjuster), zone)
    fun withHour(hour: Int): ZonedDateTime = of(local.withHour(hour), zone)
    fun withMinute(minute: Int): ZonedDateTime = of(local.withMinute(minute), zone)
    fun withSecond(second: Int): ZonedDateTime = of(local.withSecond(second), zone)
    fun withNano(nano: Int): ZonedDateTime = of(local.withNano(nano), zone)
    fun truncatedTo(unit: ChronoUnit): ZonedDateTime = of(local.truncatedTo(unit), zone)

    fun isBefore(other: ZonedDateTime): Boolean = toInstant() < other.toInstant()
    fun isAfter(other: ZonedDateTime): Boolean = toInstant() > other.toInstant()
    fun isEqual(other: ZonedDateTime): Boolean = toInstant() == other.toInstant()
    fun until(end: ZonedDateTime, unit: ChronoUnit): Long = unit.between(this, end)
    fun format(formatter: DateTimeFormatter): String = formatter.format(this)

    override fun compareTo(other: ZonedDateTime): Int = toInstant().compareTo(other.toInstant()).let { if (it != 0) it else local.compareTo(other.local) }
    override fun equals(other: Any?): Boolean = other is ZonedDateTime && local == other.local && offset == other.offset && zone == other.zone
    override fun hashCode(): Int = (local.hashCode() * 31 + offset.hashCode()) * 31 + zone.hashCode()
    override fun toString(): String = "$local${offset.id}" + if (zone is ZoneOffset) "" else "[${zone.id}]"

    companion object {
        /**
         * The moment the clocks of [zone] show [local]. When the clocks go back an hour happens twice: the first of the two is meant.
         * When they go forward an hour never happens: the time moves on by the hour skipped.
         */
        fun of(local: LocalDateTime, zone: ZoneId): ZonedDateTime {
            val asUtc = local.epochSecondAsUtc()
            val before = zone.offsetSeconds(asUtc - 86_400)
            val after = zone.offsetSeconds(asUtc + 86_400)
            val offset = when {
                zone.offsetSeconds(asUtc - before) == before -> before
                zone.offsetSeconds(asUtc - after) == after -> after
                else -> return ofInstant(Instant.ofEpochSecond(asUtc - before, local.nano.toLong()), zone)
            }
            return ZonedDateTime(local, ZoneOffset.ofTotalSeconds(offset), zone)
        }
        fun of(date: LocalDate, time: LocalTime, zone: ZoneId): ZonedDateTime = of(LocalDateTime.of(date, time), zone)
        fun of(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int, nano: Int, zone: ZoneId): ZonedDateTime =
            of(LocalDateTime.of(LocalDate.of(year, month, day), LocalTime.of(hour, minute, second, nano)), zone)
        fun ofInstant(instant: Instant, zone: ZoneId): ZonedDateTime {
            val offset = zone.offsetSeconds(instant.epochSecond)
            return ZonedDateTime(LocalDateTime.ofEpochSecondUtc(instant.epochSecond + offset, instant.nano), ZoneOffset.ofTotalSeconds(offset), zone)
        }
        fun now(): ZonedDateTime = Instant.now().atZone(ZoneId.systemDefault())
        fun now(zone: ZoneId): ZonedDateTime = Instant.now().atZone(zone)
    }
}

class Duration private constructor(val seconds: Long, val nano: Int) : Comparable<Duration> {
    val isNegative: Boolean get() = seconds < 0
    val isZero: Boolean get() = seconds == 0L && nano == 0
    fun toMillis(): Long = if (seconds < 0) (seconds + 1) * 1000 + (nano - 1_000_000_000) / 1_000_000 else seconds * 1000 + nano / 1_000_000 // towards zero, as Java does
    fun toMinutes(): Long = seconds / 60
    fun toHours(): Long = seconds / 3600
    fun toDays(): Long = seconds / 86_400
    operator fun plus(other: Duration): Duration = ofSecondsAndNanos(seconds + other.seconds, nano.toLong() + other.nano)
    operator fun minus(other: Duration): Duration = ofSecondsAndNanos(seconds - other.seconds, nano.toLong() - other.nano)
    fun negated(): Duration = ofSecondsAndNanos(-seconds, -nano.toLong())
    fun plusMinutes(minutes: Long): Duration = ofSecondsAndNanos(seconds + minutes * 60, nano.toLong())
    fun minusDays(days: Long): Duration = ofSecondsAndNanos(seconds - days * 86_400, nano.toLong())
    fun minusHours(hours: Long): Duration = ofSecondsAndNanos(seconds - hours * 3600, nano.toLong())
    fun minusMinutes(minutes: Long): Duration = ofSecondsAndNanos(seconds - minutes * 60, nano.toLong())
    override fun compareTo(other: Duration): Int = seconds.compareTo(other.seconds).let { if (it != 0) it else nano.compareTo(other.nano) }
    override fun equals(other: Any?): Boolean = other is Duration && seconds == other.seconds && nano == other.nano
    override fun hashCode(): Int = seconds.hashCode() * 31 + nano

    companion object {
        val ZERO: Duration = Duration(0, 0)
        internal fun ofSecondsAndNanos(seconds: Long, nanos: Long): Duration = Duration(seconds + nanos.floorDiv(NANOS), nanos.mod(NANOS).toInt())
        fun ofSeconds(seconds: Long): Duration = Duration(seconds, 0)
        fun ofMinutes(minutes: Long): Duration = Duration(minutes * 60, 0)
        fun ofHours(hours: Long): Duration = Duration(hours * 3600, 0)
        fun ofDays(days: Long): Duration = Duration(days * 86_400, 0)
        fun ofMillis(millis: Long): Duration = Duration(millis.floorDiv(1000L), millis.mod(1000L).toInt() * 1_000_000)
        fun between(start: Temporal, end: Temporal): Duration = when {
            start is ZonedDateTime && end is ZonedDateTime -> between(start.toInstant(), end.toInstant())
            start is Instant && end is Instant -> ofSecondsAndNanos(end.epochSecond - start.epochSecond, end.nano.toLong() - start.nano)
            start is LocalDateTime && end is LocalDateTime -> ofSecondsAndNanos(end.epochSecondAsUtc() - start.epochSecondAsUtc(), end.nano.toLong() - start.nano)
            start is LocalTime && end is LocalTime -> ofSecondsAndNanos(0, end.toNanoOfDay() - start.toNanoOfDay())
            else -> throw DateTimeException("No duration between $start and $end")
        }
    }
}
