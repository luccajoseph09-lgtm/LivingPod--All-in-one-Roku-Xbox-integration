package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CustomQuickToggle
import com.example.data.CustomQuickToggleAccent
import com.example.data.CustomQuickToggleActionType
import com.example.data.CustomQuickToggleIcon
import com.example.data.InstalledMediaApp
import java.util.UUID

fun iconForCustomToggle(icon: CustomQuickToggleIcon): ImageVector = when (icon) {
    CustomQuickToggleIcon.BOLT -> Icons.Default.Bolt
    CustomQuickToggleIcon.GAMEPAD -> Icons.Default.SportsEsports
    CustomQuickToggleIcon.TV -> Icons.Default.Tv
    CustomQuickToggleIcon.MUSIC -> Icons.Default.MusicNote
    CustomQuickToggleIcon.LIGHT -> Icons.Default.LightMode
    CustomQuickToggleIcon.DARK -> Icons.Default.DarkMode
    CustomQuickToggleIcon.WIFI -> Icons.Default.Wifi
    CustomQuickToggleIcon.BLUETOOTH -> Icons.Default.Bluetooth
    CustomQuickToggleIcon.APPS -> Icons.Default.Apps
    CustomQuickToggleIcon.HOME -> Icons.Default.Home
    CustomQuickToggleIcon.POWER -> Icons.Default.PowerSettingsNew
    CustomQuickToggleIcon.STAR -> Icons.Default.Star
    CustomQuickToggleIcon.MIC -> Icons.Default.Mic
    CustomQuickToggleIcon.VOLUME -> Icons.AutoMirrored.Filled.VolumeUp
}

@Composable
fun accentForCustomToggle(accent: CustomQuickToggleAccent): Color = when (accent) {
    CustomQuickToggleAccent.PRIMARY -> MaterialTheme.colorScheme.primary
    CustomQuickToggleAccent.SECONDARY -> MaterialTheme.colorScheme.secondary
    CustomQuickToggleAccent.TERTIARY -> MaterialTheme.colorScheme.tertiary
    CustomQuickToggleAccent.ERROR -> MaterialTheme.colorScheme.error
}

private val ROKU_KEY_PRESETS = listOf(
    "Home" to "TV Home",
    "VolumeMute" to "Mute TV",
    "VolumeUp" to "Volume +",
    "VolumeDown" to "Volume -",
    "Play" to "Play / Pause",
    "PowerOn" to "TV Power On",
    "PowerOff" to "TV Power Off",
    "InputHDMI1" to "HDMI 1",
    "InputHDMI2" to "HDMI 2",
    "InputHDMI3" to "HDMI 3",
    "InputTuner" to "Live TV"
)

private val SYSTEM_PANEL_PRESETS = listOf(
    "wifi" to "Wi-Fi Panel",
    "bluetooth" to "Bluetooth",
    "volume" to "Volume Panel",
    "display" to "Display Settings",
    "dnd" to "Do Not Disturb",
    "cast" to "Cast Screen",
    "battery" to "Battery Saver",
    "notifications" to "Notifications"
)

