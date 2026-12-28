package android.widget

import android.content.Context
import me.Messages

/** A short message at the bottom of the screen (shown by the app shell, see me/MeApp.kt). */
class Toast private constructor(private val text: String) {
    fun show() = Messages.show(text)

    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1
        fun makeText(context: Context, text: CharSequence, duration: Int): Toast = Toast(text.toString())
    }
}
