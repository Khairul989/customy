package com.customkeyboard.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.customkeyboard.data.preferences.ImageScaleMode
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.data.preferences.PreferencesRepository
import com.customkeyboard.data.preferences.ThemeMode
import com.customkeyboard.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PreferencesRepository(application.applicationContext)

    val preferences: StateFlow<KeyboardPreferences> = repository.keyboardPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = KeyboardPreferences.DEFAULT
        )

    fun updateKeyHeight(height: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateKeyHeight(height)
        }
    }

    fun updateKeyboardPadding(padding: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateKeyboardPadding(padding)
        }
    }

    fun updateHapticFeedback(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateHapticFeedback(enabled)
        }
    }

    fun updateKeyPressSound(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateKeyPressSound(enabled)
        }
    }

    fun updateThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateThemeMode(themeMode)
        }
    }

    fun handleImageSelection(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            if (ImageUtils.isValidImageUri(getApplication(), uri)) {
                val compressedUri = ImageUtils.compressImageIfNeeded(getApplication(), uri)
                val finalUri = compressedUri ?: uri
                repository.updateBackgroundImageUri(finalUri.toString())
            }
        }
    }

    fun updateImageScaleMode(scaleMode: ImageScaleMode) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateImageScaleMode(scaleMode)
        }
    }

    fun updateImageOpacity(opacity: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateImageOpacity(opacity)
        }
    }

    fun updateImageBlurRadius(blurRadius: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateImageBlurRadius(blurRadius)
        }
    }

    fun updateImageBrightness(brightness: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateImageBrightness(brightness)
        }
    }

    fun updateDoubleSpacePeriod(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateDoubleSpacePeriod(enabled)
        }
    }

    fun updateImageOverlay(color: Int?, opacity: Float) {
        viewModelScope.launch(Dispatchers.Default) {
            repository.updateImageOverlay(color, opacity)
        }
    }

    fun clearBackgroundImage() {
        viewModelScope.launch(Dispatchers.Default) {
            repository.clearBackgroundImage()
            ImageUtils.clearCachedImages(getApplication())
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch(Dispatchers.Default) {
            repository.resetToDefaults()
            ImageUtils.clearCachedImages(getApplication())
        }
    }
}
