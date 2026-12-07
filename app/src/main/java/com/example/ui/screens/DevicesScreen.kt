package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.DevicesCardIds
import com.example.data.DisplayScaleMode
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.data.RokuDevice
import com.example.data.XboxDevice
import com.example.ui.components.CustomizeLayoutIconButton
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.theme.LocalLayoutMetrics

@Composable
fun DevicesScreen(
    uiState: LivingPodUiState,
    onScanNetwork: () -> Unit,
    onSelectDiscoveredRoku: (RokuDevice) -> Unit,
    onSelectDiscoveredXbox: (XboxDevice) -> Unit,
    onSaveRoku: (ip: String, name: String) -> Unit,
    onTestRoku: (ip: String) -> Unit,
    onSaveXbox: (ip: String, name: String, liveId: String, mac: String) -> Unit,
    onTestXbox: (ip: String) -> Unit,
    onSaveRoomName: (String) -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onSetUse24HourClock: (Boolean) -> Unit,
    onSetUseMaterialYou: (Boolean) -> Unit,
    onSetDisplayScaleMode: (DisplayScaleMode) -> Unit = {},
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val metrics = LocalLayoutMetrics.current
    val layout = prefs.layoutFor(CustomizablePage.DEVICES)
    val visibleCardIds = remember(layout) { layout.visibleOrderedIds() }

    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }
    var rokuIp by rememberSaveable { mutableStateOf(prefs.rokuIp) }
    var rokuName by rememberSaveable { mutableStateOf(prefs.rokuName) }
    var xboxIp by rememberSaveable { mutableStateOf(prefs.xboxIp) }
    var xboxName by rememberSaveable { mutableStateOf(prefs.xboxName) }
    var xboxLiveId by rememberSaveable { mutableStateOf(prefs.xboxLiveId) }
    var xboxMac by rememberSaveable { mutableStateOf(prefs.xboxMac) }
    var roomName by rememberSaveable { mutableStateOf(prefs.roomName) }

    LaunchedEffect(prefs) {
        rokuIp = prefs.rokuIp
        rokuName = prefs.rokuName
        xboxIp = prefs.xboxIp
        xboxName = prefs.xboxName
        xboxLiveId = prefs.xboxLiveId
        xboxMac = prefs.xboxMac
        roomName = prefs.roomName
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = metrics.screenHorizontalPadding, vertical = metrics.screenVerticalPadding)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.devices_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                CustomizeLayoutIconButton(
                    onClick = { showLayoutCustomizer = true },
                    testTag = "devices_customize_layout_button",
                    size = 44.dp
                )
            }

            visibleCardIds.forEach { cardId ->
                when (cardId) {
                    DevicesCardIds.AUTO_DISCOVERY -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = hubGlassCardColor(),
                            border = hubGlassBorder(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Local Wi-Fi Auto-Discovery",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Finds Roku TVs via SSDP and awake Xbox consoles via UDP 5050",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Button(
                                        onClick = onScanNetwork,
                                        enabled = !uiState.isScanningNetwork,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("scan_wifi_button")
                                    ) {
                                        if (uiState.isScanningNetwork) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Scanning")
                                        } else {
                                            Icon(Icons.Default.WifiFind, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Scan")
                                        }
                                    }
                                }

                                if (uiState.discoveredRokus.isNotEmpty() || uiState.discoveredXboxes.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.discoveredRokus.forEach { device ->
                                            DiscoveredDeviceRow(
                                                title = device.name,
                                                subtitle = "Roku • ${device.ip} (${device.modelName})",
                                                isXbox = false,
                                                isSelected = device.ip == prefs.rokuIp,
                                                onClick = { onSelectDiscoveredRoku(device) },
                                                testTag = "discovered_roku_${device.ip}"
                                            )
                                        }
                                        uiState.discoveredXboxes.forEach { device ->
                                            DiscoveredDeviceRow(
                                                title = device.name,
                                                subtitle = buildString {
                                                    append("Xbox • ${device.ip}")
                                                    if (device.liveId.isNotBlank()) append(" • ${device.liveId}")
                                                },
                                                isXbox = true,
                                                isSelected = device.ip == prefs.xboxIp,
                                                onClick = { onSelectDiscoveredXbox(device) },
                                                testTag = "discovered_xbox_${device.ip}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    DevicesCardIds.ROKU_SETUP -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = hubGlassCardColor(),
                            border = hubGlassBorder(MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Tv,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.devices_roku_section),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                OutlinedTextField(
                                    value = rokuIp,
                                    onValueChange = { rokuIp = it },
                                    label = { Text(stringResource(R.string.devices_ip_label)) },
                                    placeholder = { Text("192.168.1.50") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.tertiary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("roku_ip_input")
                                )

                                OutlinedTextField(
                                    value = rokuName,
                                    onValueChange = { rokuName = it },
                                    label = { Text(stringResource(R.string.devices_name_label)) },
                                    placeholder = { Text("Living Room Roku TV") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.tertiary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("roku_name_input")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { onTestRoku(rokuIp) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("test_roku_button")
                                    ) {
                                        Text(stringResource(R.string.devices_test), textAlign = TextAlign.Center)
                                    }
                                    Button(
                                        onClick = { onSaveRoku(rokuIp, rokuName) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("save_roku_button")
                                    ) {
                                        Text(stringResource(R.string.devices_save), textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }

                    DevicesCardIds.XBOX_SETUP -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = hubGlassCardColor(),
                            border = hubGlassBorder(MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.SportsEsports,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.devices_xbox_section),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                OutlinedTextField(
                                    value = xboxIp,
                                    onValueChange = { xboxIp = it },
                                    label = { Text(stringResource(R.string.devices_ip_label)) },
                                    placeholder = { Text("192.168.1.75") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("xbox_ip_input")
                                )

                                OutlinedTextField(
                                    value = xboxLiveId,
                                    onValueChange = { xboxLiveId = it.uppercase() },
                                    label = { Text(stringResource(R.string.devices_live_id_label)) },
                                    placeholder = { Text("FD00123456789ABC") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("xbox_live_id_input")
                                )

                                OutlinedTextField(
                                    value = xboxName,
                                    onValueChange = { xboxName = it },
                                    label = { Text(stringResource(R.string.devices_name_label)) },
                                    placeholder = { Text("Xbox Series X") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("xbox_name_input")
                                )

                                OutlinedTextField(
                                    value = xboxMac,
                                    onValueChange = { xboxMac = it.uppercase() },
                                    label = { Text(stringResource(R.string.devices_mac_label)) },
                                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("xbox_mac_input")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { onTestXbox(xboxIp) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("test_xbox_button")
                                    ) {
                                        Text(stringResource(R.string.devices_test), textAlign = TextAlign.Center)
                                    }
                                    Button(
                                        onClick = { onSaveXbox(xboxIp, xboxName, xboxLiveId, xboxMac) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("save_xbox_button")
                                    ) {
                                        Text(stringResource(R.string.devices_save), textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }

                    DevicesCardIds.DOCK_DISPLAY -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = hubGlassCardColor(),
                            border = hubGlassBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.devices_display_section),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = roomName,
                                        onValueChange = { roomName = it },
                                        label = { Text(stringResource(R.string.devices_room_label)) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("room_name_input")
                                    )
                                    Button(
                                        onClick = { onSaveRoomName(roomName) },
                                        modifier = Modifier
                                            .height(52.dp)
                                            .testTag("save_room_button")
                                    ) {
                                        Text(stringResource(R.string.devices_save))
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
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = prefs.keepScreenOn,
                                        onCheckedChange = { onToggleKeepScreenOn() },
                                        modifier = Modifier.testTag("switch_keep_screen_on")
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
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = prefs.use24HourClock,
                                        onCheckedChange = onSetUse24HourClock,
                                        modifier = Modifier.testTag("switch_24h_clock")
                                    )
                                }

                                val supportsMaterialYou = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.devices_material_you),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.secondary)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.tertiary)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (supportsMaterialYou) {
                                                stringResource(R.string.devices_material_you_sub)
                                            } else {
                                                stringResource(R.string.devices_material_you_unsupported)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = prefs.useMaterialYou && supportsMaterialYou,
                                        enabled = supportsMaterialYou,
                                        onCheckedChange = onSetUseMaterialYou,
                                        modifier = Modifier.testTag("switch_material_you")
                                    )
                                }

                                // Dynamic Screen DPI & Display Scale Control
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.devices_display_dpi_title),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = prefs.displayScaleMode.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                            modifier = Modifier.testTag("screen_dpi_badge")
                                        ) {
                                            Text(
                                                text = "${metrics.detectedDpi} dpi • ${metrics.dpiBucket}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        DisplayScaleMode.entries.forEach { mode ->
                                            val selected = prefs.displayScaleMode == mode
                                            Surface(
                                                onClick = { onSetDisplayScaleMode(mode) },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("dpi_mode_${mode.name.lowercase()}")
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
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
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
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 14.dp))
        }
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.DEVICES,
            currentConfig = layout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }
}

@Composable
private fun DiscoveredDeviceRow(
    title: String,
    subtitle: String,
    isXbox: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val accent = if (isXbox) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isSelected) 0.9f else 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isXbox) Icons.Default.SportsEsports else Icons.Default.Tv,
                    contentDescription = null,
                    tint = accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = accent
                )
            } else {
                Text(
                    text = "Use",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
    }
}
