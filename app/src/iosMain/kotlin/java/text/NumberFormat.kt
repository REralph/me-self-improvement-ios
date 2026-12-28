package java.text

import java.util.Locale

/** Whole numbers with a comma between the thousands: 12,345. */
class NumberFormat private constructor() {
    fun format(number: Long): String {
        val digits = number.toString().removePrefix("-")
        return (if (number < 0) "-" else "") + digits.reversed().chunked(3).joinToString(",").reversed()
    }
    fun format(number: Int): String = format(number.toLong())

    companion object {
        fun getIntegerInstance(): NumberFormat = NumberFormat()
        fun getIntegerInstance(locale: Locale): NumberFormat = NumberFormat()
    }
}
