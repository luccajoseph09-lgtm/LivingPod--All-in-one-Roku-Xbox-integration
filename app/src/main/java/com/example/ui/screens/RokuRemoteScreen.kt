package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.data.RokuApp
import com.example.data.RokuCardIds
import com.example.ui.components.CustomizeLayoutIconButton
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.RemoteCircleButton
import com.example.ui.components.TactileDPad
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.liquidGlassLensOverlay
import com.example.ui.theme.DisplayDpiClassifier
import com.example.ui.theme.LocalLayoutMetrics

/**
 * Pure Roku TV remote screen — controls ONLY the Roku TV via ECP HTTP:8060.
 * Supports full layout customization and DPI-centered landscape controls.
 */
@Composable
fun RokuRemoteScreen(
    uiState: LivingPodUiState,
    appIconUrlProvider: (String) -> String,
    onSendKey: (String, String?) -> Unit,
    onSendText: (String) -> Unit,
    onLaunchApp: (RokuApp) -> Unit,
    onOpenDevices: () -> Unit,
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showKeyboard by rememberSaveable { mutableStateOf(false) }
    var textInput by rememberSaveable { mutableStateOf("") }
    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }

    val layout = uiState.preferences.layoutFor(CustomizablePage.ROKU)
    val visibleIds = remember(layout) { layout.visibleOrderedIds() }
    val visibleSet = remember(visibleIds) { visibleIds.toSet() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = LocalLayoutMetrics.current
        val isWide = maxWidth >= 600.dp || maxWidth > maxHeight
        val compactLandscape = isWide && maxHeight < 480.dp

        if (isWide) {
            val leftPane: @Composable (Modifier) -> Unit = { paneMod ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactLandscape) metrics.landscapeRowGap else metrics.elementSpacing),
                    modifier = paneMod.fillMaxHeight()
                ) {
                    if (RokuCardIds.HEADER in visibleSet) {
                        RokuHeaderCard(
                            uiState = uiState,
                            compact = compactLandscape,
                            showKeyboard = showKeyboard,
                            onToggleKeyboard = { showKeyboard = !showKeyboard },
                            onOpenLayoutCustomizer = { showLayoutCustomizer = true },
                            onPowerToggle = { onSendKey("PowerOff", "Sent TV Power Off") },
                            onPowerOn = { onSendKey("PowerOn", "Sent TV Power On") }
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CustomizeLayoutIconButton(
                                onClick = { showLayoutCustomizer = true },
                                testTag = "roku_customize_layout_button",
                                size = 40.dp
                            )
                        }
                    }
                    if (RokuCardIds.DPAD in visibleSet) {
                        RokuLandscapeDPadCard(
                            compact = compactLandscape,
                            onSendKey = onSendKey,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val rightPane: @Composable (Modifier) -> Unit = { paneMod ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactLandscape) metrics.landscapeRowGap else metrics.elementSpacing),
                    modifier = paneMod.fillMaxHeight()
                ) {
                    AnimatedVisibility(visible = showKeyboard) {
                        RokuKeyboardCard(
                            textInput = textInput,
                            onTextChange = { textInput = it },
                            onSend = {
                                if (textInput.isNotBlank()) {
                                    onSendText(textInput)
                                    textInput = ""
                                }
                            },
                            onBackspace = { onSendKey("Backspace", null) }
                        )
                    }
                    visibleIds.forEach { cardId ->
                        when (cardId) {
                            RokuCardIds.TRANSPORT_VOLUME -> RokuTransportAndVolumeCard(
                                compact = compactLandscape,
                                onSendKey = onSendKey
                            )
                            RokuCardIds.INPUTS -> RokuInputsCard(
                                compact = compactLandscape,
                                onSendKey = onSendKey
                            )
                            RokuCardIds.CHANNELS -> RokuChannelsCard(
                                apps = uiState.rokuApps,
                                hasIp = uiState.preferences.rokuIp.isNotBlank(),
                                compactHorizontal = true,
                                appIconUrlProvider = appIconUrlProvider,
                                onLaunchApp = onLaunchApp,
                                onOpenDevices = onOpenDevices,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(metrics.landscapePaneGap),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = metrics.landscapePaneGap,
                        vertical = if (compactLandscape) metrics.landscapeRowGap else metrics.screenVerticalPadding
                    )
            ) {
                if (layout.swapLandscapePanes) {
                    rightPane(Modifier.weight(0.53f))
                    leftPane(Modifier.weight(0.47f))
                } else {
                    leftPane(Modifier.weight(0.47f))
                    rightPane(Modifier.weight(0.53f))
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = metrics.screenHorizontalPadding,
                        vertical = metrics.screenVerticalPadding
                    )
            ) {
                if (RokuCardIds.HEADER !in visibleSet) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CustomizeLayoutIconButton(
                            onClick = { showLayoutCustomizer = true },
                            testTag = "roku_customize_layout_button",
                            size = 42.dp
                        )
                    }
                }

                visibleIds.forEach { cardId ->
                    when (cardId) {
                        RokuCardIds.HEADER -> {
                            RokuHeaderCard(
                                uiState = uiState,
                                compact = false,
                                showKeyboard = showKeyboard,
                                onToggleKeyboard = { showKeyboard = !showKeyboard },
                                onOpenLayoutCustomizer = { showLayoutCustomizer = true },
                                onPowerToggle = { onSendKey("PowerOff", "Sent TV Power Off") },
                                onPowerOn = { onSendKey("PowerOn", "Sent TV Power On") }
                            )
                            AnimatedVisibility(visible = showKeyboard) {
                                RokuKeyboardCard(
                                    textInput = textInput,
                                    onTextChange = { textInput = it },
                                    onSend = {
                                        if (textInput.isNotBlank()) {
                                            onSendText(textInput)
                                            textInput = ""
                                        }
                                    },
                                    onBackspace = { onSendKey("Backspace", null) }
                                )
                            }
                        }

                        RokuCardIds.DPAD -> RokuPortraitDPadCard(onSendKey = onSendKey)

                        RokuCardIds.TRANSPORT_VOLUME -> RokuTransportAndVolumeCard(
                            compact = false,
                            onSendKey = onSendKey
                        )

                        RokuCardIds.INPUTS -> RokuInputsCard(compact = false, onSendKey = onSendKey)

                        RokuCardIds.CHANNELS -> RokuChannelsCard(
                            apps = uiState.rokuApps,
                            hasIp = uiState.preferences.rokuIp.isNotBlank(),
                            compactHorizontal = false,
                            appIconUrlProvider = appIconUrlProvider,
                            onLaunchApp = onLaunchApp,
                            onOpenDevices = onOpenDevices
                        )
                    }
                }
                Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 12.dp))
            }
        }
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.ROKU,
            currentConfig = layout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }
}

