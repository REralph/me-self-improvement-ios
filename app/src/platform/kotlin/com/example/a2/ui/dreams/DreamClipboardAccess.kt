package com.example.a2.ui.dreams

import android.content.Context
import me.Clipboard

sealed interface ClipboardRead {
    data class Text(val value: String) : ClipboardRead
    data object Empty : ClipboardRead
    data object Unsupported : ClipboardRead
}

fun readClipboard(context: Context): ClipboardRead = Clipboard.read()?.takeIf { it.isNotEmpty() }?.let { ClipboardRead.Text(it) } ?: ClipboardRead.Empty

fun writeClipboard(context: Context, label: String, text: String): Boolean = Clipboard.write(text)
