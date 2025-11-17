package com.customkeyboard.data

enum class KeyboardMode {
    LETTERS,
    NUMBERS,
    SYMBOLS
}

enum class ShiftState {
    LOWERCASE,
    UPPERCASE,
    CAPS_LOCK
}

data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.LETTERS,
    val shiftState: ShiftState = ShiftState.LOWERCASE
) {
    val isUppercase: Boolean
        get() = shiftState == ShiftState.UPPERCASE || shiftState == ShiftState.CAPS_LOCK
}
