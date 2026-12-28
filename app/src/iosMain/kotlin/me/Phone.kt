@file:OptIn(ExperimentalForeignApi::class)

package me

import androidx.compose.ui.window.ComposeUIViewController
import com.example.a2.data.CalendarInformationSettingsRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter

/** The app's own folder, which the Files app shows as On My iPhone › ME. */
object Files {
    private var folder = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String

    fun read(name: String): String? = NSString.stringWithContentsOfFile("$folder/$name", NSUTF8StringEncoding, null)

    @Suppress("CAST_NEVER_SUCCEEDS")
    fun write(name: String, text: String): Boolean = (text as NSString).writeToFile("$folder/$name", atomically = true, encoding = NSUTF8StringEncoding, error = null)

    /** From now on reads and writes in an empty folder of its own, away from the real records (see [Sample]). */
    fun useSampleFolder() {
        folder = NSTemporaryDirectory() + "sample"
        NSFileManager.defaultManager.removeItemAtPath(folder, error = null)
        NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    }
}

object Clipboard {
    fun read(): String? = UIPasteboard.generalPasteboard.string
    fun write(text: String): Boolean {
        UIPasteboard.generalPasteboard.string = text
        return true
    }
}

/** Reminders, given to the phone to show at their time. It asks for permission when the first one is set. */
object Notifications {
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    fun schedule(id: String, title: String, body: String, inSeconds: Long) {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { allowed, _ ->
            if (!allowed) return@requestAuthorizationWithOptions
            val content = UNMutableNotificationContent().apply {
                setTitle(title)
                setBody(body)
                setSound(UNNotificationSound.defaultSound)
            }
            val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(inSeconds.toDouble(), repeats = false)
            center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(id, content, trigger), withCompletionHandler = null)
        }
    }

    fun cancel(id: String) = center.removePendingNotificationRequestsWithIdentifiers(listOf(id))
}

/** The whole app, as the Swift side shows it. Started with `--sample` it shows made-up records, for the pictures; `--dreams` or `--life` opens on that tab, `--vitality` on the score. */
fun MainViewController(): UIViewController {
    val words = NSProcessInfo.processInfo.arguments.map { it.toString() }
    if ("--sample" in words) {
        Files.useSampleFolder()
        runBlocking { Sample.fill(MeApplication) }
        if ("--schedulers" in words) CalendarInformationSettingsRepository.getInstance(MeApplication).update { it.copy(upcomingExpanded = false, supplementsExpanded = true) }
    }
    val start = Tab.entries.firstOrNull { "--${it.name.lowercase()}" in words } ?: Tab.CALENDAR
    return ComposeUIViewController { MeApp(start, vitality = "--vitality" in words) }
}
