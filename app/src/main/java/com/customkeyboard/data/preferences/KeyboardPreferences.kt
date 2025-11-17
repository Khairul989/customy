package com.customkeyboard.data.preferences

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM_DEFAULT
}

enum class ImageScaleMode {
    FILL,
    FIT,
    CENTER_CROP
}

enum class OneHandedMode {
    DISABLED,
    LEFT,
    RIGHT
}

data class KeyboardPreferences(
    val keyHeight: Float = 48f,
    val keyboardPadding: Float = 8f,
    val hapticFeedback: Boolean = true,
    val keyPressSound: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM_DEFAULT,
    val backgroundImageUri: String? = null,
    val imageScaleMode: ImageScaleMode = ImageScaleMode.CENTER_CROP,
    val imageOpacity: Float = 1.0f,
    val imageBlurRadius: Float = 0f,
    val imageBrightness: Float = 0f,
    val imageOverlayColor: Int? = null,
    val imageOverlayOpacity: Float = 0f,
    val doubleSpacePeriodEnabled: Boolean = true,
    // TODO: One-handed mode - implementation requires keyboard width adjustment logic
    // This would shift the keyboard to left/right side of screen for easier one-handed typing
    val oneHandedMode: OneHandedMode = OneHandedMode.DISABLED
) {
    companion object {
        val DEFAULT = KeyboardPreferences()

        const val MIN_KEY_HEIGHT = 40f
        const val MAX_KEY_HEIGHT = 70f
        const val MIN_KEYBOARD_PADDING = 4f
        const val MAX_KEYBOARD_PADDING = 16f
        const val MIN_IMAGE_OPACITY = 0f
        const val MAX_IMAGE_OPACITY = 1f
        const val MIN_BLUR_RADIUS = 0f
        const val MAX_BLUR_RADIUS = 25f
        const val MIN_BRIGHTNESS = -0.5f
        const val MAX_BRIGHTNESS = 0.5f
        const val MIN_OVERLAY_OPACITY = 0f
        const val MAX_OVERLAY_OPACITY = 1f
    }
}
