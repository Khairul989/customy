package com.customkeyboard.ui.compose

import android.content.res.Configuration
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.customkeyboard.data.KeyboardMode
import com.customkeyboard.data.KeyboardState
import com.customkeyboard.data.ShiftState
import com.customkeyboard.data.preferences.ImageScaleMode
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.utils.SuggestionEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Main keyboard layout with responsive design and smooth animations.
 *
 * Features:
 * - Responsive layout: adjusts key height for landscape/portrait
 * - Tablet support: larger keys on tablets
 * - Smooth crossfade animations when switching layouts
 * - Maintains all existing functionality (settings, background images, etc.)
 */
@Composable
fun KeyboardLayout(
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    preferences: KeyboardPreferences = KeyboardPreferences.DEFAULT,
    clipboardHistory: List<String> = emptyList(),
    onPasteFromClipboard: (String) -> Unit = {},
    onClearClipboardHistory: () -> Unit = {},
    onBackspaceLongPressStart: (() -> Unit)? = null,
    onBackspaceLongPressEnd: (() -> Unit)? = null,
    onEmojiSelected: ((String) -> Unit)? = null,
    onWordReplaced: ((String) -> Unit)? = null,
    getCurrentWord: (() -> String)? = null
) {
    var keyboardState by remember { mutableStateOf(KeyboardState()) }
    var lastShiftTapTime by remember { mutableStateOf(0L) }
    var lastSpaceTapTime by remember { mutableStateOf(0L) }
    var showClipboardPopup by remember { mutableStateOf(false) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf(emptyList<String>()) }
    var currentWord by remember { mutableStateOf("") }

    // Detect device configuration for responsive design
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isTablet = configuration.screenWidthDp >= 600 // Tablets typically have width >= 600dp

    // Responsive key height: reduce in landscape, increase on tablets
    val baseKeyHeight = preferences.keyHeight.coerceIn(40f, 70f)  // Use KeyboardPreferences min/max constants
    val responsiveKeyHeight = when {
        isLandscape -> (baseKeyHeight * 0.8f).coerceAtLeast(38f) // 20% smaller in landscape, min 38dp
        isTablet -> (baseKeyHeight * 1.2f).coerceAtMost(65f) // 20% larger on tablets, max 65dp
        else -> baseKeyHeight
    }.dp

    val keyboardPadding = preferences.keyboardPadding.dp
    val enableHapticFeedback = preferences.hapticFeedback

    val handleShiftTap = {
        val currentTime = System.currentTimeMillis()
        val isDoubleTap = currentTime - lastShiftTapTime < 300

        keyboardState = if (isDoubleTap) {
            keyboardState.copy(
                shiftState = if (keyboardState.shiftState == ShiftState.CAPS_LOCK) {
                    ShiftState.LOWERCASE
                } else {
                    ShiftState.CAPS_LOCK
                }
            )
        } else {
            keyboardState.copy(
                shiftState = when (keyboardState.shiftState) {
                    ShiftState.LOWERCASE -> ShiftState.UPPERCASE
                    ShiftState.UPPERCASE -> ShiftState.LOWERCASE
                    ShiftState.CAPS_LOCK -> ShiftState.LOWERCASE
                }
            )
        }

        lastShiftTapTime = currentTime
    }

    val updateSuggestions: () -> Unit = {
        if (getCurrentWord != null) {
            val word = getCurrentWord.invoke()
            currentWord = word
            suggestions = SuggestionEngine.getSuggestions(word)
        }
    }

    val handleKeyClick: (String) -> Unit = { key ->
        lastSpaceTapTime = 0  // Reset double-space timer when any key is pressed
        onKeyClick(
            if (keyboardState.isUppercase) key.uppercase() else key.lowercase()
        )
        // Auto-reset shift if in single uppercase mode
        if (keyboardState.shiftState == ShiftState.UPPERCASE) {
            keyboardState = keyboardState.copy(shiftState = ShiftState.LOWERCASE)
        }
        // Update suggestions based on current word
        updateSuggestions()
    }

    val handleModeSwitch = {
        keyboardState = keyboardState.copy(
            mode = when (keyboardState.mode) {
                KeyboardMode.LETTERS -> KeyboardMode.SYMBOLS
                KeyboardMode.SYMBOLS -> KeyboardMode.NUMBERS
                KeyboardMode.NUMBERS -> KeyboardMode.LETTERS
            }
        )
    }

    val handleSpaceTap = {
        val currentTime = System.currentTimeMillis()
        val isDoubleTap = currentTime - lastSpaceTapTime < 500

        if (isDoubleTap && preferences.doubleSpacePeriodEnabled) {
            // Double-tap: insert period and space, then delete the extra space from first tap
            onBackspace() // Remove the space from first tap
            onKeyClick(". ")
        } else {
            // Single tap: insert space
            onKeyClick(" ")
        }

        lastSpaceTapTime = currentTime
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        // Suggestions bar
        SuggestionsBar(
            suggestions = suggestions,
            onSuggestionSelected = { suggestion ->
                if (onWordReplaced != null) {
                    onWordReplaced.invoke(suggestion)
                    suggestions = emptyList()
                    SuggestionEngine.addWordToHistory(suggestion)
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .background(
                    if (preferences.backgroundImageUri != null) {
                        androidx.compose.ui.graphics.Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
        ) {
        // Background image layer
        if (preferences.backgroundImageUri != null) {
            val contentScale = when (preferences.imageScaleMode) {
                ImageScaleMode.FILL -> ContentScale.FillBounds
                ImageScaleMode.FIT -> ContentScale.Fit
                ImageScaleMode.CENTER_CROP -> ContentScale.Crop
            }

            val imageModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurEffect = if (preferences.imageBlurRadius > 0f) {
                    try {
                        RenderEffect.createBlurEffect(
                            preferences.imageBlurRadius,
                            preferences.imageBlurRadius,
                            Shader.TileMode.CLAMP
                        ).asComposeRenderEffect()
                    } catch (e: Exception) {
                        android.util.Log.w("KeyboardLayout", "Failed to apply blur effect", e)
                        null // Fall back to no blur on error
                    }
                } else {
                    null
                }

                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = preferences.imageOpacity
                        renderEffect = blurEffect
                    }
                    .drawWithContent {
                        drawContent()
                        if (preferences.imageBrightness != 0f) {
                            drawRect(
                                color = if (preferences.imageBrightness > 0) {
                                    androidx.compose.ui.graphics.Color.White.copy(
                                        alpha = preferences.imageBrightness
                                    )
                                } else {
                                    androidx.compose.ui.graphics.Color.Black.copy(
                                        alpha = -preferences.imageBrightness
                                    )
                                }
                            )
                        }
                    }
            } else {
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = preferences.imageOpacity
                    }
                    .drawWithContent {
                        drawContent()
                        if (preferences.imageBrightness != 0f) {
                            drawRect(
                                color = if (preferences.imageBrightness > 0) {
                                    androidx.compose.ui.graphics.Color.White.copy(
                                        alpha = preferences.imageBrightness
                                    )
                                } else {
                                    androidx.compose.ui.graphics.Color.Black.copy(
                                        alpha = -preferences.imageBrightness
                                    )
                                }
                            )
                        }
                    }
            }

            AsyncImage(
                model = preferences.backgroundImageUri,
                contentDescription = "Keyboard background",
                modifier = imageModifier,
                contentScale = contentScale
            )
        }

        // Keyboard keys layer with animated layout switching
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(keyboardPadding)
        ) {
            // AnimatedContent for smooth crossfade when switching layouts
            AnimatedContent(
                targetState = keyboardState.mode,
                transitionSpec = {
                    // Crossfade with fadeIn and fadeOut
                    fadeIn(
                        animationSpec = tween(
                            durationMillis = 200,
                            easing = FastOutSlowInEasing
                        )
                    ) togetherWith fadeOut(
                        animationSpec = tween(
                            durationMillis = 200,
                            easing = FastOutSlowInEasing
                        )
                    )
                },
                label = "keyboardLayoutTransition"
            ) { mode ->
                when (mode) {
                    KeyboardMode.LETTERS -> {
                        LettersLayout(
                            keyboardState = keyboardState,
                            onKeyClick = handleKeyClick,
                            onBackspace = onBackspace,
                            onShift = handleShiftTap,
                            onModeSwitch = handleModeSwitch,
                            onEnter = onEnter,
                            keyHeight = responsiveKeyHeight,
                            enableHapticFeedback = enableHapticFeedback,
                            backgroundImageUri = preferences.backgroundImageUri,
                            onLongPressCharacter = onKeyClick,
                            onSpaceTap = handleSpaceTap,
                            onClipboardTap = { showClipboardPopup = true },
                            onEmojiTap = { showEmojiPicker = true },
                            onBackspaceLongPressStart = onBackspaceLongPressStart,
                            onBackspaceLongPressEnd = onBackspaceLongPressEnd
                        )
                    }
                    KeyboardMode.SYMBOLS -> {
                        SymbolsLayout(
                            onKeyClick = onKeyClick,
                            onBackspace = onBackspace,
                            onModeSwitch = handleModeSwitch,
                            onEnter = onEnter,
                            keyHeight = responsiveKeyHeight,
                            enableHapticFeedback = enableHapticFeedback,
                            backgroundImageUri = preferences.backgroundImageUri,
                            onLongPressCharacter = onKeyClick,
                            onBackspaceLongPressStart = onBackspaceLongPressStart,
                            onBackspaceLongPressEnd = onBackspaceLongPressEnd
                        )
                    }
                    KeyboardMode.NUMBERS -> {
                        NumbersLayout(
                            onKeyClick = onKeyClick,
                            onBackspace = onBackspace,
                            onModeSwitch = handleModeSwitch,
                            onEnter = onEnter,
                            keyHeight = responsiveKeyHeight,
                            enableHapticFeedback = enableHapticFeedback,
                            backgroundImageUri = preferences.backgroundImageUri,
                            onLongPressCharacter = onKeyClick,
                            onBackspaceLongPressStart = onBackspaceLongPressStart,
                            onBackspaceLongPressEnd = onBackspaceLongPressEnd
                        )
                    }
                }
            }
        }

        // Show clipboard popup when requested
        if (showClipboardPopup) {
            ClipboardPopup(
                clipboardHistory = clipboardHistory,
                onItemSelected = onPasteFromClipboard,
                onClearHistory = onClearClipboardHistory,
                onDismiss = { showClipboardPopup = false }
            )
        }

        // Show emoji picker popup when requested
        if (showEmojiPicker) {
            EmojiPickerPopup(
                onEmojiSelected = { emoji ->
                    if (onEmojiSelected != null) {
                        onEmojiSelected.invoke(emoji)
                    }
                    suggestions = emptyList()
                },
                onDismiss = { showEmojiPicker = false }
            )
        }
        }
    }
}

