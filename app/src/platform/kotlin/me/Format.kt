package me

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

private val SPEC = Regex("%(0?)(,?)(\\d*)(?:\\.(\\d+))?([dfs%])")

/** Java's String.format for what the app uses: %d, %02d, %,d, %.1f, %s and %%. Decimals round half up, as Java does. */
internal fun formatLikeJava(format: String, args: Array<out Any?>): String {
    var next = 0
    return SPEC.replace(format) { m ->
        val (zero, comma, width, digits, kind) = m.destructured
        if (kind == "%") return@replace "%"
        val arg = args[next++]
        val text = when (kind) {
            "d" -> grouped((arg as Number).toLong(), comma.isNotEmpty())
            "f" -> decimal((arg as Number).toDouble(), digits.ifEmpty { "6" }.toInt(), comma.isNotEmpty())
            else -> arg.toString()
        }
        val wide = width.ifEmpty { "0" }.toInt()
        if (zero.isEmpty()) text.padStart(wide) else if (text.startsWith("-")) "-" + text.drop(1).padStart(wide - 1, '0') else text.padStart(wide, '0')
    }
}

private fun grouped(n: Long, commas: Boolean): String {
    if (!commas) return n.toString()
    val digits = n.toString().removePrefix("-")
    return (if (n < 0) "-" else "") + digits.reversed().chunked(3).joinToString(",").reversed()
}

private fun decimal(value: Double, places: Int, commas: Boolean): String {
    val scale = 10.0.pow(places)
    // The shortest way to write the number decides what a half is (0.15 is a half at one decimal), as in Java.
    val text = abs(value).toString()
    val exact = if ('E' in text || 'e' in text || places > 15) null else text.split('.').let { (whole, part) ->
        val kept = part.take(places).padEnd(places, '0')
        val up = part.getOrNull(places)?.let { it >= '5' } == true
        ((whole + kept).toLongOrNull())?.plus(if (up) 1 else 0)
    }
    val units = exact ?: floor(abs(value) * scale + 0.5).toLong()
    val whole = grouped(units / scale.toLong(), commas)
    val sign = if (value < 0) "-" else ""
    return if (places == 0) sign + whole else sign + whole + "." + (units % scale.toLong()).toString().padStart(places, '0')
}
