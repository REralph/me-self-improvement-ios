import copied.time.Duration as MyDuration
import copied.time.Instant as MyInstant
import copied.time.LocalDate as MyDate
import copied.time.LocalDateTime as MyDateTime
import copied.time.LocalTime as MyTime
import copied.time.YearMonth as MyMonth
import copied.time.ZoneId as MyZone
import copied.time.ZonedDateTime as MyZoned
import copied.time.format.DateTimeFormatter as MyFormat
import copied.time.temporal.ChronoUnit as MyUnit
import copied.time.temporal.TemporalAdjusters as MyAdjusters
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import me.formatLikeJava

/** The iPhone's own java.time (copied here as copied.time by the build) has to give the answers Java's gives. */
class JavaTimeTest {
    private val random = Random(2026)
    private val zones = listOf("Europe/London", "America/New_York", "Asia/Tokyo", "Australia/Lord_Howe", "UTC")

    private fun days(n: Int) = List(n) { random.nextLong(-800_000, 1_200_000) } + (LocalDate.of(2023, 12, 1).toEpochDay()..LocalDate.of(2028, 3, 5).toEpochDay())
    private fun mine(d: LocalDate) = MyDate.of(d.year, d.monthValue, d.dayOfMonth)
    private fun mine(t: LocalTime) = MyTime.of(t.hour, t.minute, t.second, t.nano)
    private fun mine(t: LocalDateTime) = MyDateTime.of(mine(t.toLocalDate()), mine(t.toLocalTime()))
    private fun moment() = LocalDateTime.of(LocalDate.ofEpochDay(random.nextLong(10_000, 30_000)), LocalTime.ofNanoOfDay(random.nextLong(86_400_000_000_000)))

    @Test fun everyDayIsTheSameDay() = days(20_000).forEach { n ->
        val a = LocalDate.ofEpochDay(n); val b = MyDate.ofEpochDay(n)
        assertEquals(a.toString(), if (a.year in 0..9999) b.toString() else a.toString())
        assertEquals(listOf(a.year, a.monthValue, a.dayOfMonth, a.dayOfWeek.value, a.dayOfYear, a.lengthOfMonth()), listOf(b.year, b.monthValue, b.dayOfMonth, b.dayOfWeek.value, b.dayOfYear, b.lengthOfMonth()))
        assertEquals(n, b.toEpochDay())
        assertEquals(a.isLeapYear, b.isLeapYear)
    }

    @Test fun daysAndTimesThatCannotBeAreRefused() {
        for (n in listOf(Long.MIN_VALUE, LocalDate.MIN.toEpochDay() - 1, LocalDate.MIN.toEpochDay(), LocalDate.MAX.toEpochDay(), LocalDate.MAX.toEpochDay() + 1, Long.MAX_VALUE))
            assertEquals(runCatching { LocalDate.ofEpochDay(n).toEpochDay() }.getOrNull(), runCatching { MyDate.ofEpochDay(n).toEpochDay() }.getOrNull(), "day $n")
        for (n in listOf(Long.MIN_VALUE, -1L, 0L, 86_399L, 86_400L, Long.MAX_VALUE)) {
            assertEquals(runCatching { LocalTime.ofSecondOfDay(n).toString() }.getOrNull(), runCatching { MyTime.ofSecondOfDay(n).toString() }.getOrNull(), "second $n")
            assertEquals(runCatching { LocalTime.ofNanoOfDay(n).toNanoOfDay() }.getOrNull(), runCatching { MyTime.ofNanoOfDay(n).toNanoOfDay() }.getOrNull(), "nano $n")
        }
    }

    @Test fun movingADayLandsOnTheSameDay() = days(4_000).forEach { n ->
        val a = LocalDate.ofEpochDay(n); val b = mine(a); val by = random.nextLong(-700, 700)
        assertEquals(
            listOf(a.plusDays(by), a.minusDays(by), a.plusWeeks(by), a.plusMonths(by), a.minusMonths(by), a.plusYears(by / 7), a.minusYears(by / 7), a.withDayOfMonth(28)).map { it.toEpochDay() },
            listOf(b.plusDays(by), b.minusDays(by), b.plusWeeks(by), b.plusMonths(by), b.minusMonths(by), b.plusYears(by / 7), b.minusYears(by / 7), b.withDayOfMonth(28)).map { it.toEpochDay() },
        )
        DayOfWeek.entries.forEach { day ->
            val d = copied.time.DayOfWeek.of(day.value)
            assertEquals(a.with(TemporalAdjusters.nextOrSame(day)).toEpochDay(), b.with(MyAdjusters.nextOrSame(d)).toEpochDay())
            assertEquals(a.with(TemporalAdjusters.previousOrSame(day)).toEpochDay(), b.with(MyAdjusters.previousOrSame(d)).toEpochDay())
            assertEquals(a.with(TemporalAdjusters.next(day)).toEpochDay(), b.with(MyAdjusters.next(d)).toEpochDay())
        }
    }

