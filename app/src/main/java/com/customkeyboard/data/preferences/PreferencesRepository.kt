package com.customkeyboard.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "keyboard_preferences")

class PreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val KEY_HEIGHT = floatPreferencesKey("key_height")
        val KEYBOARD_PADDING = floatPreferencesKey("keyboard_padding")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val KEY_PRESS_SOUND = booleanPreferencesKey("key_press_sound")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BACKGROUND_IMAGE_URI = stringPreferencesKey("background_image_uri")
        val IMAGE_SCALE_MODE = stringPreferencesKey("image_scale_mode")
        val IMAGE_OPACITY = floatPreferencesKey("image_opacity")
        val IMAGE_BLUR_RADIUS = floatPreferencesKey("image_blur_radius")
        val IMAGE_BRIGHTNESS = floatPreferencesKey("image_brightness")
        val IMAGE_OVERLAY_COLOR = intPreferencesKey("image_overlay_color")
        val IMAGE_OVERLAY_OPACITY = floatPreferencesKey("image_overlay_opacity")
        val DOUBLE_SPACE_PERIOD_ENABLED = booleanPreferencesKey("double_space_period_enabled")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
    }

    val keyboardPreferencesFlow: Flow<KeyboardPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            KeyboardPreferences(
                keyHeight = preferences[PreferencesKeys.KEY_HEIGHT]
                    ?: KeyboardPreferences.DEFAULT.keyHeight,
                keyboardPadding = preferences[PreferencesKeys.KEYBOARD_PADDING]
                    ?: KeyboardPreferences.DEFAULT.keyboardPadding,
                hapticFeedback = preferences[PreferencesKeys.HAPTIC_FEEDBACK]
                    ?: KeyboardPreferences.DEFAULT.hapticFeedback,
                keyPressSound = preferences[PreferencesKeys.KEY_PRESS_SOUND]
                    ?: KeyboardPreferences.DEFAULT.keyPressSound,
                themeMode = preferences[PreferencesKeys.THEME_MODE]?.let {
                    try {
                        ThemeMode.valueOf(it)
                    } catch (e: IllegalArgumentException) {
                        KeyboardPreferences.DEFAULT.themeMode
                    }
                } ?: KeyboardPreferences.DEFAULT.themeMode,
                backgroundImageUri = preferences[PreferencesKeys.BACKGROUND_IMAGE_URI],
                imageScaleMode = preferences[PreferencesKeys.IMAGE_SCALE_MODE]?.let {
                    try {
                        ImageScaleMode.valueOf(it)
                    } catch (e: IllegalArgumentException) {
                        KeyboardPreferences.DEFAULT.imageScaleMode
                    }
                } ?: KeyboardPreferences.DEFAULT.imageScaleMode,
                imageOpacity = preferences[PreferencesKeys.IMAGE_OPACITY]
                    ?: KeyboardPreferences.DEFAULT.imageOpacity,
                imageBlurRadius = preferences[PreferencesKeys.IMAGE_BLUR_RADIUS]
                    ?: KeyboardPreferences.DEFAULT.imageBlurRadius,
                imageBrightness = preferences[PreferencesKeys.IMAGE_BRIGHTNESS]
                    ?: KeyboardPreferences.DEFAULT.imageBrightness,
                imageOverlayColor = preferences[PreferencesKeys.IMAGE_OVERLAY_COLOR],
                imageOverlayOpacity = preferences[PreferencesKeys.IMAGE_OVERLAY_OPACITY]
                    ?: KeyboardPreferences.DEFAULT.imageOverlayOpacity,
                doubleSpacePeriodEnabled = preferences[PreferencesKeys.DOUBLE_SPACE_PERIOD_ENABLED]
                    ?: KeyboardPreferences.DEFAULT.doubleSpacePeriodEnabled,
                oneHandedMode = preferences[PreferencesKeys.ONE_HANDED_MODE]?.let {
                    try {
                        OneHandedMode.valueOf(it)
                    } catch (e: IllegalArgumentException) {
                        KeyboardPreferences.DEFAULT.oneHandedMode
                    }
                } ?: KeyboardPreferences.DEFAULT.oneHandedMode
            )
        }

    suspend fun updateKeyHeight(keyHeight: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEY_HEIGHT] = keyHeight.coerceIn(
                KeyboardPreferences.MIN_KEY_HEIGHT,
                KeyboardPreferences.MAX_KEY_HEIGHT
            )
        }
    }

    suspend fun updateKeyboardPadding(padding: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEYBOARD_PADDING] = padding.coerceIn(
                KeyboardPreferences.MIN_KEYBOARD_PADDING,
                KeyboardPreferences.MAX_KEYBOARD_PADDING
            )
        }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAPTIC_FEEDBACK] = enabled
        }
    }

    suspend fun updateKeyPressSound(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.KEY_PRESS_SOUND] = enabled
        }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun updateBackgroundImageUri(uri: String?) {
        context.dataStore.edit { preferences ->
            if (uri != null) {
                preferences[PreferencesKeys.BACKGROUND_IMAGE_URI] = uri
            } else {
                preferences.remove(PreferencesKeys.BACKGROUND_IMAGE_URI)
            }
        }
    }

    suspend fun updateImageScaleMode(scaleMode: ImageScaleMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IMAGE_SCALE_MODE] = scaleMode.name
        }
    }

    suspend fun updateImageOpacity(opacity: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IMAGE_OPACITY] = opacity.coerceIn(
                KeyboardPreferences.MIN_IMAGE_OPACITY,
                KeyboardPreferences.MAX_IMAGE_OPACITY
            )
        }
    }

    suspend fun updateImageBlurRadius(blurRadius: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IMAGE_BLUR_RADIUS] = blurRadius.coerceIn(
                KeyboardPreferences.MIN_BLUR_RADIUS,
                KeyboardPreferences.MAX_BLUR_RADIUS
            )
        }
    }

    suspend fun updateImageBrightness(brightness: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.IMAGE_BRIGHTNESS] = brightness.coerceIn(
                KeyboardPreferences.MIN_BRIGHTNESS,
                KeyboardPreferences.MAX_BRIGHTNESS
            )
        }
    }

    suspend fun updateImageOverlay(color: Int?, opacity: Float) {
        context.dataStore.edit { preferences ->
            if (color != null) {
                preferences[PreferencesKeys.IMAGE_OVERLAY_COLOR] = color
                preferences[PreferencesKeys.IMAGE_OVERLAY_OPACITY] = opacity.coerceIn(
                    KeyboardPreferences.MIN_OVERLAY_OPACITY,
                    KeyboardPreferences.MAX_OVERLAY_OPACITY
                )
            } else {
                preferences.remove(PreferencesKeys.IMAGE_OVERLAY_COLOR)
                preferences[PreferencesKeys.IMAGE_OVERLAY_OPACITY] = 0f
            }
        }
    }

    suspend fun updateDoubleSpacePeriod(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DOUBLE_SPACE_PERIOD_ENABLED] = enabled
        }
    }

    suspend fun clearBackgroundImage() {
        context.dataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.BACKGROUND_IMAGE_URI)
            preferences[PreferencesKeys.IMAGE_SCALE_MODE] = KeyboardPreferences.DEFAULT.imageScaleMode.name
            preferences[PreferencesKeys.IMAGE_OPACITY] = KeyboardPreferences.DEFAULT.imageOpacity
            preferences[PreferencesKeys.IMAGE_BLUR_RADIUS] = KeyboardPreferences.DEFAULT.imageBlurRadius
            preferences[PreferencesKeys.IMAGE_BRIGHTNESS] = KeyboardPreferences.DEFAULT.imageBrightness
            preferences.remove(PreferencesKeys.IMAGE_OVERLAY_COLOR)
            preferences[PreferencesKeys.IMAGE_OVERLAY_OPACITY] = KeyboardPreferences.DEFAULT.imageOverlayOpacity
        }
    }

    suspend fun resetToDefaults() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }

    // TODO: Implement updateOneHandedMode in UI when one-handed mode is fully implemented
    suspend fun updateOneHandedMode(mode: OneHandedMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONE_HANDED_MODE] = mode.name
        }
    }
}