@Composable
private fun LettersLayout(
    keyboardState: KeyboardState,
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onShift: () -> Unit,
    onModeSwitch: () -> Unit,
    onEnter: () -> Unit,
    keyHeight: androidx.compose.ui.unit.Dp,
    enableHapticFeedback: Boolean,
    backgroundImageUri: String? = null,
    onLongPressCharacter: ((String) -> Unit)? = null,
    onSpaceTap: () -> Unit = {},
    onClipboardTap: () -> Unit = {},
    onEmojiTap: () -> Unit = {},
    onBackspaceLongPressStart: (() -> Unit)? = null,
    onBackspaceLongPressEnd: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Number row
        KeyRow(
            keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // First letter row: q w e r t y u i o p
        KeyRow(
            keys = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            shouldUppercase = keyboardState.isUppercase,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Second letter row: a s d f g h j k l
        KeyRow(
            keys = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            onKeyClick = onKeyClick,
            modifier = Modifier.padding(horizontal = 16.dp),
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            shouldUppercase = keyboardState.isUppercase,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Third letter row: Shift + z x c v b n m + Backspace
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            val shiftIcon = when (keyboardState.shiftState) {
                ShiftState.LOWERCASE -> "⇧"
                ShiftState.UPPERCASE -> "⇧"
                ShiftState.CAPS_LOCK -> "⇪"
            }

            KeyButton(
                text = shiftIcon,
                onClick = onShift,
                modifier = Modifier.weight(0.25f),
                keyType = if (keyboardState.shiftState == ShiftState.CAPS_LOCK) KeyType.ACTION else KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyRow(
                keys = listOf("z", "x", "c", "v", "b", "n", "m"),
                onKeyClick = onKeyClick,
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                shouldUppercase = keyboardState.isUppercase,
                backgroundImageUri = backgroundImageUri,
                onLongPressCharacter = onLongPressCharacter
            )

            KeyButton(
                text = "⌫",
                onClick = onBackspace,
                modifier = Modifier.weight(0.25f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressStart = onBackspaceLongPressStart,
                onLongPressEnd = onBackspaceLongPressEnd
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom row: Mode switch + emoji + clipboard + comma + Space + period + Enter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KeyButton(
                text = "?123",
                onClick = onModeSwitch,
                modifier = Modifier.weight(0.3f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "😊",
                onClick = onEmojiTap,
                modifier = Modifier.weight(0.25f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "📋",
                onClick = onClipboardTap,
                modifier = Modifier.weight(0.25f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = ",",
                onClick = { onKeyClick(",") },
                modifier = Modifier.weight(0.2f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "Space",
                onClick = onSpaceTap,
                modifier = Modifier.weight(0.9f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = ".",
                onClick = { onKeyClick(".") },
                modifier = Modifier.weight(0.2f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "↵",
                onClick = onEnter,
                modifier = Modifier.weight(0.3f),
                keyType = KeyType.ACTION,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )
        }
    }
}

@Composable
private fun SymbolsLayout(
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onModeSwitch: () -> Unit,
    onEnter: () -> Unit,
    keyHeight: androidx.compose.ui.unit.Dp,
    enableHapticFeedback: Boolean,
    backgroundImageUri: String? = null,
    onLongPressCharacter: ((String) -> Unit)? = null,
    onBackspaceLongPressStart: (() -> Unit)? = null,
    onBackspaceLongPressEnd: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // First row: ! @ # $ % ^ & * ( )
        KeyRow(
            keys = listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")"),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Second row: - _ + = [ ] { }
        KeyRow(
            keys = listOf("-", "_", "+", "=", "[", "]", "{", "}"),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Third row: | \ / < > ' " ;
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KeyRow(
                keys = listOf("|", "\\", "/", "<", ">", "'", "\"", ";"),
                onKeyClick = onKeyClick,
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressCharacter = onLongPressCharacter
            )

            KeyButton(
                text = "⌫",
                onClick = onBackspace,
                modifier = Modifier.weight(0.25f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressStart = onBackspaceLongPressStart,
                onLongPressEnd = onBackspaceLongPressEnd
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom row: Mode switch + : + Space + ? + Enter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KeyButton(
                text = "123",
                onClick = onModeSwitch,
                modifier = Modifier.weight(0.4f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = ":",
                onClick = { onKeyClick(":") },
                modifier = Modifier.weight(0.3f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "Space",
                onClick = { onKeyClick(" ") },
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "?",
                onClick = { onKeyClick("?") },
                modifier = Modifier.weight(0.3f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "↵",
                onClick = onEnter,
                modifier = Modifier.weight(0.4f),
                keyType = KeyType.ACTION,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )
        }
    }
}

@Composable
private fun NumbersLayout(
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onModeSwitch: () -> Unit,
    onEnter: () -> Unit,
    keyHeight: androidx.compose.ui.unit.Dp,
    enableHapticFeedback: Boolean,
    backgroundImageUri: String? = null,
    onLongPressCharacter: ((String) -> Unit)? = null,
    onBackspaceLongPressStart: (() -> Unit)? = null,
    onBackspaceLongPressEnd: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // First row: 1 2 3 4 5 6 7 8 9 0
        KeyRow(
            keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Second row: - / : ; ( ) $ & @ "
        KeyRow(
            keys = listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\""),
            onKeyClick = onKeyClick,
            keyHeight = keyHeight,
            enableHapticFeedback = enableHapticFeedback,
            backgroundImageUri = backgroundImageUri,
            onLongPressCharacter = onLongPressCharacter
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Third row: # + = * < > ! ? '
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KeyRow(
                keys = listOf("#", "+", "=", "*", "<", ">", "!", "?", "'"),
                onKeyClick = onKeyClick,
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressCharacter = onLongPressCharacter
            )

            KeyButton(
                text = "⌫",
                onClick = onBackspace,
                modifier = Modifier.weight(0.25f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressStart = onBackspaceLongPressStart,
                onLongPressEnd = onBackspaceLongPressEnd
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom row: Mode switch + , + Space + . + Enter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KeyButton(
                text = "ABC",
                onClick = onModeSwitch,
                modifier = Modifier.weight(0.4f),
                keyType = KeyType.SPECIAL,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = ",",
                onClick = { onKeyClick(",") },
                modifier = Modifier.weight(0.3f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "Space",
                onClick = { onKeyClick(" ") },
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = ".",
                onClick = { onKeyClick(".") },
                modifier = Modifier.weight(0.3f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )

            KeyButton(
                text = "↵",
                onClick = onEnter,
                modifier = Modifier.weight(0.4f),
                keyType = KeyType.ACTION,
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri
            )
        }
    }
}

@Composable
private fun KeyRow(
    keys: List<String>,
    onKeyClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: androidx.compose.ui.unit.Dp = 48.dp,
    enableHapticFeedback: Boolean = true,
    shouldUppercase: Boolean = false,
    backgroundImageUri: String? = null,
    onLongPressCharacter: ((String) -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        for (key in keys) {
            KeyButton(
                text = if (shouldUppercase) key.uppercase() else key,
                onClick = { onKeyClick(key) },
                modifier = Modifier.weight(1f),
                keyHeight = keyHeight,
                enableHapticFeedback = enableHapticFeedback,
                backgroundImageUri = backgroundImageUri,
                onLongPressCharacter = onLongPressCharacter
            )
        }
    }
}
