package org.junit

// The Android app's tests are written for JUnit. On the iPhone these few names pass the work to Kotlin's own test library.

typealias Test = kotlin.test.Test
typealias Before = kotlin.test.BeforeTest
typealias After = kotlin.test.AfterTest

object Assert {
    fun assertEquals(expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual)
    fun assertEquals(message: String, expected: Any?, actual: Any?) = kotlin.test.assertEquals(expected, actual, message)
    fun assertEquals(expected: Double, actual: Double, delta: Double) = kotlin.test.assertEquals(expected, actual, delta)
    fun assertEquals(expected: Float, actual: Float, delta: Float) = kotlin.test.assertEquals(expected, actual, delta)
    fun assertEquals(message: String, expected: Double, actual: Double, delta: Double) = kotlin.test.assertEquals(expected, actual, delta, message)
    fun assertEquals(message: String, expected: Float, actual: Float, delta: Float) = kotlin.test.assertEquals(expected, actual, delta, message)
    fun assertNotEquals(unexpected: Any?, actual: Any?) = kotlin.test.assertNotEquals(unexpected, actual)
    fun assertTrue(condition: Boolean) = kotlin.test.assertTrue(condition)
    fun assertTrue(message: String, condition: Boolean) = kotlin.test.assertTrue(condition, message)
    fun assertFalse(condition: Boolean) = kotlin.test.assertFalse(condition)
    fun assertFalse(message: String, condition: Boolean) = kotlin.test.assertFalse(condition, message)
    fun assertNull(value: Any?) = kotlin.test.assertNull(value)
    fun assertNull(message: String, value: Any?) = kotlin.test.assertNull(value, message)
    fun assertNotNull(value: Any?) { kotlin.test.assertNotNull(value) }
    fun assertNotNull(message: String, value: Any?) { kotlin.test.assertNotNull(value, message) }
    fun assertSame(expected: Any?, actual: Any?) = kotlin.test.assertSame(expected, actual)
    fun assertArrayEquals(expected: ByteArray, actual: ByteArray) = kotlin.test.assertContentEquals(expected, actual)
    fun fail(message: String): Nothing = kotlin.test.fail(message)
}
