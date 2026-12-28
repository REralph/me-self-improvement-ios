package android.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import me.Files

// Stand-ins for the few Android classes the shared files name. A "Context" here is only the way to the small settings files.

open class Context {
    val applicationContext: Context get() = this
    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = SharedPreferences.named(name)

    companion object {
        const val MODE_PRIVATE = 0
    }
}

/** One small settings file: `prefs-<name>.json` in the app's own folder. */
class SharedPreferences private constructor(private val file: String) {
    private var values: Map<String, JsonPrimitive> =
        Files.read(file)?.let { runCatching { (Json.parseToJsonElement(it) as JsonObject).mapValues { e -> e.value as JsonPrimitive } }.getOrNull() }.orEmpty()

    fun contains(key: String): Boolean = key in values
    fun getString(key: String, default: String?): String? = values[key]?.contentOrNull ?: default
    fun getBoolean(key: String, default: Boolean): Boolean = values[key]?.booleanOrNull ?: default
    fun getInt(key: String, default: Int): Int = values[key]?.intOrNull ?: default
    fun getLong(key: String, default: Long): Long = values[key]?.longOrNull ?: default
    fun edit(): Editor = Editor()

    inner class Editor {
        private val next = values.toMutableMap()
        fun putString(key: String, value: String?): Editor = apply { if (value == null) next.remove(key) else next[key] = JsonPrimitive(value) }
        fun putBoolean(key: String, value: Boolean): Editor = apply { next[key] = JsonPrimitive(value) }
        fun putInt(key: String, value: Int): Editor = apply { next[key] = JsonPrimitive(value) }
        fun putLong(key: String, value: Long): Editor = apply { next[key] = JsonPrimitive(value) }
        fun remove(key: String): Editor = apply { next.remove(key) }
        fun apply() {
            values = next.toMap()
            Files.write(file, JsonObject(values).toString())
        }
    }

    companion object {
        private val open = mutableMapOf<String, SharedPreferences>()
        fun named(name: String): SharedPreferences = open.getOrPut(name) { SharedPreferences("prefs-$name.json") }

        /** Forgets the files already opened (tests start each time from nothing). */
        fun forgetAll() = open.clear()
    }
}
