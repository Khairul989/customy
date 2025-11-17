package com.customkeyboard.service

import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.data.preferences.PreferencesRepository
import com.customkeyboard.ui.compose.ComposeKeyboardView
import com.customkeyboard.utils.KeyboardClipboardManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CustomKeyboardService : InputMethodService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private var keyboardView: ComposeKeyboardView? = null
    private lateinit var preferencesRepository: PreferencesRepository
    private var currentPreferences: KeyboardPreferences = KeyboardPreferences.DEFAULT
    private lateinit var clipboardManager: KeyboardClipboardManager
    private var isNumericInputType = false

    private val handler = Handler(Looper.getMainLooper())
    private var backspaceRepeatRunnable: Runnable? = null
    private companion object {
        private const val REPEAT_DELETE_INITIAL_DELAY_MS = 500L
        private const val REPEAT_DELETE_INTERVAL_MS = 50L
    }

    // Lifecycle implementation
    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    // ViewModelStore implementation
    private val store = ViewModelStore()
    override val viewModelStore: ViewModelStore get() = store

    // SavedStateRegistry implementation
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        Log.d("CustomKeyboardService", "onCreate() called")
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED

        preferencesRepository = PreferencesRepository(applicationContext)
        clipboardManager = KeyboardClipboardManager(applicationContext)

        // Observe settings changes
        lifecycleScope.launch {
            preferencesRepository.keyboardPreferencesFlow.collectLatest { preferences ->
                currentPreferences = preferences
                Log.d("CustomKeyboardService", "Settings updated: $preferences")
                // Update keyboard view if it exists
                keyboardView?.updatePreferences(preferences)
            }
        }
    }

    override fun onCreateInputView(): View {
        Log.d("CustomKeyboardService", "onCreateInputView() called")
        // Create the Compose-based keyboard view
        keyboardView = ComposeKeyboardView(this).apply {
            // Set up lifecycle owners for Compose
            setViewTreeLifecycleOwner(this@CustomKeyboardService)
            setViewTreeSavedStateRegistryOwner(this@CustomKeyboardService)
            setViewTreeViewModelStoreOwner(this@CustomKeyboardService)
            // Apply current preferences immediately on view creation
            updatePreferences(currentPreferences)
        }

        Log.d("CustomKeyboardService", "Keyboard view created successfully")

        // Set lifecycle owners on the IME window's root view to prevent ViewTreeLifecycleOwner crash
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this@CustomKeyboardService)
            decorView.setViewTreeSavedStateRegistryOwner(this@CustomKeyboardService)
            decorView.setViewTreeViewModelStoreOwner(this@CustomKeyboardService)
            Log.d("CustomKeyboardService", "Lifecycle owners set on IME window decorView")
        }

        return keyboardView ?: throw IllegalStateException("Keyboard view not initialized")
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        Log.d("CustomKeyboardService", "onStartInputView() called")

        // Detect if input type is numeric
        isNumericInputType = editorInfo?.let { info ->
            val inputClass = info.inputType and EditorInfo.TYPE_MASK_CLASS
            inputClass == EditorInfo.TYPE_CLASS_NUMBER ||
            inputClass == EditorInfo.TYPE_CLASS_PHONE ||
            inputClass == EditorInfo.TYPE_CLASS_DATETIME
        } ?: false

        Log.d("CustomKeyboardService", "Input type is numeric: $isNumericInputType")

        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        keyboardView?.visibility = View.VISIBLE
        keyboardView?.updateInputType(isNumericInputType)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        keyboardView?.visibility = View.GONE
    }

    override fun onDestroy() {
        stopBackspaceRepeat()
        clipboardManager.cleanup()
        Log.d("CustomKeyboardService", "onDestroy() called")
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
        keyboardView = null
        super.onDestroy()
    }

    // Helper method to send text to the current input field
    fun onKeyPressed(text: String) {
        currentInputConnection?.let {
            it.commitText(text, 1)
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for key: $text")
        }
    }

    fun onBackspace() {
        currentInputConnection?.let {
            it.deleteSurroundingText(1, 0)
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for backspace")
        }
    }

    fun onBackspaceLongPressStart() {
        stopBackspaceRepeat()
        handler.postDelayed({
            startBackspaceRepeat()
        }, REPEAT_DELETE_INITIAL_DELAY_MS)
    }

    fun onBackspaceLongPressEnd() {
        stopBackspaceRepeat()
    }

    private fun startBackspaceRepeat() {
        backspaceRepeatRunnable = object : Runnable {
            override fun run() {
                onBackspace()
                handler.postDelayed(this, REPEAT_DELETE_INTERVAL_MS)
            }
        }
        handler.post(backspaceRepeatRunnable!!)
    }

    private fun stopBackspaceRepeat() {
        backspaceRepeatRunnable?.let { handler.removeCallbacks(it) }
        backspaceRepeatRunnable = null
    }

    fun onEnter() {
        currentInputConnection?.let {
            val editorInfo = currentInputEditorInfo

            // Check if the input field supports multiline text
            val inputType = editorInfo?.inputType ?: 0
            val isMultiLine = (inputType and EditorInfo.TYPE_TEXT_FLAG_MULTI_LINE) != 0

            Log.d("CustomKeyboardService", "onEnter() - inputType=0x${inputType.toString(16)}, isMultiLine=$isMultiLine, imeOptions=0x${editorInfo?.imeOptions?.toString(16) ?: "null"}")

            // For multiline text fields (like WhatsApp, Notes, etc.), always insert newline
            if (isMultiLine) {
                it.commitText("\n", 1)
                Log.d("CustomKeyboardService", "Inserting newline in multiline field")
                return@let
            }

            // For single-line fields, perform the appropriate editor action
            val imeAction = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_UNSPECIFIED

            val shouldPerformAction = when (imeAction) {
                EditorInfo.IME_ACTION_GO,
                EditorInfo.IME_ACTION_SEARCH,
                EditorInfo.IME_ACTION_SEND,
                EditorInfo.IME_ACTION_NEXT,
                EditorInfo.IME_ACTION_DONE,
                EditorInfo.IME_ACTION_PREVIOUS -> true
                else -> false
            }

            if (shouldPerformAction) {
                it.performEditorAction(imeAction)
                Log.d("CustomKeyboardService", "Performing editor action: ${imeActionToString(imeAction)}")
            } else {
                it.commitText("\n", 1)
                Log.d("CustomKeyboardService", "Inserting newline (fallback)")
            }
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for enter")
        }
    }

    private fun imeActionToString(action: Int): String {
        return when (action) {
            EditorInfo.IME_ACTION_UNSPECIFIED -> "UNSPECIFIED"
            EditorInfo.IME_ACTION_NONE -> "NONE"
            EditorInfo.IME_ACTION_GO -> "GO"
            EditorInfo.IME_ACTION_SEARCH -> "SEARCH"
            EditorInfo.IME_ACTION_SEND -> "SEND"
            EditorInfo.IME_ACTION_NEXT -> "NEXT"
            EditorInfo.IME_ACTION_DONE -> "DONE"
            EditorInfo.IME_ACTION_PREVIOUS -> "PREVIOUS"
            else -> "UNKNOWN(0x${action.toString(16)})"
        }
    }

    // Get clipboard history
    fun getClipboardHistory(): List<String> {
        return clipboardManager.getHistory()
    }

    // Paste from clipboard
    fun pasteFromClipboard(text: String) {
        currentInputConnection?.let {
            it.commitText(text, 1)
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for paste")
        }
    }

    // Clear clipboard history
    fun clearClipboardHistory() {
        clipboardManager.clearHistory()
    }

    // Insert emoji into text field
    fun insertEmoji(emoji: String) {
        currentInputConnection?.let {
            it.commitText(emoji, 1)
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for emoji: $emoji")
        }
    }

    // Replace current word with a suggestion
    fun replaceCurrentWord(newWord: String) {
        currentInputConnection?.let { connection ->
            // Get the text before cursor
            val textBeforeCursor = connection.getTextBeforeCursor(1000, 0) ?: ""

            // Find the last space or beginning of text
            val lastSpaceIndex = textBeforeCursor.lastIndexOf(' ')
            val wordStartIndex = lastSpaceIndex + 1

            // Calculate how many characters to delete (the current word)
            val currentWordLength = textBeforeCursor.length - wordStartIndex

            // Delete the current word
            if (currentWordLength > 0) {
                connection.deleteSurroundingText(currentWordLength, 0)
            }

            // Insert the new word
            connection.commitText(newWord, 1)

            // Add space after the word if not already there
            connection.commitText(" ", 1)

            Log.d("CustomKeyboardService", "Word replaced: length=$currentWordLength, newWord=$newWord")
        } ?: run {
            Log.w("CustomKeyboardService", "Input connection not available for word replacement")
        }
    }

    // Extract current word being typed
    fun getCurrentWord(): String {
        return currentInputConnection?.let { connection ->
            val textBeforeCursor = connection.getTextBeforeCursor(1000, 0) ?: ""
            val lastSpaceIndex = textBeforeCursor.lastIndexOf(' ')
            val lastNewlineIndex = textBeforeCursor.lastIndexOf('\n')
            val lastBreak = maxOf(lastSpaceIndex, lastNewlineIndex)

            val wordStartIndex = lastBreak + 1
            if (wordStartIndex < textBeforeCursor.length) {
                textBeforeCursor.substring(wordStartIndex).trim()
            } else {
                ""
            }
        } ?: ""
    }
}
