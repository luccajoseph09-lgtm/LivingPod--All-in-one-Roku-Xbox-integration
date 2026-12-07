package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FilterNone
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.data.XboxCardIds
import com.example.data.XboxGameClip
import com.example.data.XboxTabSection
import com.example.network.XboxSmartGlassProtocol.GamepadButtons
import com.example.network.XboxSmartGlassProtocol.MediaCommands
import com.example.ui.components.CustomizeLayoutIconButton
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.RemoteCircleButton
import com.example.ui.components.TactileDPad
import com.example.ui.components.XboxClipPlayerDialog
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.hubTintedContainerBrush
import com.example.ui.components.liquidGlassLensOverlay
import com.example.ui.theme.DisplayDpiClassifier
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalLayoutMetrics

/**
 * Pure Xbox Console screen — controls ONLY the Xbox over direct SmartGlass UDP:5050 / WoL,
 * plus official Xbox Live Friends (online status) and Xbox Game Clips playback.
 * Supports full layout customization & DPI-centered landscape gamepad layout.
 */
@Composable
fun XboxControlScreen(
    uiState: LivingPodUiState,
    onSelectSection: (XboxTabSection) -> Unit,
    onWakeXbox: () -> Unit,
    onPowerOffXbox: () -> Unit,
    onSendGamepad: (Int, String) -> Unit,
    onSendMedia: (Int, String) -> Unit,
    onOpenDevices: () -> Unit,
    onLinkXboxAccount: () -> Unit,
    onRefreshXboxLive: () -> Unit,
    onUnlinkXboxAccount: () -> Unit,
    onDownloadClip: (XboxGameClip) -> Unit = {},
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeClip by remember { mutableStateOf<XboxGameClip?>(null) }
    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }

    val layout = uiState.preferences.layoutFor(CustomizablePage.XBOX)
    val visibleIds = remember(layout) { layout.visibleOrderedIds() }
    val visibleSet = remember(visibleIds) { visibleIds.toSet() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = LocalLayoutMetrics.current
        val isWide = maxWidth >= 600.dp || maxWidth > maxHeight
        val compactLandscape = isWide && maxHeight < 480.dp
        val onlineFriendsCount = uiState.xboxFriends.count { it.isOnline }

        Column(
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) metrics.landscapeRowGap else metrics.elementSpacing),
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isWide) metrics.landscapePaneGap else metrics.screenHorizontalPadding,
                    vertical = if (compactLandscape) metrics.landscapeRowGap else metrics.screenVerticalPadding
                )
        ) {
            // Top 3-mode segmented switcher + Customize Layout button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                XboxSectionSwitcher(
                    selected = uiState.xboxTabSection,
                    onlineFriendsCount = onlineFriendsCount,
                    clipsCount = uiState.xboxGameClips.size,
                    isLinked = uiState.xboxLiveLinked,
                    onSelect = onSelectSection,
                    modifier = Modifier.weight(1f)
                )
                CustomizeLayoutIconButton(
                    onClick = { showLayoutCustomizer = true },
                    testTag = "xbox_customize_layout_button",
                    size = 44.dp
                )
            }

            AnimatedContent(
                targetState = uiState.xboxTabSection,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally(
                        initialOffsetX = { if (forward) it / 5 else -it / 5 },
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(200))
                    val exit = slideOutHorizontally(
                        targetOffsetX = { if (forward) -it / 6 else it / 6 },
                        animationSpec = tween(160)
                    ) + fadeOut(tween(140))
                    enter togetherWith exit
                },
                label = "xbox_section_transition",
                modifier = Modifier.weight(1f)
            ) { section ->
                when (section) {
                    XboxTabSection.REMOTE -> {
                        if (isWide) {
                            val leftPane: @Composable (Modifier) -> Unit = { paneMod ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(metrics.landscapeRowGap),
                                    modifier = paneMod.fillMaxHeight()
                                ) {
                                    if (XboxCardIds.HERO_POWER in visibleSet) {
                                        XboxHeroCard(
                                            uiState = uiState,
                                            compact = compactLandscape,
                                            onWakeXbox = onWakeXbox,
                                            onPowerOffXbox = onPowerOffXbox,
                                            onOpenDevices = onOpenDevices
                                        )
                                    }
                                    if (XboxCardIds.SETUP_TIPS in visibleSet) {
                                        XboxSetupTipsCard(
                                            compact = compactLandscape,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }
                            }
                            val rightPane: @Composable (Modifier) -> Unit = { paneMod ->
                                if (XboxCardIds.CONTROLLER in visibleSet) {
                                    XboxDirectControllerCard(
                                        compact = compactLandscape,
                                        onSendGamepad = onSendGamepad,
                                        onSendMedia = onSendMedia,
                                        modifier = paneMod.fillMaxHeight()
                                    )
                                } else {
                                    Spacer(modifier = paneMod)
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(metrics.landscapePaneGap),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (layout.swapLandscapePanes) {
                                    rightPane(Modifier.weight(0.55f))
                                    leftPane(Modifier.weight(0.45f))
                                } else {
                                    leftPane(Modifier.weight(0.45f))
                                    rightPane(Modifier.weight(0.55f))
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                visibleIds.forEach { cardId ->
                                    when (cardId) {
                                        XboxCardIds.HERO_POWER -> XboxHeroCard(
                                            uiState = uiState,
                                            compact = false,
                                            onWakeXbox = onWakeXbox,
                                            onPowerOffXbox = onPowerOffXbox,
                                            onOpenDevices = onOpenDevices
                                        )
                                        XboxCardIds.CONTROLLER -> XboxDirectControllerCard(
                                            compact = false,
                                            onSendGamepad = onSendGamepad,
                                            onSendMedia = onSendMedia
                                        )
                                        XboxCardIds.SETUP_TIPS -> XboxSetupTipsCard(compact = false)
                                    }
                                }
                                Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 14.dp))
                            }
                        }
                    }

                    XboxTabSection.FRIENDS -> {
                        XboxFriendsSection(
                            uiState = uiState,
                            isWide = isWide,
                            onLinkXboxAccount = onLinkXboxAccount,
                            onRefreshXboxLive = onRefreshXboxLive,
                            onUnlinkXboxAccount = onUnlinkXboxAccount,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    XboxTabSection.CLIPS -> {
                        XboxGameClipsSection(
                            uiState = uiState,
                            isWide = isWide,
                            onLinkXboxAccount = onLinkXboxAccount,
                            onRefreshXboxLive = onRefreshXboxLive,
                            onUnlinkXboxAccount = onUnlinkXboxAccount,
                            onSelectClip = { activeClip = it },
                            onDownloadClip = onDownloadClip,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    activeClip?.let { clip ->
        XboxClipPlayerDialog(
            clip = clip,
            downloadState = uiState.clipDownloads[clip.id],
            onDownloadClip = { onDownloadClip(clip) },
            onDismiss = { activeClip = null }
        )
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.XBOX,
            currentConfig = layout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }
}

@Composable
private fun XboxSectionSwitcher(
    selected: XboxTabSection,
    onlineFriendsCount: Int,
    clipsCount: Int,
    isLinked: Boolean,
    onSelect: (XboxTabSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = modifier
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            XboxModeChip(
                label = stringResource(R.string.xbox_tab_remote),
                icon = Icons.Default.SportsEsports,
                selected = selected == XboxTabSection.REMOTE,
                onClick = { onSelect(XboxTabSection.REMOTE) },
                testTag = "xbox_section_remote",
                modifier = Modifier.weight(1f)
            )
            XboxModeChip(
                label = if (isLinked && onlineFriendsCount > 0) {
                    "${stringResource(R.string.xbox_tab_friends)} ($onlineFriendsCount)"
                } else {
                    stringResource(R.string.xbox_tab_friends)
                },
                icon = Icons.Default.Group,
                selected = selected == XboxTabSection.FRIENDS,
                onClick = { onSelect(XboxTabSection.FRIENDS) },
                testTag = "xbox_section_friends",
                modifier = Modifier.weight(1f)
            )
            XboxModeChip(
                label = if (isLinked && clipsCount > 0) {
                    "${stringResource(R.string.xbox_tab_clips)} ($clipsCount)"
                } else {
                    stringResource(R.string.xbox_tab_clips)
                },
                icon = Icons.Default.VideoLibrary,
                selected = selected == XboxTabSection.CLIPS,
                onClick = { onSelect(XboxTabSection.CLIPS) },
                testTag = "xbox_section_clips",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun XboxModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val bg by animateColorAsState(
        targetValue = when {
            selected && isMaterialYou -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
            selected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f)
            else -> Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xbox_tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && isMaterialYou -> MaterialTheme.colorScheme.onSecondaryContainer
            selected -> MaterialTheme.colorScheme.secondary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xbox_tab_fg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.1f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "xbox_tab_icon_scale"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier
                    .size(18.dp)
                    .scale(iconScale)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun XboxHeroCard(
    uiState: LivingPodUiState,
    compact: Boolean,
    onWakeXbox: () -> Unit,
    onPowerOffXbox: () -> Unit,
    onOpenDevices: () -> Unit
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val prefs = uiState.preferences
    val configured = prefs.xboxLiveId.isNotBlank() || prefs.xboxIp.isNotBlank() || prefs.xboxMac.isNotBlank()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = hubGlassBorder(MaterialTheme.colorScheme.secondary),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(hubTintedContainerBrush(MaterialTheme.colorScheme.secondaryContainer))
                .padding(if (compact) 10.dp else 16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(if (compact) 36.dp else 48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(if (compact) 20.dp else 26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = prefs.xboxName,
                                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
                                color = if (isMaterialYou) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    uiState.xboxOnline && prefs.xboxLiveId.isNotBlank() ->
                                        "${prefs.xboxIp} • Online • Live ID Ready"
                                    uiState.xboxOnline ->
                                        "${prefs.xboxIp} • Online"
                                    configured -> buildString {
                                        if (prefs.xboxIp.isNotBlank()) append(prefs.xboxIp) else append("Broadcast Wake")
                                        if (prefs.xboxLiveId.isNotBlank()) {
                                            append(" • Live ID ${prefs.xboxLiveId.take(6)}…")
                                        } else {
                                            append(" • Live ID missing (Test while awake)")
                                        }
                                    }
                                    else -> "Add Xbox IP & Live ID in Devices"
                                },
                                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                                color = when {
                                    isMaterialYou -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    uiState.xboxOnline -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onOpenDevices,
                        shape = CircleShape,
                        color = hubGlassCardColor(),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("xbox_open_setup_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configure Xbox",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Direct Xbox Power Switch (controls ONLY Xbox over UDP:5050)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = hubGlassCardColor(),
                    border = hubGlassBorder(if (uiState.xboxOnline) MaterialTheme.colorScheme.secondary else null),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 4.dp else 9.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.xbox_power_switch_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (uiState.xboxOnline) {
                                    "On • Direct Xbox Wi-Fi power"
                                } else {
                                    "Standby • Direct Xbox Wi-Fi power"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.xboxOnline,
                            onCheckedChange = { turnOn ->
                                if (turnOn) onWakeXbox() else onPowerOffXbox()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                                checkedTrackColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("xbox_power_switch")
                        )
                    }
                }

                // Explicit Power On / Power Off buttons (Xbox ONLY)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onWakeXbox,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("xbox_wake_only_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.xbox_wake_button),
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }

                    OutlinedButton(
                        onClick = onPowerOffXbox,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("xbox_power_off_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.xbox_off_button),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun XboxDirectControllerCard(
    compact: Boolean,
    onSendGamepad: (Int, String) -> Unit,
    onSendMedia: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val metrics = LocalLayoutMetrics.current

    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        if (compact) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
            ) {
                val leftColWidth = (maxWidth * 0.42f).coerceAtLeast(126.dp)
                val rightColWidth = (maxWidth - leftColWidth - 10.dp).coerceAtLeast(156.dp)
                val resolvedPadSize = minOf(
                    metrics.compactDpadSize,
                    leftColWidth - 6.dp,
                    (maxHeight - 28.dp).coerceAtLeast(118.dp)
                ).coerceIn(118.dp, 184.dp)

                val faceBtnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                    availableWidth = rightColWidth,
                    buttonCount = 4,
                    gap = 6.dp,
                    preferredSize = metrics.compactCircleButtonSize,
                    minSize = 36.dp
                )
                val rowBtnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                    availableWidth = rightColWidth,
                    buttonCount = 3,
                    gap = 8.dp,
                    preferredSize = metrics.compactCircleButtonSize,
                    minSize = 38.dp
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                    ) {
                        Text(
                            text = stringResource(R.string.xbox_pad_title),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TactileDPad(
                            accentColor = MaterialTheme.colorScheme.secondary,
                            accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                            onAccentContainer = MaterialTheme.colorScheme.onSecondaryContainer,
                            centerLabel = "A",
                            padSize = resolvedPadSize,
                            onUp = { onSendGamepad(GamepadButtons.DPAD_UP, "Up") },
                            onDown = { onSendGamepad(GamepadButtons.DPAD_DOWN, "Down") },
                            onLeft = { onSendGamepad(GamepadButtons.DPAD_LEFT, "Left") },
                            onRight = { onSendGamepad(GamepadButtons.DPAD_RIGHT, "Right") },
                            onSelect = { onSendGamepad(GamepadButtons.A, "A") }
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            XboxFaceButton("A", MaterialTheme.colorScheme.secondary, faceBtnSize, "xbox_btn_a") {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendGamepad(GamepadButtons.A, "A")
                            }
                            XboxFaceButton("B", MaterialTheme.colorScheme.error, faceBtnSize, "xbox_btn_b") {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendGamepad(GamepadButtons.B, "B")
                            }
                            XboxFaceButton("X", MaterialTheme.colorScheme.tertiary, faceBtnSize, "xbox_btn_x") {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendGamepad(GamepadButtons.X, "X")
                            }
                            XboxFaceButton("Y", MaterialTheme.colorScheme.primary, faceBtnSize, "xbox_btn_y") {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendGamepad(GamepadButtons.Y, "Y")
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RemoteCircleButton(
                                icon = Icons.Default.FilterNone,
                                contentDescription = "View",
                                size = rowBtnSize,
                                onClick = { onSendGamepad(GamepadButtons.VIEW, "View") },
                                testTag = "xbox_btn_view"
                            )
                            RemoteCircleButton(
                                icon = Icons.Default.SportsEsports,
                                contentDescription = "Xbox Guide",
                                tint = MaterialTheme.colorScheme.onSecondary,
                                containerColor = MaterialTheme.colorScheme.secondary,
                                borderColor = MaterialTheme.colorScheme.secondary,
                                size = rowBtnSize,
                                onClick = { onSendGamepad(GamepadButtons.NEXUS, "Xbox Guide") },
                                testTag = "xbox_btn_guide"
                            )
                            RemoteCircleButton(
                                icon = Icons.Default.Menu,
                                contentDescription = "Menu",
                                size = rowBtnSize,
                                onClick = { onSendGamepad(GamepadButtons.MENU, "Menu") },
                                testTag = "xbox_btn_menu"
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RemoteCircleButton(
                                icon = Icons.Default.FastRewind,
                                contentDescription = stringResource(R.string.cd_rewind),
                                size = rowBtnSize,
                                onClick = { onSendMedia(MediaCommands.REWIND, "Rewind") },
                                testTag = "xbox_media_rev"
                            )
                            RemoteCircleButton(
                                icon = Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.primary,
                                borderColor = MaterialTheme.colorScheme.primary,
                                size = rowBtnSize,
                                onClick = { onSendMedia(MediaCommands.PLAY_PAUSE, "Play / Pause") },
                                testTag = "xbox_media_play"
                            )
                            RemoteCircleButton(
                                icon = Icons.Default.FastForward,
                                contentDescription = stringResource(R.string.cd_fast_forward),
                                size = rowBtnSize,
                                onClick = { onSendMedia(MediaCommands.FAST_FORWARD, "Fast Forward") },
                                testTag = "xbox_media_fwd"
                            )
                        }
                    }
                }
            }
        } else {
            val btnSize = metrics.circleButtonSize
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(metrics.cardPadding)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.xbox_pad_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.xbox_pad_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TactileDPad(
                    accentColor = MaterialTheme.colorScheme.secondary,
                    accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                    onAccentContainer = MaterialTheme.colorScheme.onSecondaryContainer,
                    centerLabel = "A",
                    padSize = metrics.dpadSize,
                    onUp = { onSendGamepad(GamepadButtons.DPAD_UP, "Up") },
                    onDown = { onSendGamepad(GamepadButtons.DPAD_DOWN, "Down") },
                    onLeft = { onSendGamepad(GamepadButtons.DPAD_LEFT, "Left") },
                    onRight = { onSendGamepad(GamepadButtons.DPAD_RIGHT, "Right") },
                    onSelect = { onSendGamepad(GamepadButtons.A, "A") }
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    XboxFaceButton("A", MaterialTheme.colorScheme.secondary, btnSize, "xbox_btn_a") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendGamepad(GamepadButtons.A, "A")
                    }
                    XboxFaceButton("B", MaterialTheme.colorScheme.error, btnSize, "xbox_btn_b") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendGamepad(GamepadButtons.B, "B")
                    }
                    XboxFaceButton("X", MaterialTheme.colorScheme.tertiary, btnSize, "xbox_btn_x") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendGamepad(GamepadButtons.X, "X")
                    }
                    XboxFaceButton("Y", MaterialTheme.colorScheme.primary, btnSize, "xbox_btn_y") {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSendGamepad(GamepadButtons.Y, "Y")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteCircleButton(
                        icon = Icons.Default.FilterNone,
                        contentDescription = "View",
                        label = "View",
                        size = btnSize,
                        onClick = { onSendGamepad(GamepadButtons.VIEW, "View") },
                        testTag = "xbox_btn_view"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.SportsEsports,
                        contentDescription = "Xbox Guide",
                        label = "Guide",
                        tint = MaterialTheme.colorScheme.onSecondary,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        borderColor = MaterialTheme.colorScheme.secondary,
                        size = btnSize,
                        onClick = { onSendGamepad(GamepadButtons.NEXUS, "Xbox Guide") },
                        testTag = "xbox_btn_guide"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.Menu,
                        contentDescription = "Menu",
                        label = "Menu",
                        size = btnSize,
                        onClick = { onSendGamepad(GamepadButtons.MENU, "Menu") },
                        testTag = "xbox_btn_menu"
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteCircleButton(
                        icon = Icons.Default.FastRewind,
                        contentDescription = stringResource(R.string.cd_rewind),
                        size = btnSize,
                        onClick = { onSendMedia(MediaCommands.REWIND, "Rewind") },
                        testTag = "xbox_media_rev"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        tint = MaterialTheme.colorScheme.onSecondary,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        borderColor = MaterialTheme.colorScheme.secondary,
                        size = (btnSize + 4.dp).coerceAtMost(60.dp),
                        onClick = { onSendMedia(MediaCommands.PLAY_PAUSE, "Play / Pause") },
                        testTag = "xbox_media_play"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.FastForward,
                        contentDescription = stringResource(R.string.cd_fast_forward),
                        size = btnSize,
                        onClick = { onSendMedia(MediaCommands.FAST_FORWARD, "Fast Forward") },
                        testTag = "xbox_media_fwd"
                    )
                }
            }
        }
    }
}

@Composable
private fun XboxFaceButton(
    letter: String,
    accentColor: Color,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accentColor.copy(alpha = 0.20f),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(size)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun XboxSetupTipsCard(
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(if (compact) 8.dp else 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.xbox_setup_tip_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.xbox_setup_tip_body),
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
