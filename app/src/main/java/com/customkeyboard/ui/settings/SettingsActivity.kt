package com.customkeyboard.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.customkeyboard.data.preferences.ImageScaleMode
import com.customkeyboard.data.preferences.KeyboardPreferences
import com.customkeyboard.data.preferences.ThemeMode
import com.customkeyboard.ui.theme.KeyboardTheme
import com.customkeyboard.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: SettingsViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            KeyboardTheme(
                darkTheme = when (preferences.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM_DEFAULT -> androidx.compose.foundation.isSystemInDarkTheme()
                }
            ) {
                SettingsScreen(
                    preferences = preferences,
                    onKeyHeightChange = viewModel::updateKeyHeight,
                    onKeyboardPaddingChange = viewModel::updateKeyboardPadding,
                    onHapticFeedbackChange = viewModel::updateHapticFeedback,
                    onKeyPressSoundChange = viewModel::updateKeyPressSound,
                    onThemeModeChange = viewModel::updateThemeMode,
                    onDoubleSpacePeriodChange = viewModel::updateDoubleSpacePeriod,
                    onImageSelected = viewModel::handleImageSelection,
                    onImageScaleModeChange = viewModel::updateImageScaleMode,
                    onImageOpacityChange = viewModel::updateImageOpacity,
                    onImageBlurChange = viewModel::updateImageBlurRadius,
                    onImageBrightnessChange = viewModel::updateImageBrightness,
                    onClearBackground = viewModel::clearBackgroundImage,
                    onResetToDefaults = viewModel::resetToDefaults,
                    onNavigateBack = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: KeyboardPreferences,
    onKeyHeightChange: (Float) -> Unit,
    onKeyboardPaddingChange: (Float) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onKeyPressSoundChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDoubleSpacePeriodChange: (Boolean) -> Unit,
    onImageSelected: (Uri) -> Unit,
    onImageScaleModeChange: (ImageScaleMode) -> Unit,
    onImageOpacityChange: (Float) -> Unit,
    onImageBlurChange: (Float) -> Unit,
    onImageBrightnessChange: (Float) -> Unit,
    onClearBackground: () -> Unit,
    onResetToDefaults: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            showPermissionDialog = true
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onImageSelected(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Keyboard Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Navigate back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Appearance Section
            SettingsSection(title = "Appearance") {
                ThemeSelector(
                    selectedTheme = preferences.themeMode,
                    onThemeSelected = onThemeModeChange
                )
            }

            Divider()

            // Key Dimensions Section
            SettingsSection(title = "Key Dimensions") {
                SliderSetting(
                    label = "Key Height",
                    value = preferences.keyHeight,
                    valueRange = KeyboardPreferences.MIN_KEY_HEIGHT..KeyboardPreferences.MAX_KEY_HEIGHT,
                    onValueChange = onKeyHeightChange,
                    valueText = "${preferences.keyHeight.roundToInt()}dp"
                )

                Spacer(modifier = Modifier.height(16.dp))

                SliderSetting(
                    label = "Keyboard Padding",
                    value = preferences.keyboardPadding,
                    valueRange = KeyboardPreferences.MIN_KEYBOARD_PADDING..KeyboardPreferences.MAX_KEYBOARD_PADDING,
                    onValueChange = onKeyboardPaddingChange,
                    valueText = "${preferences.keyboardPadding.roundToInt()}dp"
                )
            }

            Divider()

            // Feedback Section
            SettingsSection(title = "Feedback") {
                SwitchSetting(
                    label = "Haptic Feedback",
                    description = "Vibrate when pressing keys",
                    checked = preferences.hapticFeedback,
                    onCheckedChange = onHapticFeedbackChange
                )

                Spacer(modifier = Modifier.height(8.dp))

                SwitchSetting(
                    label = "Key Press Sound",
                    description = "Play sound when pressing keys",
                    checked = preferences.keyPressSound,
                    onCheckedChange = onKeyPressSoundChange
                )
            }

            Divider()

            // Keyboard Features Section
            SettingsSection(title = "Keyboard Features") {
                SwitchSetting(
                    label = "Double-Space Period",
                    description = "Insert period when tapping space twice",
                    checked = preferences.doubleSpacePeriodEnabled,
                    onCheckedChange = onDoubleSpacePeriodChange
                )
            }

            Divider()

            // Background Image Section
            SettingsSection(title = "Background Image") {
                BackgroundImageSettings(
                    preferences = preferences,
                    onImageSelected = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            permission
                        ) == PackageManager.PERMISSION_GRANTED

                        if (hasPermission) {
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } else {
                            permissionLauncher.launch(permission)
                        }
                    },
                    onImageScaleModeChange = onImageScaleModeChange,
                    onImageOpacityChange = onImageOpacityChange,
                    onImageBlurChange = onImageBlurChange,
                    onImageBrightnessChange = onImageBrightnessChange,
                    onClearBackground = onClearBackground
                )
            }

            Divider()

            // Reset Button
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text(
                    text = "Reset to Defaults",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text("Reset to Defaults?")
            },
            text = {
                Text("This will reset all settings to their default values.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetToDefaults()
                        showResetDialog = false
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = {
                Text("Permission Required")
            },
            text = {
                Text("Storage permission is needed to select background images for your keyboard. Please grant permission in app settings.")
            },
            confirmButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundImageSettings(
    preferences: KeyboardPreferences,
    onImageSelected: () -> Unit,
    onImageScaleModeChange: (ImageScaleMode) -> Unit,
    onImageOpacityChange: (Float) -> Unit,
    onImageBlurChange: (Float) -> Unit,
    onImageBrightnessChange: (Float) -> Unit,
    onClearBackground: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Image Preview
        if (preferences.backgroundImageUri != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                var imageLoadError by remember { mutableStateOf(false) }

                if (imageLoadError) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Image not found", color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    AsyncImage(
                        model = preferences.backgroundImageUri,
                        contentDescription = "Background preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = when (preferences.imageScaleMode) {
                            ImageScaleMode.FILL -> ContentScale.FillBounds
                            ImageScaleMode.FIT -> ContentScale.Fit
                            ImageScaleMode.CENTER_CROP -> ContentScale.Crop
                        },
                        onError = { imageLoadError = true }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "No image",
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No background image",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Select/Remove buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onImageSelected,
                modifier = Modifier.weight(1f)
            ) {
                Text("Select Image")
            }

            if (preferences.backgroundImageUri != null) {
                OutlinedButton(
                    onClick = onClearBackground,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Remove Image")
                }
            }
        }

        // Scale mode selector
        if (preferences.backgroundImageUri != null) {
            Text(
                text = "Scale Mode",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ImageScaleMode.values().forEach { mode ->
                    FilterChip(
                        selected = preferences.imageScaleMode == mode,
                        onClick = { onImageScaleModeChange(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ImageScaleMode.FILL -> "Fill"
                                    ImageScaleMode.FIT -> "Fit"
                                    ImageScaleMode.CENTER_CROP -> "Crop"
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Opacity slider
            SliderSetting(
                label = "Opacity",
                value = preferences.imageOpacity,
                valueRange = KeyboardPreferences.MIN_IMAGE_OPACITY..KeyboardPreferences.MAX_IMAGE_OPACITY,
                onValueChange = onImageOpacityChange,
                valueText = "${(preferences.imageOpacity * 100).roundToInt()}%"
            )

            // Blur slider
            SliderSetting(
                label = "Blur",
                value = preferences.imageBlurRadius,
                valueRange = KeyboardPreferences.MIN_BLUR_RADIUS..KeyboardPreferences.MAX_BLUR_RADIUS,
                onValueChange = onImageBlurChange,
                valueText = preferences.imageBlurRadius.roundToInt().toString()
            )

            // Brightness slider
            SliderSetting(
                label = "Brightness",
                value = preferences.imageBrightness,
                valueRange = KeyboardPreferences.MIN_BRIGHTNESS..KeyboardPreferences.MAX_BRIGHTNESS,
                onValueChange = onImageBrightnessChange,
                valueText = "${(preferences.imageBrightness * 100).roundToInt()}%"
            )
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
fun ThemeSelector(
    selectedTheme: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.values().forEach { theme ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selectedTheme == theme,
                    onClick = { onThemeSelected(theme) }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = when (theme) {
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                            ThemeMode.SYSTEM_DEFAULT -> "System Default"
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = when (theme) {
                            ThemeMode.LIGHT -> "Always use light theme"
                            ThemeMode.DARK -> "Always use dark theme"
                            ThemeMode.SYSTEM_DEFAULT -> "Follow system theme"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SliderSetting(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    valueText: String
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SwitchSetting(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
