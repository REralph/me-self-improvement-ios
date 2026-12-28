package copied.time

// What src/iosMain/kotlin/java/time/Platform.kt asks the iPhone for, asked of Java here.

internal fun nowEpochMillis(): Long = java.lang.System.currentTimeMillis()
internal fun systemZoneId(): String = java.time.ZoneId.systemDefault().id
internal fun zoneOffsetSeconds(zoneId: String, epochSecond: Long): Int =
    java.time.ZoneId.of(zoneId).rules.getOffset(java.time.Instant.ofEpochSecond(epochSecond)).totalSeconds
