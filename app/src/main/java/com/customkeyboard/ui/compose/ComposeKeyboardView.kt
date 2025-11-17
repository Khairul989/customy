package com.customkeyboard.ui.compose

import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.data.preferences.ThemeMode
import com.customkeyboard.service.CustomKeyboardService
import com.customkeyboard.ui.theme.KeyboardTheme

class ComposeKeyboardView(
    context: Context
) : AbstractComposeView(context) {

    private var preferences by mutableStateOf(KeyboardPreferences.DEFAULT)
    private var isNumericInputType by mutableStateOf(false)
    private var clipboardHistory by mutableStateOf(emptyList<String>())

    private val keyboardService: CustomKeyboardService? by lazy {
        if (context is CustomKeyboardService) {
            context
        } else {
            Log.e("ComposeKeyboardView", "Context is not CustomKeyboardService")
            null
        }
    }

    fun updatePreferences(newPreferences: KeyboardPreferences) {
        preferences = newPreferences
    }

    fun updateInputType(isNumeric: Boolean) {
        isNumericInputType = isNumeric
    }

    private fun refreshClipboardHistory() {
        clipboardHistory = keyboardService?.getClipboardHistory() ?: emptyList()
    }

    @Composable
    override fun Content() {
        val service = keyboardService

        if (service == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Text("Keyboard service unavailable")
            }
            return
        }

        LaunchedEffect(Unit) {
            refreshClipboardHistory()
        }

        KeyboardTheme(
            darkTheme = when (preferences.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM_DEFAULT -> isSystemInDarkTheme()
            }
        ) {
            if (isNumericInputType) {
                NumberPadLayout(
                    onKeyClick = { key -> service.onKeyPressed(key) },
                    onBackspace = { service.onBackspace() },
                    onEnter = { service.onEnter() },
                    preferences = preferences,
                    onBackspaceLongPressStart = { service.onBackspaceLongPressStart() },
                    onBackspaceLongPressEnd = { service.onBackspaceLongPressEnd() }
                )
            } else {
                KeyboardLayout(
                    onKeyClick = { key -> service.onKeyPressed(key) },
                    onBackspace = { service.onBackspace() },
                    onEnter = { service.onEnter() },
                    preferences = preferences,
                    clipboardHistory = clipboardHistory,
                    onPasteFromClipboard = { text ->
                        service.pasteFromClipboard(text)
                        refreshClipboardHistory()
                    },
                    onClearClipboardHistory = {
                        service.clearClipboardHistory()
                        refreshClipboardHistory()
                    },
                    onBackspaceLongPressStart = { service.onBackspaceLongPressStart() },
                    onBackspaceLongPressEnd = { service.onBackspaceLongPressEnd() },
                    onEmojiSelected = { emoji -> service.insertEmoji(emoji) },
                    onWordReplaced = { suggestion -> service.replaceCurrentWord(suggestion) },
                    getCurrentWord = { service.getCurrentWord() }
                )
            }
        }
    }
}