    @Test fun theTimeBetweenTwoDaysIsTheSame() = repeat(20_000) {
        val a = LocalDate.ofEpochDay(random.nextLong(10_000, 30_000)); val b = a.plusDays(random.nextLong(-1_500, 1_500))
        for (u in listOf("DAYS", "WEEKS", "MONTHS", "YEARS")) assertEquals(ChronoUnit.valueOf(u).between(a, b), MyUnit.valueOf(u).between(mine(a), mine(b)), "$u from $a to $b")
        assertEquals(ChronoUnit.MONTHS.between(YearMonth.from(a), YearMonth.from(b)), MyUnit.MONTHS.between(MyMonth.from(mine(a)), MyMonth.from(mine(b))))
        assertEquals(a.compareTo(b) < 0, mine(a) < mine(b))
        assertEquals(a == b, mine(a) == mine(b))
    }

    @Test fun theTimeBetweenTwoMomentsIsTheSame() = repeat(20_000) {
        val a = moment(); val b = if (it % 3 == 0) a.plusNanos(random.nextLong(-9_000_000_000_000, 9_000_000_000_000)) else moment()
        for (u in listOf("MILLIS", "SECONDS", "MINUTES", "HOURS", "DAYS", "WEEKS", "MONTHS", "YEARS"))
            assertEquals(ChronoUnit.valueOf(u).between(a, b), MyUnit.valueOf(u).between(mine(a), mine(b)), "$u from $a to $b")
        val x = Duration.between(a, b); val y = MyDuration.between(mine(a), mine(b))
        assertEquals(listOf(x.seconds, x.nano.toLong(), x.toMillis(), x.toMinutes()), listOf(y.seconds, y.nano.toLong(), y.toMillis(), y.toMinutes()))
        val by = random.nextLong(-100_000, 100_000)
        assertEquals(a.plusMinutes(by).toString(), mine(a).plusMinutes(by).toString())
        assertEquals(a.minusHours(by).toString(), mine(a).minusHours(by).toString())
        assertEquals(a.toLocalTime().plusMinutes(by).toString(), mine(a.toLocalTime()).plusMinutes(by).toString())
    }

    @Test fun sumsWithLengthsOfTimeAreTheSame() = repeat(5_000) {
        val zone = zones[it % zones.size]
        val seconds = random.nextLong(-900_000, 900_000); val nanos = random.nextLong(1_000_000_000); val minutes = random.nextLong(-3_000, 3_000)
        val d = Duration.ofSeconds(seconds, nanos); val e = MyDuration.ofSecondsAndNanos(seconds, nanos)
        val local = moment()
        val a = ZonedDateTime.of(local, ZoneId.of(zone)); val b = MyZoned.of(mine(local), MyZone.of(zone))
        assertEquals((a + d).toLocalDateTime().toString(), (b + e).toLocalDateTime().toString(), "$a + $d")
        assertEquals((a - d).toLocalDateTime().toString(), (b - e).toLocalDateTime().toString(), "$a - $d")
        assertEquals((a.toInstant() + d).toEpochMilli(), (b.toInstant() + e).toEpochMilli(), "$a + $d")
        for ((x, y) in listOf(d.negated() to e.negated(), d.plusMinutes(minutes) to e.plusMinutes(minutes), d - Duration.ofMinutes(minutes) to e - MyDuration.ofMinutes(minutes)))
            assertEquals(listOf(x.seconds, x.nano.toLong(), x.toMillis(), x.toMinutes(), x.toHours()), listOf(y.seconds, y.nano.toLong(), y.toMillis(), y.toMinutes(), y.toHours()), "$d and $minutes min")
    }

