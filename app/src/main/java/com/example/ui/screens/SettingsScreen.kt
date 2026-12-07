package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppBackgroundPreset
import com.example.data.AppThemeMode
import com.example.data.DisplayScaleMode
import com.example.data.LiquidGlassConfig
import com.example.data.LivingPodUiState
import com.example.ui.components.LiquidGlassColorWheel
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.liquidGlassLensOverlay
import com.example.ui.theme.LocalLayoutMetrics
import com.example.ui.theme.liquidGlassPrismColors
import com.example.ui.theme.liquidGlassTintColor
import java.io.File

@Composable
fun SettingsScreen(
    uiState: LivingPodUiState,
    onBack: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdateLiquidGlass: (LiquidGlassConfig) -> Unit,
    onResetLiquidGlass: () -> Unit,
    onSelectBackgroundPreset: (AppBackgroundPreset) -> Unit = {},
    onPickGalleryBackground: () -> Unit = {},
    onSetBackgroundBlur: (Float) -> Unit = {},
    onOpenMediaAppPicker: () -> Unit,
    onSetDisplayScaleMode: (DisplayScaleMode) -> Unit,
    onSaveRoomName: (String) -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onOpenDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val metrics = LocalLayoutMetrics.current
    var roomName by rememberSaveable { mutableStateOf(prefs.roomName) }

    LaunchedEffect(prefs.roomName) {
        roomName = prefs.roomName
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = metrics.screenHorizontalPadding,
                vertical = metrics.screenVerticalPadding
            )
            .testTag("settings_screen")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        ) {
            // Top bar with Back arrow and Settings title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = hubGlassCardColor(),
                        border = hubGlassBorder(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .liquidGlassLensOverlay(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = onOpenDevices,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("settings_open_devices_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Devices,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.nav_devices),
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 1. Theme Selection (Obsidian / Material You / iOS 27 Liquid Glass)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = hubGlassCardColor(),
                border = hubGlassBorder(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .liquidGlassLensOverlay()
                        .padding(metrics.cardPadding)
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_section),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ThemeModeOptionCard(
                            title = stringResource(R.string.theme_obsidian),
                            icon = Icons.Default.DarkMode,
                            selected = prefs.themeMode == AppThemeMode.OBSIDIAN,
                            swatchColors = listOf(Color(0xFF0A0D13), Color(0xFFFFB26B)),
                            onClick = { onSelectThemeMode(AppThemeMode.OBSIDIAN) },
                            testTag = "theme_option_obsidian",
                            modifier = Modifier.weight(1f)
                        )
                        ThemeModeOptionCard(
                            title = stringResource(R.string.theme_material_you),
                            icon = Icons.Default.Palette,
                            selected = prefs.themeMode == AppThemeMode.MATERIAL_YOU,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                            swatchColors = listOf(Color(0xFF4F378B), Color(0xFFD0BCFF)),
                            onClick = { onSelectThemeMode(AppThemeMode.MATERIAL_YOU) },
                            testTag = "theme_option_material_you",
                            modifier = Modifier.weight(1f)
                        )
                        ThemeModeOptionCard(
                            title = stringResource(R.string.theme_liquid_glass),
                            icon = Icons.Default.WaterDrop,
                            selected = prefs.themeMode == AppThemeMode.LIQUID_GLASS,
                            swatchColors = listOf(
                                liquidGlassTintColor(prefs.liquidGlass),
                                liquidGlassPrismColors(prefs.liquidGlass).third
                            ),
                            onClick = { onSelectThemeMode(AppThemeMode.LIQUID_GLASS) },
                            testTag = "theme_option_liquid_glass",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = prefs.themeMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. iOS 27 Liquid Glass Studio (Color Wheel Tint + Depth, Refraction, Blur, Specularity, Tint Vibrancy)
            AnimatedVisibility(
                visible = prefs.themeMode == AppThemeMode.LIQUID_GLASS,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                LiquidGlassStudioCard(
                    config = prefs.liquidGlass,
                    onUpdate = onUpdateLiquidGlass,
                    onReset = onResetLiquidGlass
                )
            }

            // 3. App Background & Wallpaper (Presets + Gallery Photo Picker)
            BackgroundPickerCard(
                selectedPreset = prefs.backgroundPreset,
                customBackgroundPath = prefs.customBackgroundPath,
                backgroundBlur = prefs.backgroundBlur,
                onSelectPreset = onSelectBackgroundPreset,
                onPickGallery = onPickGalleryBackground,
                onSetBlur = onSetBackgroundBlur
            )

            // 4. Phone Media Player Controlled Apps
            Surface(
                shape = MaterialTheme.shapes.large,
                color = hubGlassCardColor(),
                border = hubGlassBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .liquidGlassLensOverlay()
                        .padding(metrics.cardPadding)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LibraryMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_media_section),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val selectedSummary = if (prefs.controlledMediaApps.isEmpty()) {
                                stringResource(R.string.media_apps_all_auto)
                            } else {
                                val names = uiState.installedMediaApps
                                    .filter { it.packageName in prefs.controlledMediaApps }
                                    .map { it.label }
                                if (names.isNotEmpty()) {
                                    names.joinToString(", ")
                                } else {
                                    "${prefs.controlledMediaApps.size} app(s) selected"
                                }
                            }
                            Text(
                                text = selectedSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onOpenMediaAppPicker,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_choose_media_apps_button")
                    ) {
                        Text(
                            text = stringResource(R.string.settings_choose_media_apps),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = stringResource(R.string.media_apps_broadcast_tip),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 5. Screen DPI & Display Scale
            Surface(
                shape = MaterialTheme.shapes.large,
                color = hubGlassCardColor(),
                border = hubGlassBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .liquidGlassLensOverlay()
                        .padding(metrics.cardPadding)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.devices_display_dpi_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${metrics.detectedDpi} dpi (${metrics.dpiBucket}) • ${metrics.smallestWidthDp}dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = prefs.displayScaleMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DisplayScaleMode.entries.forEach { mode ->
                            val selected = prefs.displayScaleMode == mode
                            Surface(
                                onClick = { onSetDisplayScaleMode(mode) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_dpi_mode_${mode.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Smart Display Pod Options
            Surface(
                shape = MaterialTheme.shapes.large,
                color = hubGlassCardColor(),
                border = hubGlassBorder(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .liquidGlassLensOverlay()
                        .padding(metrics.cardPadding)
                ) {
                    Text(
                        text = stringResource(R.string.devices_display_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = roomName,
                            onValueChange = { roomName = it },
                            label = { Text(stringResource(R.string.devices_room_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_room_name_input")
                        )
                        Button(
                            onClick = { onSaveRoomName(roomName) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("settings_save_room_button")
                        ) {
                            Text(
                                text = stringResource(R.string.devices_save),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.devices_keep_screen_on),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.keepScreenOn,
                            onCheckedChange = { onToggleKeepScreenOn() },
                            modifier = Modifier.testTag("settings_keep_awake_switch")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.devices_24h_clock),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.use24HourClock,
                            onCheckedChange = onSetUse24HourClock,
                            modifier = Modifier.testTag("settings_24h_clock_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 16.dp))
        }
    }
}

@Composable
private fun BackgroundPickerCard(
    selectedPreset: AppBackgroundPreset,
    customBackgroundPath: String,
    backgroundBlur: Float,
    onSelectPreset: (AppBackgroundPreset) -> Unit,
    onPickGallery: () -> Unit,
    onSetBlur: (Float) -> Unit
) {
    val metrics = LocalLayoutMetrics.current
    val hasGalleryFile = remember(customBackgroundPath) {
        customBackgroundPath.isNotBlank() && File(customBackgroundPath).exists()
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_background_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .liquidGlassLensOverlay()
                .padding(metrics.cardPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_background_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                OutlinedButton(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("settings_pick_gallery_bg_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Gallery",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Preset & Gallery visual thumbnail strip
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                AppBackgroundPreset.entries.forEach { preset ->
                    val isSelected = selectedPreset == preset
                    BackgroundPresetTile(
                        preset = preset,
                        customBackgroundPath = customBackgroundPath,
                        hasGalleryFile = hasGalleryFile,
                        selected = isSelected,
                        onClick = {
                            if (preset == AppBackgroundPreset.GALLERY && !hasGalleryFile) {
                                onPickGallery()
                            } else {
                                onSelectPreset(preset)
                            }
                        }
                    )
                }
            }

            GlassParameterSlider(
                label = stringResource(R.string.settings_background_blur),
                value = backgroundBlur,
                onValueChange = onSetBlur,
                testTag = "settings_bg_blur_slider"
            )
        }
    }
}

@Composable
private fun BackgroundPresetTile(
    preset: AppBackgroundPreset,
    customBackgroundPath: String,
    hasGalleryFile: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .width(86.dp)
            .height(106.dp)
            .testTag("bg_preset_${preset.name.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (preset) {
                AppBackgroundPreset.LIQUID_AURORA -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_bg_liquid_aurora_1796618515314),
                        contentDescription = preset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AppBackgroundPreset.PRISM_OCEAN -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_bg_prism_ocean_1796618516130),
                        contentDescription = preset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AppBackgroundPreset.COSMIC_WAVES -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_ambient_waves_1796605991317),
                        contentDescription = preset.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AppBackgroundPreset.SUNSET_SILK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1F0A2D), Color(0xFFFF6E6C), Color(0xFFFFB86C))
                                )
                            )
                    )
                }
                AppBackgroundPreset.EMERALD_GLASS -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF061B24), Color(0xFF2EE6B8), Color(0xFF38B6FF))
                                )
                            )
                    )
                }
                AppBackgroundPreset.GALLERY -> {
                    if (hasGalleryFile) {
                        AsyncImage(
                            model = File(customBackgroundPath),
                            contentDescription = preset.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = preset.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
                AppBackgroundPreset.AUTO_THEME -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                )
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = preset.label,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ThemeModeOptionCard(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    swatchColors: List<Color>,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .height(104.dp)
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(swatchColors))
            ) {
                Icon(
                    imageVector = if (selected) Icons.Default.Check else icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LiquidGlassStudioCard(
    config: LiquidGlassConfig,
    onUpdate: (LiquidGlassConfig) -> Unit,
    onReset: () -> Unit
) {
    val metrics = LocalLayoutMetrics.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.primary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("liquid_glass_studio_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .liquidGlassLensOverlay()
                .padding(metrics.cardPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.liquid_glass_studio_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("liquid_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.liquid_glass_reset))
                }
            }

            // Interactive Live Liquid Glass Optical Preview reacting to Color Wheel + Sliders
            LiquidGlassLivePreview(config = config)

            // Interactive HSV Color Wheel for Glass Tint
            LiquidGlassColorWheel(
                hue = config.tintHue,
                saturation = config.tintSaturation,
                onColorSelected = { newHue, newSat ->
                    onUpdate(config.copy(tintHue = newHue, tintSaturation = newSat))
                }
            )

            GlassParameterSlider(
                label = stringResource(R.string.liquid_glass_depth),
                value = config.depth,
                onValueChange = { onUpdate(config.copy(depth = it)) },
                testTag = "liquid_slider_depth"
            )
            GlassParameterSlider(
                label = stringResource(R.string.liquid_glass_refraction),
                value = config.refraction,
                onValueChange = { onUpdate(config.copy(refraction = it)) },
                testTag = "liquid_slider_refraction"
            )
            GlassParameterSlider(
                label = stringResource(R.string.liquid_glass_blur),
                value = config.blur,
                onValueChange = { onUpdate(config.copy(blur = it)) },
                testTag = "liquid_slider_blur"
            )
            GlassParameterSlider(
                label = stringResource(R.string.liquid_glass_specularity),
                value = config.specularity,
                onValueChange = { onUpdate(config.copy(specularity = it)) },
                testTag = "liquid_slider_specularity"
            )
            GlassParameterSlider(
                label = stringResource(R.string.liquid_glass_tint),
                value = config.tintStrength,
                onValueChange = { onUpdate(config.copy(tintStrength = it)) },
                testTag = "liquid_slider_tint"
            )
        }
    }
}

@Composable
private fun LiquidGlassLivePreview(config: LiquidGlassConfig) {
    val previewShape = RoundedCornerShape(24.dp)
    val (tintPrimary, prismCool, prismWarm) = remember(config) { liquidGlassPrismColors(config) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(previewShape)
            .background(Color(0xFF050B18))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_bg_liquid_aurora_1796618515314),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur((2f + config.blur * 16f).dp)
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur((4f + config.blur * 12f).dp)
        ) {
            drawCircle(
                color = tintPrimary.copy(alpha = 0.42f + config.tintStrength * 0.42f),
                radius = size.height * 0.65f,
                center = Offset(size.width * 0.22f, size.height * 0.35f)
            )
            drawCircle(
                color = prismWarm.copy(alpha = 0.38f + config.refraction * 0.40f),
                radius = size.height * 0.68f,
                center = Offset(size.width * 0.78f, size.height * 0.58f)
            )
            drawCircle(
                color = prismCool.copy(alpha = 0.34f + config.tintStrength * 0.35f),
                radius = size.height * 0.45f,
                center = Offset(size.width * 0.52f, size.height * 0.85f)
            )
        }

        // Foreground Liquid Glass Sculpted Pill Slab
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            border = BorderStroke(
                width = (1.1f + config.depth * 1.1f).dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.35f + config.specularity * 0.58f).coerceIn(0.28f, 0.96f)),
                        prismCool.copy(alpha = (0.24f + config.refraction * 0.65f).coerceIn(0.20f, 0.90f)),
                        prismWarm.copy(alpha = (0.18f + config.refraction * 0.58f).coerceIn(0.14f, 0.80f)),
                        Color.White.copy(alpha = (0.16f + config.depth * 0.30f).coerceIn(0.12f, 0.52f))
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(66.dp)
        ) {
            val lensTint = lerp(Color(0xFF0A1424), tintPrimary, 0.18f + config.tintStrength * 0.45f)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = (0.14f + config.specularity * 0.28f).coerceIn(0.10f, 0.44f)),
                            0.46f to lensTint.copy(alpha = (0.16f + config.depth * 0.40f).coerceIn(0.14f, 0.62f)),
                            1.0f to lerp(lensTint, prismWarm, config.refraction * 0.35f)
                                .copy(alpha = (0.18f + config.tintStrength * 0.32f).coerceIn(0.14f, 0.56f))
                        )
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.WaterDrop,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Liquid Glass Lens",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassParameterSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(value * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}
