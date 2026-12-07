package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputHdmi
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CustomizablePage
import com.example.data.HubCardIds
import com.example.data.HubDestination
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.data.RokuApp
import com.example.ui.components.AppWidgetPickerDialog
import com.example.ui.components.BatteryStatusPill
import com.example.ui.components.DeviceStatusChip
import com.example.ui.components.HostedWidgetCard
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.PageLayoutCustomizerDialog
import com.example.ui.components.PhoneMediaPlayerCard
import com.example.ui.components.RemoteCircleButton
import com.example.ui.components.SmartDisplayClock
import com.example.ui.components.SwipeableDeckPager
import com.example.ui.components.VoiceCommandPillButton
import com.example.ui.components.hubGlassBorder
import com.example.ui.components.hubGlassCardColor
import com.example.ui.components.hubTintedContainerBrush
import com.example.ui.components.liquidGlassLensOverlay
import com.example.ui.theme.DisplayDpiClassifier
import com.example.ui.theme.LocalIsMaterialYou
import com.example.ui.theme.LocalLayoutMetrics

private sealed class LandscapeDeckPage(val label: String) {
    data object QuickControls : LandscapeDeckPage("TV Controls")
    data object MediaPlayer : LandscapeDeckPage("Music")
    data class WidgetSlide(val widgetId: Int, val provider: AppWidgetProviderInfo, val title: String) :
        LandscapeDeckPage(title)
    data object EmptyWidgets : LandscapeDeckPage("Widgets")
    data object QuickChannels : LandscapeDeckPage("Channels")
}