@Composable
fun CustomQuickToggleDialog(
    installedApps: List<InstalledMediaApp>,
    onSaveToggle: (CustomQuickToggle) -> Unit,
    onDismiss: () -> Unit
) {
    var label by rememberSaveable { mutableStateOf("") }
    var subtitle by rememberSaveable { mutableStateOf("") }
    var actionType by remember { mutableStateOf(CustomQuickToggleActionType.ROKU_KEY) }
    var payload by rememberSaveable { mutableStateOf("Home") }
    var selectedIcon by remember { mutableStateOf(CustomQuickToggleIcon.BOLT) }
    var selectedAccent by remember { mutableStateOf(CustomQuickToggleAccent.PRIMARY) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
                .heightIn(max = 620.dp)
                .testTag("custom_quick_toggle_dialog")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.qs_custom_toggle_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("custom_toggle_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Toggle Name") },
                        placeholder = { Text(stringResource(R.string.qs_custom_toggle_name_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_toggle_name_input")
                    )

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Short Subtitle (optional)") },
                        placeholder = { Text("e.g. Living Room TV") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_toggle_subtitle_input")
                    )

                    // Action Type Selector
                    Text(
                        text = "Action",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CustomQuickToggleActionType.entries) { type ->
                            val selected = actionType == type
                            Surface(
                                onClick = {
                                    actionType = type
                                    when (type) {
                                        CustomQuickToggleActionType.ROKU_KEY -> {
                                            payload = "Home"
                                            if (label.isBlank()) label = "TV Home"
                                            selectedIcon = CustomQuickToggleIcon.TV
                                        }
                                        CustomQuickToggleActionType.XBOX_WAKE -> {
                                            payload = ""
                                            if (label.isBlank()) label = "Wake Xbox"
                                            selectedIcon = CustomQuickToggleIcon.GAMEPAD
                                        }
                                        CustomQuickToggleActionType.XBOX_POWER_OFF -> {
                                            payload = ""
                                            if (label.isBlank()) label = "Xbox Off"
                                            selectedIcon = CustomQuickToggleIcon.POWER
                                        }
                                        CustomQuickToggleActionType.SCENE_PLAY_XBOX -> {
                                            payload = ""
                                            if (label.isBlank()) label = "Play Xbox"
                                            selectedIcon = CustomQuickToggleIcon.GAMEPAD
                                        }
                                        CustomQuickToggleActionType.SCENE_ALL_OFF -> {
                                            payload = ""
                                            if (label.isBlank()) label = "All Off"
                                            selectedIcon = CustomQuickToggleIcon.POWER
                                        }
                                        CustomQuickToggleActionType.AMBIENT_CLOCK -> {
                                            payload = ""
                                            if (label.isBlank()) label = "Clock"
                                            selectedIcon = CustomQuickToggleIcon.DARK
                                        }
                                        CustomQuickToggleActionType.VOICE_COMMAND -> {
                                            payload = ""
                                            if (label.isBlank()) label = "Voice"
                                            selectedIcon = CustomQuickToggleIcon.MIC
                                        }
                                        CustomQuickToggleActionType.LAUNCH_APP -> {
                                            val firstApp = installedApps.firstOrNull()
                                            payload = firstApp?.packageName.orEmpty()
                                            if (label.isBlank() && firstApp != null) label = firstApp.label
                                            selectedIcon = CustomQuickToggleIcon.APPS
                                        }
                                        CustomQuickToggleActionType.SYSTEM_SETTINGS -> {
                                            payload = "volume"
                                            if (label.isBlank()) label = "Volume"
                                            selectedIcon = CustomQuickToggleIcon.VOLUME
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("custom_toggle_action_${type.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Contextual Payload Picker
                    when (actionType) {
                        CustomQuickToggleActionType.ROKU_KEY -> {
                            Text(
                                text = "Roku Key Command",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ROKU_KEY_PRESETS) { (key, title) ->
                                    val selected = payload == key
                                    Surface(
                                        onClick = {
                                            payload = key
                                            if (label.isBlank()) label = title
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        CustomQuickToggleActionType.LAUNCH_APP -> {
                            Text(
                                text = "Choose App to Open",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (installedApps.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(installedApps.take(20), key = { it.packageName }) { app ->
                                        val selected = payload == app.packageName
                                        Surface(
                                            onClick = {
                                                payload = app.packageName
                                                label = app.label
                                                subtitle = "Open app"
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) MaterialTheme.colorScheme.secondary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                            ),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = payload,
                                    onValueChange = { payload = it },
                                    label = { Text("App Package Name") },
                                    placeholder = { Text("com.spotify.music") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        CustomQuickToggleActionType.SYSTEM_SETTINGS -> {
                            Text(
                                text = "System Panel",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SYSTEM_PANEL_PRESETS) { (key, title) ->
                                    val selected = payload == key
                                    Surface(
                                        onClick = {
                                            payload = key
                                            if (label.isBlank()) label = title
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }

                    // Icon Picker
                    Text(
                        text = "Icon",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CustomQuickToggleIcon.entries) { iconChoice ->
                            val selected = selectedIcon == iconChoice
                            val accentColor = accentForCustomToggle(selectedAccent)
                            Surface(
                                onClick = { selectedIcon = iconChoice },
                                shape = CircleShape,
                                color = if (selected) accentColor.copy(alpha = 0.24f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("custom_toggle_icon_${iconChoice.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = iconForCustomToggle(iconChoice),
                                        contentDescription = iconChoice.label,
                                        tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Accent Picker
                    Text(
                        text = "Accent Color",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CustomQuickToggleAccent.entries.forEach { accent ->
                            val selected = selectedAccent == accent
                            val swatch = accentForCustomToggle(accent)
                            Surface(
                                onClick = { selectedAccent = accent },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) swatch.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (selected) swatch else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(
                                        text = accent.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val resolvedName = label.trim().ifBlank { actionType.label }
                            val resolvedSub = subtitle.trim().ifBlank { actionType.label }
                            onSaveToggle(
                                CustomQuickToggle(
                                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                                    label = resolvedName,
                                    subtitle = resolvedSub,
                                    icon = selectedIcon,
                                    accent = selectedAccent,
                                    actionType = actionType,
                                    actionPayload = payload.trim()
                                )
                            )
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("custom_toggle_save_button")
                    ) {
                        Text(
                            text = stringResource(R.string.qs_custom_toggle_save),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
