package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BuiltInQuickToggleIds
import com.example.data.ControlCenterCardIds
import com.example.data.CustomQuickToggle
import com.example.data.CustomizablePage
import com.example.data.HubNotificationCategory
import com.example.data.HubNotificationItem
import com.example.data.InstalledMediaApp
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.system.QuickSettingsController
import com.example.ui.components.CustomQuickToggleDialog
import com.example.ui.components.CustomizeLayoutIconButton
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.accentForCustomToggle
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.iconForCustomToggle
import com.example.ui.components.liquidGlassLensOverlay
import com.example.ui.theme.LocalLayoutMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ControlCenterScreen(
    uiState: LivingPodUiState,
    onBack: () -> Unit,
    onRefreshSystemState: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleMediaMute: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onLaunchOtherApp: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenWidgets: () -> Unit,
    onAddCustomToggle: (CustomQuickToggle) -> Unit = {},
    onRemoveCustomToggle: (String) -> Unit = {},
    onToggleBuiltInVisibility: (String) -> Unit = {},
    onExecuteCustomToggle: (CustomQuickToggle) -> Unit = {},
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val metrics = LocalLayoutMetrics.current
    val quick = uiState.quickSystemState
    val layout = uiState.preferences.layoutFor(CustomizablePage.CONTROL_CENTER)
    val visibleSections = remember(layout) { layout.visibleOrderedIds() }
    val hiddenBuiltIns = uiState.preferences.hiddenBuiltInQuickToggles

    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }
    var showAddToggleDialog by rememberSaveable { mutableStateOf(false) }
    var editTogglesMode by rememberSaveable { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp
        val tileColumns = if (isWide) 4 else 2

        Column(
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = metrics.screenHorizontalPadding,
                    vertical = metrics.screenVerticalPadding
                )
        ) {
            // Top bar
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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("control_center_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.control_center_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.control_center_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CustomizeLayoutIconButton(
                        onClick = { showLayoutCustomizer = true },
                        testTag = "control_center_customize_layout_button",
                        size = 42.dp
                    )
                    IconButton(
                        onClick = onRefreshSystemState,
                        modifier = Modifier.testTag("control_center_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            visibleSections.forEach { sectionId ->
                when (sectionId) {
                    ControlCenterCardIds.QUICK_SETTINGS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.control_center_quick_settings),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { editTogglesMode = !editTogglesMode },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("qs_edit_toggles_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (editTogglesMode) "Done" else stringResource(R.string.qs_edit_toggles),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    Button(
                                        onClick = { showAddToggleDialog = true },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("qs_add_custom_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.qs_add_custom_toggle),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            val builtInTiles = listOf(
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.WIFI,
                                    title = stringResource(R.string.qs_wifi),
                                    subtitle = quick.wifiLabel,
                                    icon = if (quick.wifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                                    active = quick.wifiConnected,
                                    accent = MaterialTheme.colorScheme.primary,
                                    isCustom = false,
                                    onClick = { QuickSettingsController.openWifiPanel(context) }
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.BLUETOOTH,
                                    title = stringResource(R.string.qs_bluetooth),
                                    subtitle = if (quick.bluetoothEnabled) "On" else "Tap to manage",
                                    icon = Icons.Default.Bluetooth,
                                    active = quick.bluetoothEnabled,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    isCustom = false,
                                    onClick = { QuickSettingsController.openBluetoothSettings(context) }
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.FLASHLIGHT,
                                    title = stringResource(R.string.qs_flashlight),
                                    subtitle = when {
                                        !quick.flashlightAvailable -> "Unavailable"
                                        quick.flashlightOn -> "On"
                                        else -> "Off"
                                    },
                                    icon = if (quick.flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                    active = quick.flashlightOn,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    isCustom = false,
                                    onClick = onToggleFlashlight
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.SOUND,
                                    title = stringResource(R.string.qs_sound),
                                    subtitle = if (quick.mediaMuted) "Muted" else "Active",
                                    icon = if (quick.mediaMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    active = !quick.mediaMuted,
                                    accent = MaterialTheme.colorScheme.primary,
                                    isCustom = false,
                                    onClick = onToggleMediaMute
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.DOCK_AWAKE,
                                    title = stringResource(R.string.qs_awake),
                                    subtitle = if (uiState.preferences.keepScreenOn) "Always On" else "Auto Sleep",
                                    icon = Icons.Default.LightMode,
                                    active = uiState.preferences.keepScreenOn,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    isCustom = false,
                                    onClick = onToggleKeepScreenOn
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.DND,
                                    title = stringResource(R.string.qs_dnd),
                                    subtitle = "Focus & alerts",
                                    icon = Icons.Default.DoNotDisturbOn,
                                    active = false,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    isCustom = false,
                                    onClick = { QuickSettingsController.openDndSettings(context) }
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.CAST,
                                    title = stringResource(R.string.qs_cast),
                                    subtitle = "Wireless display",
                                    icon = Icons.Default.Cast,
                                    active = false,
                                    accent = MaterialTheme.colorScheme.primary,
                                    isCustom = false,
                                    onClick = { QuickSettingsController.openCastSettings(context) }
                                ),
                                QuickToggleSpec(
                                    id = BuiltInQuickToggleIds.BATTERY_SAVER,
                                    title = stringResource(R.string.qs_battery_saver),
                                    subtitle = "${uiState.batteryState.levelPercent}% battery",
                                    icon = Icons.Default.BatterySaver,
                                    active = false,
                                    accent = MaterialTheme.colorScheme.secondary,
                                    isCustom = false,
                                    onClick = { QuickSettingsController.openBatterySaverSettings(context) }
                                )
                            ).filter { it.id !in hiddenBuiltIns }

                            val customTiles = uiState.preferences.customQuickToggles.map { custom ->
                                QuickToggleSpec(
                                    id = custom.id,
                                    title = custom.label,
                                    subtitle = custom.subtitle.ifBlank { custom.actionType.label },
                                    icon = iconForCustomToggle(custom.icon),
                                    active = false,
                                    accent = accentForCustomToggle(custom.accent),
                                    isCustom = true,
                                    onClick = { onExecuteCustomToggle(custom) }
                                )
                            }

                            val allVisibleTiles = builtInTiles + customTiles

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                allVisibleTiles.chunked(tileColumns).forEach { rowTiles ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        rowTiles.forEach { spec ->
                                            QuickSettingsTile(
                                                spec = spec,
                                                editMode = editTogglesMode,
                                                onEditAction = {
                                                    if (spec.isCustom) {
                                                        onRemoveCustomToggle(spec.id)
                                                    } else {
                                                        onToggleBuiltInVisibility(spec.id)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(tileColumns - rowTiles.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            // In Edit Mode, show hidden built-in toggles so the user can restore them in 1 tap
                            if (editTogglesMode && hiddenBuiltIns.isNotEmpty()) {
                                val hiddenPairs = BuiltInQuickToggleIds.ALL.filter { it.first in hiddenBuiltIns }
                                if (hiddenPairs.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = hubGlassCardColor(),
                                        border = hubGlassBorder(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Hidden System Toggles (Tap to Restore)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(hiddenPairs, key = { it.first }) { (id, name) ->
                                                    Surface(
                                                        onClick = { onToggleBuiltInVisibility(id) },
                                                        shape = RoundedCornerShape(50),
                                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                                        modifier = Modifier
                                                            .height(36.dp)
                                                            .testTag("qs_restore_tile_$id")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier.padding(horizontal = 12.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Add,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = name,
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ControlCenterCardIds.BRIGHTNESS -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = hubGlassCardColor(),
                            border = hubGlassBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassLensOverlay(24.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(metrics.cardPadding)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.BrightnessHigh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.qs_brightness),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${(quick.screenBrightness * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        OutlinedButton(
                                            onClick = { QuickSettingsController.openDisplaySettings(context) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            modifier = Modifier.height(38.dp)
                                        ) {
                                            Text("Display", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                Slider(
                                    value = quick.screenBrightness,
                                    onValueChange = onBrightnessChange,
                                    valueRange = 0.12f..1f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MaterialTheme.colorScheme.primary,
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("control_center_brightness_slider")
                                )
                            }
                        }
                    }

                    ControlCenterCardIds.APP_SHORTCUTS -> {
                        OtherAppShortcutsCard(
                            apps = uiState.installedMediaApps,
                            onLaunchApp = onLaunchOtherApp,
                            onOpenVolumePanel = { QuickSettingsController.openVolumePanel(context) },
                            onOpenAppNotifications = { QuickSettingsController.openAppNotificationsSettings(context) },
                            onOpenWidgets = onOpenWidgets
                        )
                    }

                    ControlCenterCardIds.NOTIFICATIONS -> {
                        RecentNotificationsSection(
                            notifications = uiState.recentNotifications,
                            onOpenSystemHistory = { QuickSettingsController.openNotificationHistory(context) },
                            onDismissItem = onDismissNotification,
                            onClearAll = onClearAllNotifications
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 16.dp))
        }
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.CONTROL_CENTER,
            currentConfig = layout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }

    if (showAddToggleDialog) {
        CustomQuickToggleDialog(
            installedApps = uiState.installedMediaApps,
            onSaveToggle = onAddCustomToggle,
            onDismiss = { showAddToggleDialog = false }
        )
    }
}

private data class QuickToggleSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val active: Boolean,
    val accent: Color,
    val isCustom: Boolean,
    val onClick: () -> Unit
)

@Composable
private fun QuickSettingsTile(
    spec: QuickToggleSpec,
    editMode: Boolean,
    onEditAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalLayoutMetrics.current
    val activeBg = spec.accent.copy(alpha = 0.24f)
    val tileHeight = (94f * metrics.buttonScale).coerceIn(86f, 106f).dp
    val iconBadgeSize = (38f * metrics.buttonScale).coerceIn(34f, 42f).dp

    Surface(
        onClick = if (editMode) onEditAction else spec.onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (spec.active) activeBg else hubGlassCardColor(),
        border = hubGlassBorder(if (spec.active || spec.isCustom) spec.accent else null),
        modifier = modifier
            .height(tileHeight)
            .liquidGlassLensOverlay(22.dp)
            .testTag("qs_tile_${spec.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(iconBadgeSize)
                        .clip(CircleShape)
                        .background(
                            if (spec.active) spec.accent
                            else if (spec.isCustom) spec.accent.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = when {
                            spec.active -> MaterialTheme.colorScheme.onPrimary
                            spec.isCustom -> spec.accent
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (spec.active || spec.isCustom) spec.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (editMode) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .testTag("qs_edit_action_${spec.id}")
                ) {
                    Icon(
                        imageVector = if (spec.isCustom) Icons.Default.Delete else Icons.Default.VisibilityOff,
                        contentDescription = if (spec.isCustom) "Delete toggle" else "Hide toggle",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OtherAppShortcutsCard(
    apps: List<InstalledMediaApp>,
    onLaunchApp: (String) -> Unit,
    onOpenVolumePanel: () -> Unit,
    onOpenAppNotifications: () -> Unit,
    onOpenWidgets: () -> Unit
) {
    val metrics = LocalLayoutMetrics.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(metrics.cardPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.control_center_app_toggles),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Jump to apps, system volume, or app notification controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (apps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(apps.take(12), key = { it.packageName }) { app ->
                        val bmp = remember(app.iconBitmap) { app.iconBitmap?.asImageBitmap() }
                        Surface(
                            onClick = { onLaunchApp(app.packageName) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = hubGlassBorder(),
                            modifier = Modifier
                                .width(86.dp)
                                .height(82.dp)
                                .testTag("qs_other_app_${app.packageName}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                            ) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = app.label,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenVolumePanel,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("qs_volume_panel_button")
                ) {
                    Text("Volume Panel", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenAppNotifications,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("qs_app_notifications_button")
                ) {
                    Text("App Alerts", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenWidgets,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("qs_widgets_shortcut_button")
                ) {
                    Text("App Widgets", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun RecentNotificationsSection(
    notifications: List<HubNotificationItem>,
    onOpenSystemHistory: () -> Unit,
    onDismissItem: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val metrics = LocalLayoutMetrics.current
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(metrics.cardPadding)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.control_center_recent_notifications),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (notifications.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearAll,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("control_center_clear_all_button")
                    ) {
                        Text(stringResource(R.string.control_center_clear_all), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Button(
                onClick = onOpenSystemHistory,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("control_center_system_notifications_button")
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.control_center_open_system_history),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }

            if (notifications.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(R.string.control_center_empty_notifications),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    notifications.forEach { item ->
                        val (icon, tint) = when (item.category) {
                            HubNotificationCategory.XBOX -> Icons.Default.SportsEsports to MaterialTheme.colorScheme.secondary
                            HubNotificationCategory.DEVICE -> Icons.Default.Tv to MaterialTheme.colorScheme.tertiary
                            HubNotificationCategory.MEDIA -> Icons.Default.MusicNote to MaterialTheme.colorScheme.primary
                            HubNotificationCategory.DOWNLOAD -> Icons.Default.DownloadDone to MaterialTheme.colorScheme.secondary
                            HubNotificationCategory.SYSTEM -> Icons.Default.Notifications to MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = hubGlassBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notification_item_${item.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.18f))
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = timeFormatter.format(Date(item.timestampMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDismissItem(item.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss notification",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