@Composable
private fun RokuHeaderCard(
    uiState: LivingPodUiState,
    compact: Boolean,
    showKeyboard: Boolean,
    onToggleKeyboard: () -> Unit,
    onOpenLayoutCustomizer: () -> Unit,
    onPowerToggle: () -> Unit,
    onPowerOn: () -> Unit
) {
    val metrics = LocalLayoutMetrics.current
    val btnSize = if (compact) metrics.compactCircleButtonSize.coerceAtMost(42.dp) else 46.dp
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.tertiary),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(if (compact) 10.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 36.dp else 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = uiState.rokuDevice?.name ?: uiState.preferences.rokuName,
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            uiState.rokuOnline -> "${uiState.preferences.rokuIp} • Online"
                            uiState.preferences.rokuIp.isNotBlank() -> "${uiState.preferences.rokuIp} • Offline"
                            else -> stringResource(R.string.status_not_set)
                        },
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                        color = if (uiState.rokuOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomizeLayoutIconButton(
                    onClick = onOpenLayoutCustomizer,
                    testTag = "roku_customize_layout_button",
                    size = btnSize
                )
                RemoteCircleButton(
                    icon = Icons.Default.Keyboard,
                    contentDescription = stringResource(R.string.roku_keyboard_title),
                    tint = if (showKeyboard) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.tertiary,
                    containerColor = if (showKeyboard) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer,
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                    size = btnSize,
                    onClick = onToggleKeyboard,
                    testTag = "roku_keyboard_toggle"
                )
                RemoteCircleButton(
                    icon = Icons.Default.PowerSettingsNew,
                    contentDescription = stringResource(R.string.cd_power),
                    tint = MaterialTheme.colorScheme.error,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    size = btnSize,
                    onClick = if (uiState.rokuOnline) onPowerToggle else onPowerOn,
                    testTag = "roku_power_button"
                )
            }
        }
    }
}

