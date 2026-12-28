package java.time

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneWithName

// What only the phone can tell: the time now, and how far ahead of UTC a place's clocks are on a given day.

internal fun nowEpochMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

internal fun systemZoneId(): String = NSTimeZone.localTimeZone.name

internal fun zoneOffsetSeconds(zoneId: String, epochSecond: Long): Int {
    val zone = NSTimeZone.timeZoneWithName(zoneId) ?: throw DateTimeException("No such time zone: $zoneId")
    return zone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(epochSecond.toDouble())).toInt()
}
