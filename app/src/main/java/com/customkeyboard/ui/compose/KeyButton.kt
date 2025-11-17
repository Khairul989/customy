package com.customkeyboard.ui.compose

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.utils.AlternativeCharactersData

enum class KeyType {
    REGULAR,
    SPECIAL,
    ACTION
}

/**
 * A Material 3 keyboard key button with spring animation on press.
 *
 * Features:
 * - Pill-shaped with fully rounded corners (RoundedCornerShape(50))
 * - Spring-based scale animation (bounces slightly on press)
 * - Material 3 tonal elevation for depth
 * - Accessibility content descriptions
 * - Semi-transparent when background image is present
 * - Long-press support for alternative characters
 *
 * @param text The text to display on the key
 * @param onClick Callback when key is clicked
 * @param modifier Modifier for the key
 * @param keyType Type of key (REGULAR, SPECIAL, ACTION) - affects color
 * @param keyHeight Height of the key
 * @param enableHapticFeedback Whether to enable haptic feedback on press
 * @param backgroundImageUri Optional background image URI (makes keys semi-transparent)
 * @param onLongPressCharacter Callback when long-press alternative character is selected
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    keyType: KeyType = KeyType.REGULAR,
    keyHeight: Dp = 48.dp,
    enableHapticFeedback: Boolean = true,
    backgroundImageUri: String? = null,
    onLongPressCharacter: ((String) -> Unit)? = null,
    onLongPressStart: (() -> Unit)? = null,
    onLongPressEnd: (() -> Unit)? = null
) {
    val hapticFeedback = LocalHapticFeedback.current

    // Track interaction state for press animation
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var showAlternatives by remember { mutableStateOf(false) }
    var isLongPressActive by remember { mutableStateOf(false) }
    val alternatives = remember(text) {
        if (text.length == 1 && AlternativeCharactersData.hasAlternatives(text)) {
            AlternativeCharactersData.getAlternatives(text)
        } else {
            emptyList()
        }
    }
    val isBackspaceKey = text == "⌫"

    // Spring animation: scale down to 0.9 when pressed, bounce back to 1.0 when released
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.9f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "keyPressScale"
    )

    // Direct color values for Surface (not using ButtonColors)
    val containerColor = if (backgroundImageUri != null) {
        when (keyType) {
            KeyType.REGULAR -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
            KeyType.SPECIAL -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
            KeyType.ACTION -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
        }
    } else {
        when (keyType) {
            KeyType.REGULAR -> MaterialTheme.colorScheme.primaryContainer
            KeyType.SPECIAL -> MaterialTheme.colorScheme.secondaryContainer
            KeyType.ACTION -> MaterialTheme.colorScheme.primary
        }
    }

    val contentColor = when (keyType) {
        KeyType.REGULAR -> MaterialTheme.colorScheme.onPrimaryContainer
        KeyType.SPECIAL -> MaterialTheme.colorScheme.onSecondaryContainer
        KeyType.ACTION -> MaterialTheme.colorScheme.onPrimary
    }

    val fontSize = when {
        text == "↵" -> 26.sp
        else -> 22.sp
    }

    val fontWeight = when {
        text == "↵" -> FontWeight.Bold
        else -> FontWeight.Medium
    }

    // Content description for accessibility
    val accessibilityLabel = when (text) {
        "⌫" -> "Backspace"
        "⇧" -> "Shift"
        "⇪" -> "Caps lock"
        "↵" -> "Enter"
        "Space" -> "Space bar"
        "?123" -> "Switch to numbers and symbols"
        "123" -> "Switch to numbers"
        "ABC" -> "Switch to letters"
        "📋" -> "Clipboard"
        else -> text
    }

    LaunchedEffect(isPressed) {
        if (!isPressed && isLongPressActive) {
            isLongPressActive = false
            onLongPressEnd?.invoke()
        }
    }

    Box(
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .padding(3.dp)
                .fillMaxWidth()
                .height(keyHeight)
                .scale(scale)
                .semantics {
                    contentDescription = accessibilityLabel
                }
                .combinedClickable(
                    onClick = {
                        if (enableHapticFeedback) {
                            try {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } catch (e: Exception) {
                            }
                        }
                        onClick()
                    },
                    onLongClick = {
                        if (enableHapticFeedback) {
                            try {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            } catch (e: Exception) {
                            }
                        }
                        when {
                            isBackspaceKey -> {
                                isLongPressActive = true
                                onLongPressStart?.invoke()
                            }
                            alternatives.isNotEmpty() -> showAlternatives = true
                        }
                    },
                    interactionSource = interactionSource,
                    indication = null
                ),
            color = containerColor,
            shape = RoundedCornerShape(50),
            tonalElevation = if (isPressed) 1.dp else 3.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = contentColor
                )

                if (alternatives.isNotEmpty()) {
                    Text(
                        text = alternatives.take(3).joinToString(" "),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Light,
                        color = contentColor.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp),
                        maxLines = 1
                    )
                }
            }
        }

        // Show long-press popup if alternatives exist
        if (showAlternatives && alternatives.isNotEmpty()) {
            LongPressPopup(
                alternatives = alternatives,
                onCharacterSelected = { char ->
                    onLongPressCharacter?.invoke(char)
                    showAlternatives = false
                },
                onDismiss = { showAlternatives = false }
            )
        }
    }
}
