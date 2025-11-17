package com.customkeyboard.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.util.Collections

class KeyboardClipboardManager(private val context: Context) {
    private val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: throw IllegalStateException("Clipboard service not available")
    private val clipboardHistory = Collections.synchronizedList(mutableListOf<String>())
    private val maxHistorySize = 5
    private var clipboardListener: android.content.ClipboardManager.OnPrimaryClipChangedListener? = null

    init {
        // Listen for clipboard changes
        clipboardListener = android.content.ClipboardManager.OnPrimaryClipChangedListener {
            val clip = clipboardManager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0).text?.toString()
                if (!text.isNullOrBlank()) {
                    addToHistory(text)
                }
            }
        }
        clipboardListener?.let {
            clipboardManager.addPrimaryClipChangedListener(it)
        }
    }

    private fun addToHistory(text: String) {
        // Remove if already exists to avoid duplicates
        clipboardHistory.remove(text)
        // Add to front
        clipboardHistory.add(0, text)
        // Keep only last N items
        if (clipboardHistory.size > maxHistorySize) {
            clipboardHistory.removeAt(clipboardHistory.size - 1)
        }
    }

    fun getHistory(): List<String> {
        return clipboardHistory.toList()
    }

    fun getCurrentClipboardText(): String? {
        return try {
            val clip = clipboardManager.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).text?.toString()
            } else {
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("KeyboardClipboardManager", "Error reading clipboard", e)
            null
        }
    }

    fun cleanup() {
        clipboardListener?.let {
            clipboardManager.removePrimaryClipChangedListener(it)
        }
        clipboardListener = null
    }

    fun setText(text: String) {
        val clip = ClipData.newPlainText("text", text)
        clipboardManager.setPrimaryClip(clip)
    }

    fun clearHistory() {
        clipboardHistory.clear()
    }
}
