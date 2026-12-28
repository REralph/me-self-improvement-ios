package java.time.format

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.Temporal
import java.util.Locale

enum class TextStyle {
    FULL, SHORT, NARROW;

    /** The English name of a day or month constant ("MONDAY") in this style. */
    internal fun shorten(constant: String): String {
        val full = constant.lowercase().replaceFirstChar { it.uppercase() }
        return when (this) {
            FULL -> full
            SHORT -> full.take(3)
            NARROW -> full.take(1)
        }
    }
}

class DateTimeParseException(message: String) : RuntimeException(message)

/** The letters the app's patterns use: y, M, d, E, H, h, m, s and a, with 'text in quotes' as it is. Names of days and months are in English. */
class DateTimeFormatter private constructor(private val pattern: String) {
    private class Part(val letter: Char?, val count: Int, val text: String)

    private val parts: List<Part> = buildList {
        var i = 0
        while (i < pattern.length) {
            val c = pattern[i]
            if (c == '\'') {
                val end = pattern.indexOf('\'', i + 1)
                require(end >= 0) { "The quote in $pattern is not closed" }
                add(Part(null, 0, if (end == i + 1) "'" else pattern.substring(i + 1, end)))
                i = end + 1
            } else if (c.isLetter()) {
                var n = 1
                while (i + n < pattern.length && pattern[i + n] == c) n++
                require(c in "yuMLdEHhmsa") { "The letter $c of $pattern is not supported" }
                add(Part(c, n, ""))
                i += n
            } else {
                add(Part(null, 0, c.toString()))
                i++
            }
        }
    }

    fun format(temporal: Temporal): String = parts.joinToString("") { part ->
        when (part.letter) {
            null -> part.text
            'y', 'u' -> yearMonth(temporal).year.let { if (part.count == 2) padded(it % 100, 2) else padded(it, part.count) }
            'M', 'L' -> yearMonth(temporal).month.let { if (part.count <= 2) padded(it.value, part.count) else style(part).shorten(it.name) }
            'd' -> padded(date(temporal).dayOfMonth, part.count)
            'E' -> style(part).shorten(date(temporal).dayOfWeek.name)
            'H' -> padded(time(temporal).hour, part.count)
            'h' -> padded((time(temporal).hour + 11) % 12 + 1, part.count)
            'm' -> padded(time(temporal).minute, part.count)
            's' -> padded(time(temporal).second, part.count)
            else -> if (time(temporal).hour < 12) "AM" else "PM"
        }
    }

    private fun style(part: Part) = when (part.count) { 4 -> TextStyle.FULL; 5 -> TextStyle.NARROW; else -> TextStyle.SHORT }
    private fun padded(n: Int, width: Int) = n.toString().padStart(width, '0')
    private fun yearMonth(t: Temporal): YearMonth = t as? YearMonth ?: YearMonth.from(date(t))
    private fun date(t: Temporal): LocalDate = t.datePart() ?: throw DateTimeException("$pattern needs a date, not $t")
    private fun time(t: Temporal): LocalTime = t.timePart() ?: throw DateTimeException("$pattern needs a time, not $t")

    /** Reads [text] letter by letter along the pattern into its numbers (the names of days are only skipped). */
    private fun read(text: String): Map<Char, Int> {
        val found = mutableMapOf<Char, Int>()
        var at = 0
        fun wrong(): Nothing = throw DateTimeParseException("'$text' does not read as $pattern")
        for (part in parts) {
            when (val letter = part.letter) {
                null -> if (text.startsWith(part.text, at)) at += part.text.length else wrong()
                'E' -> { val word = text.drop(at).takeWhile { it.isLetter() }; if (word.isEmpty()) wrong(); at += word.length }
                'a' -> { val half = text.drop(at).take(2).uppercase(); if (half != "AM" && half != "PM") wrong(); found['a'] = if (half == "PM") 1 else 0; at += 2 }
                else -> {
                    if ((letter == 'M' || letter == 'L') && part.count > 2) {
                        val word = text.drop(at).takeWhile { it.isLetter() }
                        val month = java.time.Month.entries.firstOrNull { style(part).shorten(it.name).equals(word, ignoreCase = false) } ?: wrong()
                        found['M'] = month.value
                        at += word.length
                    } else {
                        val most = if (letter == 'y' || letter == 'u') (if (part.count == 2) 2 else 9) else 2
                        val digits = text.drop(at).takeWhile { it.isDigit() }.take(most)
                        if (digits.length < part.count.coerceAtMost(most)) wrong()
                        val n = digits.toInt()
                        found[if (letter == 'L') 'M' else if (letter == 'u') 'y' else letter] = if (letter == 'y' && part.count == 2) 2000 + n else n
                        at += digits.length
                    }
                }
            }
        }
        if (at != text.length) wrong()
        return found
    }

    internal fun parseDate(text: String): LocalDate {
        val f = read(text)
        val (y, m, d) = listOf('y', 'M', 'd').map { f[it] ?: throw DateTimeParseException("'$text' has no full date") }
        return try { LocalDate.of(y, m, d) } catch (e: DateTimeException) { throw DateTimeParseException("'$text': ${e.message}") }
    }

    internal fun parseTime(text: String): LocalTime {
        if (this === ISO_LOCAL_TIME) return parseIsoTime(text)
        val f = read(text)
        val hour = f['H'] ?: f['h']?.let { it % 12 + 12 * (f['a'] ?: 0) } ?: throw DateTimeParseException("'$text' has no hour")
        return try { LocalTime.of(hour, f['m'] ?: 0, f['s'] ?: 0) } catch (e: DateTimeException) { throw DateTimeParseException("'$text': ${e.message}") }
    }

    private fun parseIsoTime(text: String): LocalTime {
        val m = Regex("(\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d{1,9}))?)?").matchEntire(text) ?: throw DateTimeParseException("'$text' is not a time")
        val (h, min, s, f) = m.destructured
        return try { LocalTime.of(h.toInt(), min.toInt(), s.ifEmpty { "0" }.toInt(), f.padEnd(9, '0').toInt()) }
        catch (e: DateTimeException) { throw DateTimeParseException("'$text': ${e.message}") }
    }

    override fun toString(): String = pattern

    companion object {
        val ISO_LOCAL_DATE: DateTimeFormatter = DateTimeFormatter("yyyy-MM-dd")
        val ISO_LOCAL_TIME: DateTimeFormatter = DateTimeFormatter("HH:mm:ss")
        fun ofPattern(pattern: String): DateTimeFormatter = DateTimeFormatter(pattern)
        fun ofPattern(pattern: String, locale: Locale): DateTimeFormatter = DateTimeFormatter(pattern)
    }
}
