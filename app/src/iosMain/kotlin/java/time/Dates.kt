package java.time

import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.Temporal
import java.time.temporal.TemporalAdjuster
import java.util.Locale

// iPhones have no Java, so these are the parts of java.time the shared files use, written again in Kotlin with the same names and the same
// answers. app/src/desktopTest/kotlin/JavaTimeTest.kt runs this very code beside the real java.time and compares the two.

enum class DayOfWeek {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    val value: Int get() = ordinal + 1
    operator fun plus(days: Long): DayOfWeek = entries[(ordinal + days).mod(7L).toInt()]
    operator fun minus(days: Long): DayOfWeek = plus(-days)
    fun getDisplayName(style: TextStyle, locale: Locale): String = style.shorten(name)

    companion object {
        fun of(dayOfWeek: Int): DayOfWeek = entries[dayOfWeek - 1]
        fun from(date: LocalDate): DayOfWeek = date.dayOfWeek
    }
}

enum class Month {
    JANUARY, FEBRUARY, MARCH, APRIL, MAY, JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER, NOVEMBER, DECEMBER;

    val value: Int get() = ordinal + 1
    operator fun plus(months: Long): Month = entries[(ordinal + months).mod(12L).toInt()]
    operator fun minus(months: Long): Month = plus(-months)
    fun length(leapYear: Boolean): Int = when (this) {
        FEBRUARY -> if (leapYear) 29 else 28
        APRIL, JUNE, SEPTEMBER, NOVEMBER -> 30
        else -> 31
    }
    fun getDisplayName(style: TextStyle, locale: Locale): String = style.shorten(name)

    companion object {
        fun of(month: Int): Month = entries[month - 1]
        fun from(date: LocalDate): Month = date.month
    }
}