@Composable
private fun RokuLandscapeDPadCard(
    compact: Boolean,
    onSendKey: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val metrics = LocalLayoutMetrics.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = if (compact) 8.dp else 12.dp)
        ) {
            val sideBtnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                availableWidth = (maxWidth * 0.24f),
                buttonCount = 1,
                gap = 0.dp,
                preferredSize = if (compact) metrics.compactCircleButtonSize else metrics.circleButtonSize,
                minSize = 40.dp
            )
            val maxPadByWidth = (maxWidth - sideBtnSize * 2 - 28.dp).coerceAtLeast(124.dp)
            val maxPadByHeight = (maxHeight - 8.dp).coerceAtLeast(124.dp)
            val preferredPad = if (compact) metrics.compactDpadSize else metrics.dpadSize
            val resolvedPadSize = minOf(preferredPad, maxPadByWidth, maxPadByHeight).coerceIn(124.dp, 210.dp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        label = if (compact) null else "Back",
                        size = sideBtnSize,
                        onClick = { onSendKey("Back", null) },
                        testTag = "roku_back_button"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.Replay,
                        contentDescription = stringResource(R.string.cd_replay),
                        label = if (compact) null else "Replay",
                        size = sideBtnSize,
                        onClick = { onSendKey("InstantReplay", "Replay") },
                        testTag = "roku_replay_button"
                    )
                }

                TactileDPad(
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                    onAccentContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                    padSize = resolvedPadSize,
                    onUp = { onSendKey("Up", null) },
                    onDown = { onSendKey("Down", null) },
                    onLeft = { onSendKey("Left", null) },
                    onRight = { onSendKey("Right", null) },
                    onSelect = { onSendKey("Select", null) }
                )

                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    RemoteCircleButton(
                        icon = Icons.Default.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        label = if (compact) null else "Home",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.82f),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                        size = sideBtnSize,
                        onClick = { onSendKey("Home", "Roku Home") },
                        testTag = "roku_home_button"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_options),
                        label = if (compact) null else "Options",
                        size = sideBtnSize,
                        onClick = { onSendKey("Info", null) },
                        testTag = "roku_options_button"
                    )
                }
            }
        }
    }
}

@Composable
private fun RokuTransportAndVolumeCard(
    compact: Boolean,
    onSendKey: (String, String?) -> Unit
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 16.dp)
        ) {
            val singleRowSixFits = compact && maxWidth >= 312.dp
            if (singleRowSixFits) {
                val btnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                    availableWidth = maxWidth,
                    buttonCount = 6,
                    gap = 8.dp,
                    preferredSize = metrics.compactCircleButtonSize,
                    minSize = 40.dp
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteCircleButton(
                        icon = Icons.Default.FastRewind,
                        contentDescription = stringResource(R.string.cd_rewind),
                        size = btnSize,
                        onClick = { onSendKey("Rev", null) },
                        testTag = "roku_rev_button"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = MaterialTheme.colorScheme.onTertiary,
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        borderColor = MaterialTheme.colorScheme.tertiary,
                        size = btnSize,
                        onClick = { onSendKey("Play", "Play / Pause") },
                        testTag = "roku_play_button"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.FastForward,
                        contentDescription = stringResource(R.string.cd_fast_forward),
                        size = btnSize,
                        onClick = { onSendKey("Fwd", null) },
                        testTag = "roku_fwd_button"
                    )
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.VolumeDown,
                        contentDescription = stringResource(R.string.cd_volume_down),
                        size = btnSize,
                        onClick = { onSendKey("VolumeDown", null) },
                        testTag = "roku_vol_down"
                    )
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_volume_mute),
                        tint = MaterialTheme.colorScheme.primary,
                        size = btnSize,
                        onClick = { onSendKey("VolumeMute", "Mute toggled") },
                        testTag = "roku_vol_mute"
                    )
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_volume_up),
                        size = btnSize,
                        onClick = { onSendKey("VolumeUp", null) },
                        testTag = "roku_vol_up"
                    )
                }
            } else {
                val btnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                    availableWidth = maxWidth,
                    buttonCount = 3,
                    gap = 12.dp,
                    preferredSize = if (compact) metrics.compactCircleButtonSize else metrics.circleButtonSize,
                    minSize = 42.dp
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RemoteCircleButton(
                            icon = Icons.Default.FastRewind,
                            contentDescription = stringResource(R.string.cd_rewind),
                            size = btnSize,
                            onClick = { onSendKey("Rev", null) },
                            testTag = "roku_rev_button"
                        )
                        RemoteCircleButton(
                            icon = Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = MaterialTheme.colorScheme.onTertiary,
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            borderColor = MaterialTheme.colorScheme.tertiary,
                            size = (btnSize + 4.dp).coerceAtMost(60.dp),
                            onClick = { onSendKey("Play", "Play / Pause") },
                            testTag = "roku_play_button"
                        )
                        RemoteCircleButton(
                            icon = Icons.Default.FastForward,
                            contentDescription = stringResource(R.string.cd_fast_forward),
                            size = btnSize,
                            onClick = { onSendKey("Fwd", null) },
                            testTag = "roku_fwd_button"
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RemoteCircleButton(
                            icon = Icons.AutoMirrored.Filled.VolumeDown,
                            contentDescription = stringResource(R.string.cd_volume_down),
                            label = if (compact) null else "Vol -",
                            size = btnSize,
                            onClick = { onSendKey("VolumeDown", null) },
                            testTag = "roku_vol_down"
                        )
                        RemoteCircleButton(
                            icon = Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_volume_mute),
                            label = if (compact) null else "Mute",
                            tint = MaterialTheme.colorScheme.primary,
                            size = btnSize,
                            onClick = { onSendKey("VolumeMute", "Mute toggled") },
                            testTag = "roku_vol_mute"
                        )
                        RemoteCircleButton(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.cd_volume_up),
                            label = if (compact) null else "Vol +",
                            size = btnSize,
                            onClick = { onSendKey("VolumeUp", null) },
                            testTag = "roku_vol_up"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RokuKeyboardCard(
    textInput: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onBackspace: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.tertiary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = onTextChange,
                placeholder = { Text(stringResource(R.string.roku_keyboard_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("roku_text_input")
            )
            IconButton(
                onClick = onBackspace,
                modifier = Modifier.testTag("roku_backspace_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace on TV",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onSend,
                modifier = Modifier.testTag("roku_send_text_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.roku_send_text),
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }
    }
}

@Composable
private fun RokuPortraitDPadCard(onSendKey: (String, String?) -> Unit) {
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(metrics.cardPadding)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                RemoteCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    label = "Back",
                    onClick = { onSendKey("Back", null) },
                    testTag = "roku_back_button"
                )
                RemoteCircleButton(
                    icon = Icons.Default.Home,
                    contentDescription = stringResource(R.string.cd_home),
                    label = "Home",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.82f),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                    onClick = { onSendKey("Home", "Roku Home") },
                    testTag = "roku_home_button"
                )
            }

            TactileDPad(
                accentColor = MaterialTheme.colorScheme.tertiary,
                accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                onAccentContainer = MaterialTheme.colorScheme.onTertiaryContainer,
                padSize = metrics.dpadSize,
                onUp = { onSendKey("Up", null) },
                onDown = { onSendKey("Down", null) },
                onLeft = { onSendKey("Left", null) },
                onRight = { onSendKey("Right", null) },
                onSelect = { onSendKey("Select", null) }
            )

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                RemoteCircleButton(
                    icon = Icons.Default.Replay,
                    contentDescription = stringResource(R.string.cd_replay),
                    label = "Replay",
                    onClick = { onSendKey("InstantReplay", "Replay") },
                    testTag = "roku_replay_button"
                )
                RemoteCircleButton(
                    icon = Icons.Default.MoreHoriz,
                    contentDescription = stringResource(R.string.cd_options),
                    label = "Options *",
                    onClick = { onSendKey("Info", null) },
                    testTag = "roku_options_button"
                )
            }
        }
    }
}