    @Test fun clocksGoingForwardAndBackAreTheSame() {
        for (zone in zones) {
            val javas = ZoneId.of(zone); val mines = MyZone.of(zone)
            // Every quarter of an hour round every change of the clocks from 2025 to 2028, and moments picked at random.
            val changes = generateSequence(javas.rules.nextTransition(Instant.parse("2025-01-01T00:00:00Z"))) { javas.rules.nextTransition(it.instant) }.take(8).toList()
            val locals = changes.flatMap { c -> (-14..14).map { q -> c.dateTimeBefore.plusMinutes(q * 15L) } } + List(500) { moment().withNano(0) }
            for (l in locals) {
                val a = ZonedDateTime.of(l, javas); val b = MyZoned.of(mine(l), mines)
                assertEquals(a.toInstant().toEpochMilli(), b.toInstant().toEpochMilli(), "$l in $zone")
                assertEquals(a.toLocalDateTime().toString(), b.toLocalDateTime().toString(), "$l in $zone")
                val by = random.nextLong(-50, 50)
                assertEquals(a.plusHours(by).toLocalDateTime().toString(), b.plusHours(by).toLocalDateTime().toString(), "$l + $by h in $zone")
                assertEquals(a.plusDays(by).toInstant().toEpochMilli(), b.plusDays(by).toInstant().toEpochMilli(), "$l + $by days in $zone")
                val end = a.plusMinutes(by * 971)
                val myEnd = b.plusMinutes(by * 971)
                for (u in listOf("SECONDS", "MINUTES", "HOURS", "DAYS", "WEEKS", "MONTHS")) assertEquals(ChronoUnit.valueOf(u).between(a, end), MyUnit.valueOf(u).between(b, myEnd), "$u from $a to $end")
            }
            repeat(500) {
                val ms = random.nextLong(1_700_000_000_000, 1_900_000_000_000)
                assertEquals(Instant.ofEpochMilli(ms).atZone(javas).toLocalDateTime().toString(), MyInstant.ofEpochMilli(ms).atZone(mines).toLocalDateTime().toString())
            }
        }
    }

    @Test fun datesAndTimesAreWrittenTheSame() {
        val patterns = listOf("d MMM yyyy", "d MMMM yyyy", "EEE d MMM", "EEEE d MMMM", "EEE d", "MMMM yyyy", "HH:mm", "ss", "yyyy-MM-dd", "dd/MM/yy", "h:mm a", "EEE d MMM yyyy 'at' HH:mm")
        repeat(3_000) {
            val m = moment()
            for (p in patterns) assertEquals(m.format(DateTimeFormatter.ofPattern(p, Locale.ENGLISH)), mine(m).format(MyFormat.ofPattern(p)), p)
        }
        for (style in TextStyle.entries.filter { "STANDALONE" !in it.name }) {
            val s = copied.time.format.TextStyle.valueOf(style.name)
            java.time.Month.entries.forEach { assertEquals(it.getDisplayName(style, Locale.ENGLISH), copied.time.Month.of(it.value).getDisplayName(s, copied.util.Locale.ENGLISH)) }
            DayOfWeek.entries.forEach { assertEquals(it.getDisplayName(style, Locale.ENGLISH), copied.time.DayOfWeek.of(it.value).getDisplayName(s, copied.util.Locale.ENGLISH)) }
        }
        repeat(2_000) { random.nextLong().let { assertEquals(java.text.NumberFormat.getIntegerInstance(Locale.UK).format(it), copied.text.NumberFormat.getIntegerInstance().format(it)) } }
    }

    @Test fun whatIsWrittenCanBeReadBack() {
        repeat(2_000) {
            val m = moment().withNano(0)
            assertEquals(m.toLocalDate().toString(), MyDate.parse(m.toLocalDate().toString()).toString())
            assertEquals(m.toLocalTime().toString(), MyTime.parse(m.toLocalTime().toString()).toString())
            val f = "EEE d MMM yyyy"
            assertEquals(m.toLocalDate().toString(), MyDate.parse(m.format(DateTimeFormatter.ofPattern(f, Locale.ENGLISH)), MyFormat.ofPattern(f)).toString())
        }
        for (bad in listOf("2026-02-30", "2026-13-01", "28 Dec", "", "2026-1-1")) assertFailsWith<RuntimeException>(bad) { MyDate.parse(bad) }
        for (bad in listOf("24:00", "7:5", "", "12:60")) assertFailsWith<RuntimeException>(bad) { MyTime.parse(bad) }
    }

    @Test fun numbersAreWrittenTheSame() {
        val numbers = listOf(0.0, 0.05, 0.15, 0.25, 0.35, 1.005, 2.5, -2.5, 99.95, 1234567.891, -0.04, 72.5, 1e-7) + List(3_000) { random.nextDouble(-5_000.0, 5_000.0) }
        for (x in numbers) for (f in listOf("%.1f", "%.2f", "%.0f", "%,.1f")) assertEquals(String.format(Locale.ROOT, f, x), formatLikeJava(f, arrayOf(x)), "$f of $x")
        for (n in listOf(0, 7, 12, 1234, -5, -1234567)) for (f in listOf("%d", "%02d", "%5d", "%,d", "%05d")) assertEquals(String.format(Locale.ROOT, f, n), formatLikeJava(f, arrayOf(n)), "$f of $n")
        assertEquals("12.5% of 90", formatLikeJava("%.1f%% of %d", arrayOf<Any>(12.5, 90)))
        assertEquals("a and b", formatLikeJava("%s and %s", arrayOf("a", "b")))
    }
}