@Composable
fun HubDashboardScreen(
    uiState: LivingPodUiState,
    appIconUrlProvider: (String) -> String,
    onNavigate: (HubDestination) -> Unit,
    onEnterAmbientMode: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onToggleMaterialYou: () -> Unit,
    onVoiceClick: () -> Unit,
    onRefresh: () -> Unit,
    onPlayXboxScene: () -> Unit,
    onMovieNightScene: () -> Unit,
    onAllOffScene: () -> Unit,
    onSendRokuKey: (String, String?) -> Unit,
    onLaunchApp: (RokuApp) -> Unit,
    onPhoneMediaPrev: () -> Unit,
    onPhoneMediaPlayPause: () -> Unit,
    onPhoneMediaNext: () -> Unit,
    onPhoneMediaVolumeChange: (Int) -> Unit,
    onOpenPhoneMusicApp: () -> Unit,
    onSelectMediaApps: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    onOpenXboxFriends: () -> Unit,
    onLinkXboxAccount: () -> Unit,
    appWidgetHost: AppWidgetHost? = null,
    onRequestAddHomepageWidget: (AppWidgetProviderInfo) -> Unit = {},
    onRemoveHomepageWidget: (Int) -> Unit = {},
    onSavePageLayout: (PageLayoutConfig) -> Unit = {},
    onResetPageLayout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appWidgetManager = remember(context) {
        runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
    }
    var showLayoutCustomizer by rememberSaveable { mutableStateOf(false) }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }

    val layout = uiState.preferences.layoutFor(CustomizablePage.HUB)
    val visibleIds = remember(layout) { layout.visibleOrderedIds() }
    val visibleSet = remember(visibleIds) { visibleIds.toSet() }

    val activeHomepageWidgets = remember(uiState.preferences.homepageWidgetIds, appWidgetManager) {
        if (appWidgetManager == null) emptyList()
        else uiState.preferences.homepageWidgetIds.mapNotNull { id ->
            val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull()
            if (info != null) {
                val label = runCatching { info.loadLabel(context.packageManager) }.getOrNull().orEmpty()
                    .ifBlank { "Widget" }
                Triple(id, info, label)
            } else {
                null
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val metrics = LocalLayoutMetrics.current
        val isWideDockLayout = maxWidth >= 600.dp || maxWidth > maxHeight
        val compactLandscape = isWideDockLayout && maxHeight < 480.dp

        if (isWideDockLayout) {
            // Landscape tabletop dock with swipeable smart stack & customizable pane swap
            val leftPane: @Composable (Modifier) -> Unit = { paneMod ->
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = paneMod.fillMaxHeight()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else metrics.elementSpacing)) {
                        HubTopStatusRow(
                            uiState = uiState,
                            compact = compactLandscape,
                            onEnterAmbientMode = onEnterAmbientMode,
                            onToggleKeepScreenOn = onToggleKeepScreenOn,
                            onOpenControlCenter = onOpenControlCenter,
                            onOpenLayoutCustomizer = { showLayoutCustomizer = true },
                            onOpenSettings = onOpenSettings,
                            onRefresh = onRefresh
                        )
                        SmartDisplayClock(
                            use24Hour = uiState.preferences.use24HourClock,
                            clockFontSize = ((if (compactLandscape) 42f else 58f) * metrics.clockScale).sp
                        )
                        DeviceStatusChipsRow(uiState = uiState, onNavigate = onNavigate)
                    }

                    if (HubCardIds.XBOX_FRIENDS in visibleSet) {
                        HubXboxFriendsStrip(
                            uiState = uiState,
                            compact = compactLandscape,
                            onOpenFriends = onOpenXboxFriends,
                            onLinkXboxAccount = onLinkXboxAccount
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 6.dp else metrics.elementSpacing)) {
                        if (HubCardIds.NOW_ACTIVE in visibleSet) {
                            NowActiveCard(
                                uiState = uiState,
                                compact = compactLandscape,
                                appIconUrlProvider = appIconUrlProvider,
                                onOpenDevices = { onNavigate(HubDestination.DEVICES) },
                                onOpenRoku = { onNavigate(HubDestination.ROKU) }
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            VoiceCommandPillButton(
                                isListening = uiState.isListeningVoice,
                                onClick = onVoiceClick
                            )
                            AmbientModeChip(onClick = onEnterAmbientMode)
                            if (HubCardIds.HOMEPAGE_WIDGETS in visibleSet && activeHomepageWidgets.isEmpty()) {
                                Surface(
                                    onClick = { showWidgetPicker = true },
                                    shape = RoundedCornerShape(50),
                                    color = hubGlassCardColor(),
                                    border = hubGlassBorder(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hub_add_widget_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = stringResource(R.string.hub_add_widget),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Widget",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Build right-pane deck items respecting user's custom order & visibility.
            // Keep Quick Controls + Phone Music Player directly visible together when there is room;
            // automatically stack controls & widgets into a swipeable pager once widgets or overflow cards are present.
            val deckPages = remember(visibleIds, activeHomepageWidgets, uiState.rokuApps, appWidgetHost) {
                buildList {
                    visibleIds.forEach { cardId ->
                        when (cardId) {
                            HubCardIds.QUICK_CONTROLS -> add(LandscapeDeckPage.QuickControls)
                            HubCardIds.MEDIA_PLAYER -> add(LandscapeDeckPage.MediaPlayer)
                            HubCardIds.HOMEPAGE_WIDGETS -> {
                                if (activeHomepageWidgets.isNotEmpty() && appWidgetHost != null) {
                                    activeHomepageWidgets.forEach { (id, info, title) ->
                                        add(LandscapeDeckPage.WidgetSlide(id, info, title))
                                    }
                                }
                            }
                            HubCardIds.QUICK_CHANNELS -> {
                                if (uiState.rokuApps.isNotEmpty()) {
                                    add(LandscapeDeckPage.QuickChannels)
                                }
                            }
                        }
                    }
                }
            }

            val shouldUseLandscapePager = layout.stackOverflowIntoPager &&
                (activeHomepageWidgets.isNotEmpty() || deckPages.size > 2)

            val rightPane: @Composable (Modifier) -> Unit = { paneMod ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactLandscape) metrics.landscapeRowGap else metrics.elementSpacing),
                    modifier = paneMod.fillMaxHeight()
                ) {
                    if (HubCardIds.SCENES in visibleSet) {
                        ScenesSection(
                            compact = compactLandscape,
                            onPlayXbox = onPlayXboxScene,
                            onMovieNight = onMovieNightScene,
                            onAllOff = onAllOffScene
                        )
                    }

                    if (deckPages.isNotEmpty()) {
                        if (shouldUseLandscapePager && deckPages.size > 1) {
                            SwipeableDeckPager(
                                pageLabels = deckPages.map { it.label },
                                pagerTestTag = "hub_landscape_smart_stack",
                                headerTrailing = {
                                    Surface(
                                        onClick = { showWidgetPicker = true },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("hub_add_widget_button")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = stringResource(R.string.hub_add_widget),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Widget",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) { pageIdx ->
                                when (val slide = deckPages[pageIdx]) {
                                    LandscapeDeckPage.QuickControls -> QuickControlsDeck(
                                        compact = compactLandscape,
                                        onSendRokuKey = onSendRokuKey,
                                        xboxHdmiInput = uiState.preferences.xboxHdmiInput
                                    )
                                    LandscapeDeckPage.MediaPlayer -> PhoneMediaPlayerCard(
                                        mediaState = uiState.phoneMediaState,
                                        compact = compactLandscape,
                                        selectedAppCount = uiState.preferences.controlledMediaApps.size,
                                        onPrevious = onPhoneMediaPrev,
                                        onPlayPause = onPhoneMediaPlayPause,
                                        onNext = onPhoneMediaNext,
                                        onVolumeChange = onPhoneMediaVolumeChange,
                                        onOpenMusicApp = onOpenPhoneMusicApp,
                                        onSelectMediaApps = onSelectMediaApps,
                                        onOpenWidgets = { onNavigate(HubDestination.WIDGETS) }
                                    )
                                    is LandscapeDeckPage.WidgetSlide -> {
                                        if (appWidgetHost != null) {
                                            HostedWidgetCard(
                                                widgetId = slide.widgetId,
                                                providerInfo = slide.provider,
                                                appWidgetHost = appWidgetHost,
                                                showCompactHeader = true,
                                                pinnedToHome = true,
                                                onRemove = { onRemoveHomepageWidget(slide.widgetId) },
                                                fixedHeightDp = if (compactLandscape) 142.dp else 190.dp
                                            )
                                        }
                                    }
                                    LandscapeDeckPage.EmptyWidgets -> HubEmptyHomepageWidgetsCard(
                                        compact = compactLandscape,
                                        onAddWidget = { showWidgetPicker = true },
                                        onOpenWidgetsBoard = { onNavigate(HubDestination.WIDGETS) }
                                    )
                                    LandscapeDeckPage.QuickChannels -> QuickChannelsRow(
                                        apps = uiState.rokuApps.take(10),
                                        compact = true,
                                        appIconUrlProvider = appIconUrlProvider,
                                        onLaunchApp = onLaunchApp
                                    )
                                }
                            }
                        } else {
                            // Unstacked mode: vertical scrollable right pane
                            Column(
                                verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 8.dp else 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                deckPages.forEach { slide ->
                                    when (slide) {
                                        LandscapeDeckPage.QuickControls -> QuickControlsDeck(
                                            compact = compactLandscape,
                                            onSendRokuKey = onSendRokuKey,
                                            xboxHdmiInput = uiState.preferences.xboxHdmiInput
                                        )
                                        LandscapeDeckPage.MediaPlayer -> PhoneMediaPlayerCard(
                                            mediaState = uiState.phoneMediaState,
                                            compact = compactLandscape,
                                            selectedAppCount = uiState.preferences.controlledMediaApps.size,
                                            onPrevious = onPhoneMediaPrev,
                                            onPlayPause = onPhoneMediaPlayPause,
                                            onNext = onPhoneMediaNext,
                                            onVolumeChange = onPhoneMediaVolumeChange,
                                            onOpenMusicApp = onOpenPhoneMusicApp,
                                            onSelectMediaApps = onSelectMediaApps,
                                            onOpenWidgets = { onNavigate(HubDestination.WIDGETS) }
                                        )
                                        is LandscapeDeckPage.WidgetSlide -> {
                                            if (appWidgetHost != null) {
                                                HostedWidgetCard(
                                                    widgetId = slide.widgetId,
                                                    providerInfo = slide.provider,
                                                    appWidgetHost = appWidgetHost,
                                                    showCompactHeader = true,
                                                    pinnedToHome = true,
                                                    onRemove = { onRemoveHomepageWidget(slide.widgetId) },
                                                    fixedHeightDp = if (compactLandscape) 140.dp else 178.dp
                                                )
                                            }
                                        }
                                        LandscapeDeckPage.EmptyWidgets -> HubEmptyHomepageWidgetsCard(
                                            compact = compactLandscape,
                                            onAddWidget = { showWidgetPicker = true },
                                            onOpenWidgetsBoard = { onNavigate(HubDestination.WIDGETS) }
                                        )
                                        LandscapeDeckPage.QuickChannels -> QuickChannelsRow(
                                            apps = uiState.rokuApps.take(10),
                                            compact = true,
                                            appIconUrlProvider = appIconUrlProvider,
                                            onLaunchApp = onLaunchApp
                                        )
                                    }
                                }
                            }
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
                    rightPane(Modifier.weight(0.55f))
                    leftPane(Modifier.weight(0.45f))
                } else {
                    leftPane(Modifier.weight(0.45f))
                    rightPane(Modifier.weight(0.55f))
                }
            }
        } else {
            // Portrait Handheld / Vertical Stand Layout — dynamically renders cards in user's custom order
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
                HubTopStatusRow(
                    uiState = uiState,
                    compact = false,
                    onEnterAmbientMode = onEnterAmbientMode,
                    onToggleKeepScreenOn = onToggleKeepScreenOn,
                    onOpenControlCenter = onOpenControlCenter,
                    onOpenLayoutCustomizer = { showLayoutCustomizer = true },
                    onOpenSettings = onOpenSettings,
                    onRefresh = onRefresh
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SmartDisplayClock(
                        use24Hour = uiState.preferences.use24HourClock,
                        clockFontSize = (60f * metrics.clockScale).sp
                    )
                    VoiceCommandPillButton(
                        isListening = uiState.isListeningVoice,
                        onClick = onVoiceClick
                    )
                }

                DeviceStatusChipsRow(uiState = uiState, onNavigate = onNavigate)

                // Dynamic customizable card order
                visibleIds.forEach { cardId ->
                    when (cardId) {
                        HubCardIds.XBOX_FRIENDS -> HubXboxFriendsStrip(
                            uiState = uiState,
                            compact = false,
                            onOpenFriends = onOpenXboxFriends,
                            onLinkXboxAccount = onLinkXboxAccount
                        )

                        HubCardIds.MEDIA_PLAYER -> PhoneMediaPlayerCard(
                            mediaState = uiState.phoneMediaState,
                            compact = false,
                            selectedAppCount = uiState.preferences.controlledMediaApps.size,
                            onPrevious = onPhoneMediaPrev,
                            onPlayPause = onPhoneMediaPlayPause,
                            onNext = onPhoneMediaNext,
                            onVolumeChange = onPhoneMediaVolumeChange,
                            onOpenMusicApp = onOpenPhoneMusicApp,
                            onSelectMediaApps = onSelectMediaApps,
                            onOpenWidgets = { onNavigate(HubDestination.WIDGETS) }
                        )

                        HubCardIds.NOW_ACTIVE -> NowActiveCard(
                            uiState = uiState,
                            compact = false,
                            appIconUrlProvider = appIconUrlProvider,
                            onOpenDevices = { onNavigate(HubDestination.DEVICES) },
                            onOpenRoku = { onNavigate(HubDestination.ROKU) }
                        )

                        HubCardIds.SCENES -> ScenesSection(
                            compact = false,
                            onPlayXbox = onPlayXboxScene,
                            onMovieNight = onMovieNightScene,
                            onAllOff = onAllOffScene
                        )

                        HubCardIds.QUICK_CONTROLS -> QuickControlsDeck(
                            compact = false,
                            onSendRokuKey = onSendRokuKey,
                            xboxHdmiInput = uiState.preferences.xboxHdmiInput
                        )

                        HubCardIds.HOMEPAGE_WIDGETS -> HubHomepageWidgetsSection(
                            widgets = activeHomepageWidgets,
                            appWidgetHost = appWidgetHost,
                            usePagerStack = layout.stackOverflowIntoPager,
                            onAddWidget = { showWidgetPicker = true },
                            onRemoveWidget = onRemoveHomepageWidget,
                            onOpenWidgetsBoard = { onNavigate(HubDestination.WIDGETS) }
                        )

                        HubCardIds.QUICK_CHANNELS -> {
                            if (uiState.rokuApps.isNotEmpty()) {
                                QuickChannelsRow(
                                    apps = uiState.rokuApps.take(10),
                                    compact = false,
                                    appIconUrlProvider = appIconUrlProvider,
                                    onLaunchApp = onLaunchApp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(LocalFloatingNavBottomClearance.current + 12.dp))
            }
        }
    }

    if (showLayoutCustomizer) {
        PageLayoutCustomizerDialog(
            page = CustomizablePage.HUB,
            currentConfig = layout,
            onSave = onSavePageLayout,
            onReset = onResetPageLayout,
            onDismiss = { showLayoutCustomizer = false }
        )
    }

    if (showWidgetPicker && appWidgetManager != null) {
        AppWidgetPickerDialog(
            appWidgetManager = appWidgetManager,
            title = stringResource(R.string.hub_add_widget),
            onDismiss = { showWidgetPicker = false },
            onSelectProvider = { provider ->
                showWidgetPicker = false
                onRequestAddHomepageWidget(provider)
            }
        )
    }
}

@Composable
private fun HubHomepageWidgetsSection(
    widgets: List<Triple<Int, AppWidgetProviderInfo, String>>,
    appWidgetHost: AppWidgetHost?,
    usePagerStack: Boolean,
    onAddWidget: () -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onOpenWidgetsBoard: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_homepage_widgets_section")
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.hub_widgets_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onAddWidget,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("hub_add_widget_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.hub_add_widget),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (widgets.isEmpty() || appWidgetHost == null) {
            HubEmptyHomepageWidgetsCard(
                compact = false,
                onAddWidget = onAddWidget,
                onOpenWidgetsBoard = onOpenWidgetsBoard
            )
        } else if (usePagerStack && widgets.size > 1) {
            SwipeableDeckPager(
                pageLabels = widgets.map { it.third },
                pagerTestTag = "hub_portrait_widgets_pager",
                modifier = Modifier.fillMaxWidth()
            ) { index ->
                val (id, info, _) = widgets[index]
                HostedWidgetCard(
                    widgetId = id,
                    providerInfo = info,
                    appWidgetHost = appWidgetHost,
                    showCompactHeader = true,
                    pinnedToHome = true,
                    onRemove = { onRemoveWidget(id) }
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                widgets.forEach { (id, info, _) ->
                    HostedWidgetCard(
                        widgetId = id,
                        providerInfo = info,
                        appWidgetHost = appWidgetHost,
                        showCompactHeader = true,
                        pinnedToHome = true,
                        onRemove = { onRemoveWidget(id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HubEmptyHomepageWidgetsCard(
    compact: Boolean,
    onAddWidget: () -> Unit,
    onOpenWidgetsBoard: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
            .testTag("hub_empty_widgets_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (compact) 36.dp else 42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.hub_widgets_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pin widgets from your apps right on Home",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onAddWidget,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("hub_add_widget_empty_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add", maxLines = 1)
            }
        }
    }
}

@Composable
private fun HubTopStatusRow(
    uiState: LivingPodUiState,
    compact: Boolean,
    onEnterAmbientMode: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenLayoutCustomizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val actionSize = if (compact) 40.dp else 44.dp
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Left cluster: Room pill may shrink/ellipsize if narrow, BatteryStatusPill NEVER squishes
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isMaterialYou) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    hubGlassCardColor()
                },
                border = hubGlassBorder(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .liquidGlassLensOverlay(50.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = uiState.preferences.roomName.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMaterialYou) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            BatteryStatusPill(batteryState = uiState.batteryState)
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Right action cluster: centered icon buttons including Control Center, Customize Layout & Settings
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenControlCenter,
                modifier = Modifier
                    .size(actionSize)
                    .testTag("hub_control_center_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = stringResource(R.string.cd_control_center),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    if (uiState.recentNotifications.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenLayoutCustomizer,
                modifier = Modifier
                    .size(actionSize)
                    .testTag("hub_customize_layout_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DashboardCustomize,
                    contentDescription = stringResource(R.string.cd_customize_layout),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }

            if (!compact) {
                IconButton(
                    onClick = onToggleKeepScreenOn,
                    modifier = Modifier
                        .size(actionSize)
                        .testTag("keep_awake_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.LightMode,
                        contentDescription = stringResource(R.string.hub_keep_awake),
                        tint = if (uiState.preferences.keepScreenOn) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                IconButton(
                    onClick = onEnterAmbientMode,
                    modifier = Modifier
                        .size(actionSize)
                        .testTag("ambient_clock_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DarkMode,
                        contentDescription = stringResource(R.string.cd_ambient_clock),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(actionSize)
                    .testTag("refresh_devices_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(actionSize)
                    .testTag("hub_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun AmbientModeChip(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .liquidGlassLensOverlay(50.dp)
            .testTag("ambient_mode_pill")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DarkMode,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.hub_ambient_mode),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DeviceStatusChipsRow(
    uiState: LivingPodUiState,
    onNavigate: (HubDestination) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        DeviceStatusChip(
            label = if (uiState.preferences.rokuIp.isNotBlank()) {
                uiState.rokuDevice?.name ?: uiState.preferences.rokuName
            } else {
                "Pair Roku TV"
            },
            online = uiState.rokuOnline,
            configured = uiState.preferences.rokuIp.isNotBlank(),
            accentColor = MaterialTheme.colorScheme.tertiary,
            containerTint = MaterialTheme.colorScheme.tertiaryContainer,
            onContainerTint = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = {
                onNavigate(
                    if (uiState.preferences.rokuIp.isNotBlank()) HubDestination.ROKU else HubDestination.DEVICES
                )
            },
            testTag = "status_chip_roku"
        )
        DeviceStatusChip(
            label = if (uiState.preferences.xboxIp.isNotBlank() || uiState.preferences.xboxLiveId.isNotBlank()) {
                uiState.preferences.xboxName
            } else {
                "Pair Xbox"
            },
            online = uiState.xboxOnline,
            configured = uiState.preferences.xboxIp.isNotBlank() || uiState.preferences.xboxLiveId.isNotBlank(),
            accentColor = MaterialTheme.colorScheme.secondary,
            containerTint = MaterialTheme.colorScheme.secondaryContainer,
            onContainerTint = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = {
                onNavigate(
                    if (uiState.preferences.xboxIp.isNotBlank() || uiState.preferences.xboxLiveId.isNotBlank()) {
                        HubDestination.XBOX
                    } else {
                        HubDestination.DEVICES
                    }
                )
            },
            testTag = "status_chip_xbox"
        )
    }
}

@Composable
private fun NowActiveCard(
    uiState: LivingPodUiState,
    compact: Boolean,
    appIconUrlProvider: (String) -> String,
    onOpenDevices: () -> Unit,
    onOpenRoku: () -> Unit
) {
    val hasAnyConfigured = uiState.preferences.rokuIp.isNotBlank() ||
        uiState.preferences.xboxIp.isNotBlank() ||
        uiState.preferences.xboxLiveId.isNotBlank()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = hubGlassCardColor(),
        border = hubGlassBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassLensOverlay(24.dp)
    ) {
        if (!hasAnyConfigured) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(if (compact) 8.dp else 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(if (compact) 32.dp else 44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiFind,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(if (compact) 18.dp else 24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Connect Living Room",
                            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Scan Wi-Fi for Roku & Xbox",
                            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenDevices,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("hub_setup_devices_button")
                ) {
                    Text("Setup", maxLines = 1)
                }
            }
        } else {
            val activeName = uiState.rokuMediaState.activeAppName.ifBlank {
                if (uiState.rokuOnline) "Roku Ready" else "Waiting for TV"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRoku)
                    .padding(if (compact) 8.dp else 14.dp)
            ) {
                val thumbSize = if (compact) 36.dp else 52.dp
                if (uiState.rokuMediaState.activeAppId.isNotBlank() && uiState.preferences.rokuIp.isNotBlank()) {
                    AsyncImage(
                        model = appIconUrlProvider(uiState.rokuMediaState.activeAppId),
                        contentDescription = activeName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(thumbSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(thumbSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(if (compact) 18.dp else 26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.hub_now_playing).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = activeName,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact) {
                        Text(
                            text = buildString {
                                append(uiState.rokuDevice?.name ?: uiState.preferences.rokuName)
                                if (uiState.rokuMediaState.playerState.isNotBlank()) {
                                    append(" • ")
                                    append(uiState.rokuMediaState.playerState.replaceFirstChar { it.uppercase() })
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenesSection(
    compact: Boolean,
    onPlayXbox: () -> Unit,
    onMovieNight: () -> Unit,
    onAllOff: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp)) {
        if (!compact) {
            Text(
                text = stringResource(R.string.hub_scenes_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SceneCard(
                title = stringResource(R.string.scene_play_xbox),
                subtitle = stringResource(R.string.scene_play_xbox_sub),
                icon = Icons.Default.SportsEsports,
                accentColor = MaterialTheme.colorScheme.secondary,
                containerStart = MaterialTheme.colorScheme.secondaryContainer,
                onContainerColor = MaterialTheme.colorScheme.onSecondaryContainer,
                compact = compact,
                onClick = onPlayXbox,
                testTag = "scene_play_xbox_card",
                modifier = Modifier.weight(1.1f)
            )
            SceneCard(
                title = stringResource(R.string.scene_movie_night),
                subtitle = stringResource(R.string.scene_movie_night_sub),
                icon = Icons.Default.Tv,
                accentColor = MaterialTheme.colorScheme.tertiary,
                containerStart = MaterialTheme.colorScheme.tertiaryContainer,
                onContainerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                compact = compact,
                onClick = onMovieNight,
                testTag = "scene_tv_home_card",
                modifier = Modifier.weight(1f)
            )
            SceneCard(
                title = stringResource(R.string.scene_all_off),
                subtitle = stringResource(R.string.scene_all_off_sub),
                icon = Icons.Default.PowerSettingsNew,
                accentColor = MaterialTheme.colorScheme.error,
                containerStart = MaterialTheme.colorScheme.errorContainer,
                onContainerColor = MaterialTheme.colorScheme.onErrorContainer,
                compact = compact,
                onClick = onAllOff,
                testTag = "scene_all_off_card",
                modifier = Modifier.weight(0.95f)
            )
        }
    }
}

@Composable
private fun SceneCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerStart: Color,
    onContainerColor: Color,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val isMaterialYou = LocalIsMaterialYou.current
    val metrics = LocalLayoutMetrics.current
    val cardHeight = if (compact) (64f * metrics.buttonScale).coerceIn(58f, 74f).dp else 112.dp
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        border = hubGlassBorder(accentColor),
        modifier = modifier
            .height(cardHeight)
            .liquidGlassLensOverlay(24.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = if (compact) Alignment.Center else Alignment.TopStart,
            modifier = Modifier
                .fillMaxSize()
                .background(hubTintedContainerBrush(containerStart))
                .padding(if (compact) 8.dp else 14.dp)
        ) {
            Column(
                horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = if (compact) Arrangement.Center else Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isMaterialYou) onContainerColor else accentColor,
                    modifier = Modifier.size(if (compact) 20.dp else 26.dp)
                )
                if (compact) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Column(horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start) {
                    Text(
                        text = title,
                        style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium)
                            .copy(fontWeight = FontWeight.Bold),
                        color = if (isMaterialYou) onContainerColor else MaterialTheme.colorScheme.onSurface,
                        textAlign = if (compact) TextAlign.Center else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMaterialYou) onContainerColor.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickControlsDeck(
    compact: Boolean,
    onSendRokuKey: (String, String?) -> Unit,
    xboxHdmiInput: String,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 8.dp else 16.dp)
        ) {
            val preferredBtn = if (compact) {
                metrics.compactCircleButtonSize.coerceAtMost(42.dp)
            } else {
                metrics.circleButtonSize
            }
            val btnSize = DisplayDpiClassifier.computeContainerCircleButtonSize(
                availableWidth = maxWidth,
                buttonCount = 4,
                gap = 10.dp,
                preferredSize = preferredBtn,
                minSize = 36.dp
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!compact) {
                    Text(
                        text = stringResource(R.string.hub_quick_controls),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Row 1: Volume & Nav — mathematically centered inside container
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
                        onClick = { onSendRokuKey("VolumeDown", null) },
                        testTag = "quick_vol_down"
                    )
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_volume_mute),
                        label = if (compact) null else "Mute",
                        tint = MaterialTheme.colorScheme.primary,
                        size = btnSize,
                        onClick = { onSendRokuKey("VolumeMute", "Mute toggled") },
                        testTag = "quick_vol_mute"
                    )
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = stringResource(R.string.cd_volume_up),
                        label = if (compact) null else "Vol +",
                        size = btnSize,
                        onClick = { onSendRokuKey("VolumeUp", null) },
                        testTag = "quick_vol_up"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        label = if (compact) null else "Home",
                        tint = MaterialTheme.colorScheme.tertiary,
                        size = btnSize,
                        onClick = { onSendRokuKey("Home", "Roku Home") },
                        testTag = "quick_home"
                    )
                }

                // Row 2: Media playback — mathematically centered inside container
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RemoteCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        label = if (compact) null else "Back",
                        size = btnSize,
                        onClick = { onSendRokuKey("Back", null) },
                        testTag = "quick_back"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.FastRewind,
                        contentDescription = stringResource(R.string.cd_rewind),
                        label = if (compact) null else "Rev",
                        size = btnSize,
                        onClick = { onSendRokuKey("Rev", null) },
                        testTag = "quick_rev"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play_pause),
                        label = if (compact) null else "Play",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        size = btnSize,
                        onClick = { onSendRokuKey("Play", "Play / Pause") },
                        testTag = "quick_play_pause"
                    )
                    RemoteCircleButton(
                        icon = Icons.Default.FastForward,
                        contentDescription = stringResource(R.string.cd_fast_forward),
                        label = if (compact) null else "Fwd",
                        size = btnSize,
                        onClick = { onSendRokuKey("Fwd", null) },
                        testTag = "quick_fwd"
                    )
                }

                // Row 3: Quick HDMI inputs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    val inputs = listOf(
                        "InputHDMI1" to "HDMI 1",
                        "InputHDMI2" to "HDMI 2",
                        "InputHDMI3" to "HDMI 3",
                        "InputHDMI4" to "HDMI 4",
                        "InputTuner" to "Live TV"
                    )
                    inputs.forEach { (key, label) ->
                        val isXboxPort = key == xboxHdmiInput
                        Surface(
                            onClick = { onSendRokuKey(key, "Switched to $label") },
                            shape = RoundedCornerShape(50),
                            color = if (isXboxPort) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f)
                            } else {
                                hubGlassCardColor()
                            },
                            border = hubGlassBorder(if (isXboxPort) MaterialTheme.colorScheme.secondary else null),
                            modifier = Modifier
                                .heightIn(min = if (compact) 30.dp else 38.dp)
                                .testTag("quick_input_$key")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(
                                    horizontal = if (compact) 10.dp else 12.dp,
                                    vertical = if (compact) 4.dp else 8.dp
                                )
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isXboxPort) Icons.Default.SportsEsports else Icons.Default.SettingsInputHdmi,
                                        contentDescription = null,
                                        tint = if (isXboxPort) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isXboxPort) "$label • Xbox" else label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isXboxPort) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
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

@Composable
private fun QuickChannelsRow(
    apps: List<RokuApp>,
    compact: Boolean,
    appIconUrlProvider: (String) -> String,
    onLaunchApp: (RokuApp) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp)) {
        if (!compact) {
            Text(
                text = "Quick Channels",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 6.dp)
        ) {
            items(apps, key = { it.id }) { app ->
                if (compact) {
                    Surface(
                        onClick = { onLaunchApp(app) },
                        shape = RoundedCornerShape(14.dp),
                        color = hubGlassCardColor(),
                        border = hubGlassBorder(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hub_channel_${app.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            AsyncImage(
                                model = appIconUrlProvider(app.id),
                                contentDescription = app.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = { onLaunchApp(app) },
                        shape = RoundedCornerShape(18.dp),
                        color = hubGlassCardColor(),
                        border = hubGlassBorder(),
                        modifier = Modifier
                            .width(108.dp)
                            .testTag("hub_channel_${app.id}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            AsyncImage(
                                model = appIconUrlProvider(app.id),
                                contentDescription = app.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
