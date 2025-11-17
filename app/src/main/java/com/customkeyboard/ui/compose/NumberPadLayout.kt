package com.customkeyboard.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.customkeyboard.data.preferences.KeyboardPreferences

@Composable
fun NumberPadLayout(
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    preferences: KeyboardPreferences = KeyboardPreferences.DEFAULT,
    onBackspaceLongPressStart: (() -> Unit)? = null,
    onBackspaceLongPressEnd: (() -> Unit)? = null
) {
    val keyHeight = (preferences.keyHeight * 1.2f).dp // Larger keys for number pad
    val keyboardPadding = preferences.keyboardPadding.dp
    val enableHapticFeedback = preferences.hapticFeedback
    val backgroundImageUri = preferences.backgroundImageUri

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .background(
                if (backgroundImageUri != null) {
                    androidx.compose.ui.graphics.Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surface
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(keyboardPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Row 1: 1 2 3
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(
                    text = "1",
                    onClick = { onKeyClick("1") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "2",
                    onClick = { onKeyClick("2") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "3",
                    onClick = { onKeyClick("3") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
            }

            // Row 2: 4 5 6
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(
                    text = "4",
                    onClick = { onKeyClick("4") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "5",
                    onClick = { onKeyClick("5") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "6",
                    onClick = { onKeyClick("6") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
            }

            // Row 3: 7 8 9
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(
                    text = "7",
                    onClick = { onKeyClick("7") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "8",
                    onClick = { onKeyClick("8") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "9",
                    onClick = { onKeyClick("9") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
            }

            // Row 4: . 0 ⌫
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(
                    text = ".",
                    onClick = { onKeyClick(".") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "0",
                    onClick = { onKeyClick("0") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "⌫",
                    onClick = onBackspace,
                    modifier = Modifier.weight(1f),
                    keyType = KeyType.SPECIAL,
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri,
                    onLongPressStart = onBackspaceLongPressStart,
                    onLongPressEnd = onBackspaceLongPressEnd
                )
            }

            // Row 5: - , ↵ (Enter/Done)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeyButton(
                    text = "-",
                    onClick = { onKeyClick("-") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = ",",
                    onClick = { onKeyClick(",") },
                    modifier = Modifier.weight(1f),
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
                KeyButton(
                    text = "↵",
                    onClick = onEnter,
                    modifier = Modifier.weight(1f),
                    keyType = KeyType.ACTION,
                    keyHeight = keyHeight,
                    enableHapticFeedback = enableHapticFeedback,
                    backgroundImageUri = backgroundImageUri
                )
            }
        }
    }
}