@Composable
private fun RokuInputsCard(
    compact: Boolean,
    onSendKey: (String, String?) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
            modifier = Modifier.padding(if (compact) 10.dp else 16.dp)
        ) {
            if (!compact) {
                Text(
                    text = stringResource(R.string.roku_inputs_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                val inputs = listOf(
                    "InputHDMI1" to "HDMI 1",
                    "InputHDMI2" to "HDMI 2",
                    "InputHDMI3" to "HDMI 3",
                    "InputHDMI4" to "HDMI 4",
                    "InputTuner" to "Live TV"
                )
                inputs.forEach { (key, label) ->
                    Surface(
                        onClick = { onSendKey(key, "Switched to $label") },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("roku_input_$key")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SettingsInputHdmi,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RokuChannelsCard(
    apps: List<RokuApp>,
    hasIp: Boolean,
    compactHorizontal: Boolean,
    appIconUrlProvider: (String) -> String,
    onLaunchApp: (RokuApp) -> Unit,
    onOpenDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (compactHorizontal) 8.dp else 12.dp),
            modifier = Modifier.padding(if (compactHorizontal) 12.dp else 16.dp)
        ) {
            Text(
                text = stringResource(R.string.roku_channels_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (apps.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.roku_no_channels),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (!hasIp) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = onOpenDevices,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier.testTag("roku_pair_prompt_button")
                        ) {
                            Text(stringResource(R.string.roku_setup_prompt))
                        }
                    }
                }
            } else if (compactHorizontal) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 6.dp)
                ) {
                    items(apps, key = { it.id }) { app ->
                        Surface(
                            onClick = { onLaunchApp(app) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("roku_app_${app.id}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(6.dp)
                            ) {
                                AsyncImage(
                                    model = appIconUrlProvider(app.id),
                                    contentDescription = app.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                val rows = apps.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowApps ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowApps.forEach { app ->
                                Surface(
                                    onClick = { onLaunchApp(app) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("roku_app_${app.id}")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(8.dp)
                                    ) {
                                        AsyncImage(
                                            model = appIconUrlProvider(app.id),
                                            contentDescription = app.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = app.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