private fun leap(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

class DateTimeException(message: String) : RuntimeException(message)

class LocalDate private constructor(val year: Int, val monthValue: Int, val dayOfMonth: Int) : Temporal, Comparable<LocalDate> {
    val month: Month get() = Month.of(monthValue)
    val dayOfWeek: DayOfWeek get() = DayOfWeek.of((toEpochDay() + 3).mod(7L).toInt() + 1)
    val dayOfYear: Int get() = (toEpochDay() - of(year, 1, 1).toEpochDay()).toInt() + 1
    val isLeapYear: Boolean get() = leap(year)

    fun lengthOfMonth(): Int = month.length(leap(year))
    fun lengthOfYear(): Int = if (leap(year)) 366 else 365

    /** Days since 1 January 1970: the count works in years that start in March, so a leap day is always the last day of one. */
    fun toEpochDay(): Long {
        val y = if (monthValue <= 2) year - 1L else year.toLong()
        val era = y.floorDiv(400L)
        val yearOfEra = y - era * 400
        val dayOfYear = (153 * (monthValue + (if (monthValue > 2) -3 else 9)) + 2) / 5 + dayOfMonth - 1
        return era * 146_097 + yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear - 719_468
    }

    fun plusDays(days: Long): LocalDate = if (days == 0L) this else ofEpochDay(toEpochDay() + days)
    fun minusDays(days: Long): LocalDate = plusDays(-days)
    fun plusWeeks(weeks: Long): LocalDate = plusDays(weeks * 7)
    fun minusWeeks(weeks: Long): LocalDate = plusDays(-weeks * 7)
    fun plusMonths(months: Long): LocalDate {
        if (months == 0L) return this
        val count = year * 12L + (monthValue - 1) + months
        return clamped(count.floorDiv(12L).toInt(), count.mod(12L).toInt() + 1, dayOfMonth)
    }
    fun minusMonths(months: Long): LocalDate = plusMonths(-months)
    fun plusYears(years: Long): LocalDate = clamped((year + years).toInt(), monthValue, dayOfMonth)
    fun minusYears(years: Long): LocalDate = plusYears(-years)
    fun plus(amount: Long, unit: ChronoUnit): LocalDate = when (unit) {
        ChronoUnit.DAYS -> plusDays(amount)
        ChronoUnit.WEEKS -> plusWeeks(amount)
        ChronoUnit.MONTHS -> plusMonths(amount)
        ChronoUnit.YEARS -> plusYears(amount)
        else -> throw DateTimeException("A date has no $unit")
    }
    fun minus(amount: Long, unit: ChronoUnit): LocalDate = plus(-amount, unit)

    fun withDayOfMonth(day: Int): LocalDate = of(year, monthValue, day)
    fun withMonth(month: Int): LocalDate = clamped(year, month, dayOfMonth)
    fun withYear(year: Int): LocalDate = clamped(year, monthValue, dayOfMonth)
    fun with(adjuster: TemporalAdjuster): LocalDate = adjuster.adjust(this)

    fun atTime(hour: Int, minute: Int): LocalDateTime = LocalDateTime.of(this, LocalTime.of(hour, minute))
    fun atTime(time: LocalTime): LocalDateTime = LocalDateTime.of(this, time)
    fun atStartOfDay(): LocalDateTime = LocalDateTime.of(this, LocalTime.MIDNIGHT)
    fun atStartOfDay(zone: ZoneId): ZonedDateTime = atStartOfDay().atZone(zone)

    fun isBefore(other: LocalDate): Boolean = this < other
    fun isAfter(other: LocalDate): Boolean = this > other
    fun isEqual(other: LocalDate): Boolean = this == other
    fun until(end: LocalDate, unit: ChronoUnit): Long = unit.between(this, end)
    fun format(formatter: DateTimeFormatter): String = formatter.format(this)

    /** Whole months from this day to [end] (negative when it is earlier). */
    internal fun monthsUntil(end: LocalDate): Long {
        fun packed(d: LocalDate) = (d.year * 12L + d.monthValue - 1) * 32 + d.dayOfMonth
        return (packed(end) - packed(this)) / 32
    }

    override fun compareTo(other: LocalDate): Int = compareValuesBy(this, other, { it.year }, { it.monthValue }, { it.dayOfMonth })
    override fun equals(other: Any?): Boolean = other is LocalDate && year == other.year && monthValue == other.monthValue && dayOfMonth == other.dayOfMonth
    override fun hashCode(): Int = (year * 13 + monthValue) * 37 + dayOfMonth
    override fun toString(): String = "${year.toString().padStart(4, '0')}-${two(monthValue)}-${two(dayOfMonth)}"

    companion object {
        private fun clamped(year: Int, month: Int, day: Int) = LocalDate(year, month, day.coerceAtMost(Month.of(month).length(leap(year))))

        fun of(year: Int, month: Int, dayOfMonth: Int): LocalDate {
            if (month !in 1..12 || dayOfMonth < 1 || dayOfMonth > Month.of(month).length(leap(year))) throw DateTimeException("No such day: $year-$month-$dayOfMonth")
            return LocalDate(year, month, dayOfMonth)
        }
        fun of(year: Int, month: Month, dayOfMonth: Int): LocalDate = of(year, month.value, dayOfMonth)
        fun ofYearDay(year: Int, dayOfYear: Int): LocalDate = of(year, 1, 1).plusDays(dayOfYear - 1L)

        fun ofEpochDay(epochDay: Long): LocalDate {
            if (epochDay !in -365_243_219_162L..365_241_780_471L) throw DateTimeException("No such day: $epochDay")
            val z = epochDay + 719_468
            val era = z.floorDiv(146_097L)
            val dayOfEra = z - era * 146_097
            val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
            val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
            val shifted = (5 * dayOfYear + 2) / 153
            val day = (dayOfYear - (153 * shifted + 2) / 5 + 1).toInt()
            val month = (if (shifted < 10) shifted + 3 else shifted - 9).toInt()
            return LocalDate((yearOfEra + era * 400).toInt() + (if (month <= 2) 1 else 0), month, day)
        }

        fun now(): LocalDate = LocalDateTime.now().toLocalDate()
        fun now(zone: ZoneId): LocalDate = ZonedDateTime.now(zone).toLocalDate()
        fun from(temporal: Temporal): LocalDate = temporal.datePart() ?: throw DateTimeException("No date in $temporal")
        fun parse(text: CharSequence): LocalDate = parse(text, DateTimeFormatter.ISO_LOCAL_DATE)
        fun parse(text: CharSequence, formatter: DateTimeFormatter): LocalDate = formatter.parseDate(text.toString())

        val MIN: LocalDate = LocalDate(-999_999_999, 1, 1)
        val MAX: LocalDate = LocalDate(999_999_999, 12, 31)
    }
}

class YearMonth private constructor(val year: Int, val monthValue: Int) : Temporal, Comparable<YearMonth> {
    val month: Month get() = Month.of(monthValue)
    val isLeapYear: Boolean get() = leap(year)
    fun lengthOfMonth(): Int = month.length(leap(year))
    fun lengthOfYear(): Int = if (leap(year)) 366 else 365
    fun atDay(dayOfMonth: Int): LocalDate = LocalDate.of(year, monthValue, dayOfMonth)
    fun atEndOfMonth(): LocalDate = LocalDate.of(year, monthValue, lengthOfMonth())
    internal val index: Long get() = year * 12L + monthValue - 1
    fun plusMonths(months: Long): YearMonth = (index + months).let { YearMonth(it.floorDiv(12L).toInt(), it.mod(12L).toInt() + 1) }
    fun minusMonths(months: Long): YearMonth = plusMonths(-months)
    fun plusYears(years: Long): YearMonth = plusMonths(years * 12)
    fun minusYears(years: Long): YearMonth = plusMonths(-years * 12)
    fun isBefore(other: YearMonth): Boolean = this < other
    fun isAfter(other: YearMonth): Boolean = this > other
    fun until(end: YearMonth, unit: ChronoUnit): Long = unit.between(this, end)
    fun format(formatter: DateTimeFormatter): String = formatter.format(this)

    override fun compareTo(other: YearMonth): Int = index.compareTo(other.index)
    override fun equals(other: Any?): Boolean = other is YearMonth && index == other.index
    override fun hashCode(): Int = index.hashCode()
    override fun toString(): String = "${year.toString().padStart(4, '0')}-${two(monthValue)}"

    companion object {
        fun of(year: Int, month: Int): YearMonth {
            if (month !in 1..12) throw DateTimeException("No such month: $month")
            return YearMonth(year, month)
        }
        fun of(year: Int, month: Month): YearMonth = YearMonth(year, month.value)
        fun now(): YearMonth = from(LocalDate.now())
        fun from(temporal: Temporal): YearMonth = temporal as? YearMonth ?: LocalDate.from(temporal).let { YearMonth(it.year, it.monthValue) }
        fun parse(text: CharSequence): YearMonth = LocalDate.parse("$text-01").let { YearMonth(it.year, it.monthValue) }
    }
}

internal fun two(n: Int): String = n.toString().padStart(2, '0')
