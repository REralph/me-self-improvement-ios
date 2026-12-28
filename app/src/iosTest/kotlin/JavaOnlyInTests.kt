@file:Suppress("PackageDirectoryMismatch")

package java.util

/** Java's own number generator, step for step: a few of the shared tests take their made-up days from it. */
class Random(start: Long) {
    private var seed = (start xor 0x5DEECE66DL) and ((1L shl 48) - 1)

    private fun next(bits: Int): Int {
        seed = (seed * 0x5DEECE66DL + 0xBL) and ((1L shl 48) - 1)
        return (seed ushr (48 - bits)).toInt()
    }

    fun nextInt(bound: Int): Int {
        var bits = next(31)
        if (bound and -bound == bound) return ((bound * bits.toLong()) shr 31).toInt()
        var value = bits % bound
        while (bits - value + (bound - 1) < 0) {
            bits = next(31)
            value = bits % bound
        }
        return value
    }

    fun nextBoolean(): Boolean = next(1) != 0
    fun nextDouble(): Double = ((next(26).toLong() shl 27) + next(27)) * (1.0 / (1L shl 53))
}
