package kotlin

object Thread {
    fun sleep(millis: Long) { platform.posix.usleep((millis * 1000).toUInt()) }
}
