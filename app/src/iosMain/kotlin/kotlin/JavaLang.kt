@file:Suppress("PackageDirectoryMismatch")

package kotlin

import java.util.Locale
import kotlin.math.floor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import platform.Foundation.NSDate
import platform.Foundation.NSRecursiveLock
import platform.Foundation.timeIntervalSince1970

// Names every Kotlin file can use on Android without importing them. They live in Kotlin's own package here so the shared files can stay as
// they are (the build passes -Xallow-kotlin-package for this).

object System {
    fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

    /** Only the desktop tests set these (to hold moving things still for a picture). */
    fun getProperty(name: String): String? = null
}

object Math {
    fun round(value: Double): Long = floor(value + 0.5).toLong()
    fun round(value: Float): Int = floor(value + 0.5f).toInt()
    fun rint(value: Double): Double = kotlin.math.round(value)
    fun abs(value: Int): Int = kotlin.math.abs(value)
    fun max(a: Int, b: Int): Int = maxOf(a, b)
    fun min(a: Int, b: Int): Int = minOf(a, b)
    fun floorDiv(a: Int, b: Int): Int = a.floorDiv(b)
    fun floorDiv(a: Long, b: Long): Long = a.floorDiv(b)
    fun floorMod(a: Int, b: Int): Int = a.mod(b)
}

object Character {
    fun charCount(codePoint: Int): Int = if (codePoint >= 0x10000) 2 else 1
}

/** The whole character at [index], also when it takes two places (most emoji do). */
fun String.codePointAt(index: Int): Int {
    val high = this[index]
    if (high.isHighSurrogate() && index + 1 < length && this[index + 1].isLowSurrogate()) {
        return ((high.code - 0xD800) shl 10) + (this[index + 1].code - 0xDC00) + 0x10000
    }
    return high.code
}

typealias Volatile = kotlin.concurrent.Volatile

/** The app changes its records on the main thread only, so here the word is a reminder. */
@Target(AnnotationTarget.FUNCTION)
annotation class Synchronized

private val lock = NSRecursiveLock()

fun <T> synchronized(on: Any, block: () -> T): T {
    lock.lock()
    try { return block() } finally { lock.unlock() }
}

val Dispatchers.IO: CoroutineDispatcher get() = Dispatchers.Default

fun String.lowercase(locale: Locale): String = lowercase()
fun String.uppercase(locale: Locale): String = uppercase()
fun Char.lowercase(locale: Locale): String = lowercase()
fun Char.uppercase(locale: Locale): String = uppercase()
fun Char.titlecase(locale: Locale): String = titlecase()

fun String.format(vararg args: Any?): String = formatted(this, args)
fun String.format(locale: Locale?, vararg args: Any?): String = formatted(this, args)
fun String.Companion.format(format: String, vararg args: Any?): String = formatted(format, args)
fun String.Companion.format(locale: Locale?, format: String, vararg args: Any?): String = formatted(format, args)

fun <K, V> MutableMap<K, V>.putIfAbsent(key: K, value: V): V? = this[key] ?: run { this[key] = value; null }

private fun formatted(format: String, args: Array<out Any?>): String = me.formatLikeJava(format, args)
