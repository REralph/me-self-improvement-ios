package me

import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.io.File

// The desktop build only runs the tests and draws the pictures; these take the phone's place there.

object Files {
    private var folder: File = File(System.getProperty("me.folder") ?: "build/me-data")
    fun read(name: String): String? = File(folder, name).takeIf { it.isFile }?.readText()
    fun write(name: String, text: String): Boolean {
        folder.mkdirs()
        return runCatching { File(folder, name).writeText(text) }.isSuccess
    }

    /** From now on reads and writes in an empty folder of its own. */
    fun useSampleFolder() {
        folder = File(System.getProperty("me.folder") ?: "build/me-data", "sample").also { it.deleteRecursively() }
    }
}

object Clipboard {
    fun read(): String? = runCatching { Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as String }.getOrNull()
    fun write(text: String): Boolean = runCatching { Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null) }.isSuccess
}

object Notifications {
    /** What has been asked for, by id: the title, the text and in how many seconds. */
    val waiting = mutableMapOf<String, Triple<String, String, Long>>()
    fun schedule(id: String, title: String, body: String, inSeconds: Long) { waiting[id] = Triple(title, body, inSeconds) }
    fun cancel(id: String) { waiting.remove(id) }
}
