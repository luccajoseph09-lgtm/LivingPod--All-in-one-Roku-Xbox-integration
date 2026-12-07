package com.example

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppThemeMode
import com.example.data.CustomizablePage
import com.example.data.HubDestination
import com.example.ui.components.AmbientBackdrop
import com.example.ui.components.FloatingGlassNavBar
import com.example.ui.components.FloatingGlassNavRail
import com.example.ui.components.FloatingNavTab
import com.example.ui.components.LocalFloatingNavBottomClearance
import com.example.ui.components.MediaAppPickerDialog
import com.example.ui.components.VoiceAndFeedbackOverlay
import com.example.ui.components.VoiceCommandOverlaySheet
import com.example.ui.components.XboxLiveSignInDialog
import com.example.ui.screens.AmbientClockScreen
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.DevicesScreen
import com.example.ui.screens.HubDashboardScreen
import com.example.ui.screens.RokuRemoteScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WidgetsScreen
import com.example.ui.screens.XboxControlScreen
import com.example.ui.theme.LivingPodTheme
import com.example.viewmodel.LivingPodViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    companion object {
        private const val APPWIDGET_HOST_ID = 0x4C504F44 // "LPOD"
    }

    private var appWidgetHost: AppWidgetHost? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetHost = runCatching { AppWidgetHost(applicationContext, APPWIDGET_HOST_ID) }.getOrNull()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val vm: LivingPodViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val isDarkSystem = isSystemInDarkTheme()
            val isDynamicActive = uiState.preferences.themeMode == AppThemeMode.MATERIAL_YOU &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val effectiveDarkTheme = if (isDynamicActive) isDarkSystem else true

            val configuration = LocalConfiguration.current
            val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
                configuration.screenWidthDp > configuration.screenHeightDp

            // Observe live phone battery percentage & charging status
            DisposableEffect(Unit) {
                fun readBattery(intent: Intent?) {
                    if (intent != null) {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                            status == BatteryManager.BATTERY_STATUS_FULL
                        if (level >= 0) {
                            vm.updateBatteryState((level * 100) / scale, charging)
                        }
                    }
                }
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        readBattery(intent)
                    }
                }
                val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                val sticky = registerReceiver(receiver, filter)
                readBattery(sticky)
                onDispose {
                    runCatching { unregisterReceiver(receiver) }
                }
            }

            // Immersive fullscreen in landscape (or Ambient mode) hiding both status & nav bars
            LaunchedEffect(effectiveDarkTheme, isLandscape, uiState.isAmbientMode) {
                val barStyle = if (effectiveDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (isLandscape || uiState.isAmbientMode) {
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    insetsController.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            // Keep screen awake when Dock Awake is enabled
            LaunchedEffect(uiState.preferences.keepScreenOn) {
                if (uiState.preferences.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // AppWidgetHost bind & configure launchers
            var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
            var pendingProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
            var pendingWidgetForHomepage by remember { mutableStateOf(false) }

            val commitBoundWidget: (Int) -> Unit = { widgetId ->
                if (pendingWidgetForHomepage) {
                    vm.addHomepageWidget(widgetId)
                } else {
                    vm.addHostedWidget(widgetId)
                }
                pendingWidgetForHomepage = false
            }

            val configureWidgetLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val id = pendingWidgetId
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingProvider = null
                if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    commitBoundWidget(id)
                } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    pendingWidgetForHomepage = false
                    runCatching { appWidgetHost?.deleteAppWidgetId(id) }
                }
            }

            val finishWidgetBind: (Int, AppWidgetProviderInfo?) -> Unit = { widgetId, info ->
                if (info?.configure != null) {
                    pendingWidgetId = widgetId
                    pendingProvider = info
                    val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                        component = info.configure
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    }
                    runCatching { configureWidgetLauncher.launch(cfgIntent) }.onFailure {
                        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                        pendingProvider = null
                        commitBoundWidget(widgetId)
                    }
                } else {
                    commitBoundWidget(widgetId)
                }
            }

            val bindWidgetLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val id = pendingWidgetId
                val info = pendingProvider
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingProvider = null
                if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    finishWidgetBind(id, info)
                } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    pendingWidgetForHomepage = false
                    runCatching { appWidgetHost?.deleteAppWidgetId(id) }
                }
            }

            val startWidgetBindFlow: (AppWidgetProviderInfo, Boolean) -> Unit = { providerInfo, pinToHomepage ->
                val host = appWidgetHost
                if (host == null) {
                    vm.showFeedback("Widgets aren't supported on this device", isError = true)
                } else {
                    pendingWidgetForHomepage = pinToHomepage
                    val manager = AppWidgetManager.getInstance(applicationContext)
                    val newId = host.allocateAppWidgetId()
                    val bound = runCatching {
                        manager.bindAppWidgetIdIfAllowed(newId, providerInfo.provider)
                    }.getOrDefault(false)
                    if (bound) {
                        finishWidgetBind(newId, providerInfo)
                    } else {
                        pendingWidgetId = newId
                        pendingProvider = providerInfo
                        val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
                        }
                        runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                            host.deleteAppWidgetId(newId)
                            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                            pendingProvider = null
                            pendingWidgetForHomepage = false
                            vm.showFeedback("Couldn't bind widget on this device", isError = true)
                        }
                    }
                }
            }

            val requestAddWidget: (AppWidgetProviderInfo) -> Unit = { providerInfo ->
                startWidgetBindFlow(providerInfo, false)
            }

            val requestAddHomepageWidget: (AppWidgetProviderInfo) -> Unit = { providerInfo ->
                startWidgetBindFlow(providerInfo, true)
            }

            val removeWidget: (Int) -> Unit = { widgetId ->
                runCatching { appWidgetHost?.deleteAppWidgetId(widgetId) }
                vm.removeHostedWidget(widgetId)
            }

            // Custom in-app LivingPod Voice Command Sheet powered by headless Android SpeechRecognizer
            var showVoiceSheet by remember { mutableStateOf(false) }
            var voiceStatusMessage by remember { mutableStateOf("") }
            var needsMicPermission by remember { mutableStateOf(false) }
            var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

            fun stopInAppRecognizer() {
                runCatching {
                    speechRecognizer?.stopListening()
                    speechRecognizer?.cancel()
                    speechRecognizer?.destroy()
                }
                speechRecognizer = null
                vm.onVoiceListeningChanged(false)
            }

            DisposableEffect(Unit) {
                onDispose { stopInAppRecognizer() }
            }

            fun beginHeadlessListening() {
                stopInAppRecognizer()
                if (!SpeechRecognizer.isRecognitionAvailable(this@MainActivity)) {
                    voiceStatusMessage = "Speech service unavailable — tap a quick command below"
                    vm.onVoiceListeningChanged(false)
                    return
                }

                val recognizer = runCatching { SpeechRecognizer.createSpeechRecognizer(this@MainActivity) }.getOrNull()
                if (recognizer == null) {
                    voiceStatusMessage = "Tap a quick command below"
                    vm.onVoiceListeningChanged(false)
                    return
                }
                speechRecognizer = recognizer
                voiceStatusMessage = ""

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        vm.onVoiceListeningChanged(true)
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        vm.onVoiceRmsChanged(rmsdB)
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        vm.onVoiceRmsChanged(0f)
                    }

                    override fun onError(error: Int) {
                        vm.onVoiceListeningChanged(false)
                        voiceStatusMessage = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Didn't catch that — tap mic to retry or pick a chip"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                                needsMicPermission = true
                                "Microphone permission required"
                            }
                            else -> "Tap mic to retry or pick a quick command"
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        stopInAppRecognizer()
                        showVoiceSheet = false
                        if (!spoken.isNullOrBlank()) {
                            vm.handleVoiceTranscript(spoken)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            vm.onVoiceListeningChanged(true, partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                runCatching {
                    vm.onVoiceListeningChanged(true)
                    recognizer.startListening(intent)
                }.onFailure {
                    stopInAppRecognizer()
                    voiceStatusMessage = "Tap a quick command below"
                }
            }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                needsMicPermission = !granted
                if (granted && showVoiceSheet) {
                    beginHeadlessListening()
                } else if (!granted) {
                    voiceStatusMessage = "Tap a quick command below or allow microphone"
                }
            }

            val openThemedVoiceCommand: () -> Unit = {
                showVoiceSheet = true
                voiceStatusMessage = ""
                val hasMic = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    needsMicPermission = false
                    beginHeadlessListening()
                } else {
                    needsMicPermission = true
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }

            val dismissVoiceSheet: () -> Unit = {
                stopInAppRecognizer()
                showVoiceSheet = false
            }

            // Zero-permission Android Photo Picker for custom gallery background
            val galleryBackgroundLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    vm.saveCustomGalleryBackground(uri)
                }
            }

            val pickGalleryBackground: () -> Unit = {
                runCatching {
                    galleryBackgroundLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }.onFailure {
                    vm.showFeedback("Photo picker unavailable on this device", isError = true)
                }
            }

            val applyBrightness: (Float) -> Unit = { fraction ->
                vm.setInAppBrightness(fraction)
                runCatching {
                    val params = window.attributes
                    params.screenBrightness = fraction.coerceIn(0.12f, 1f)
                    window.attributes = params
                }
            }

            LivingPodTheme(
                useMaterialYou = uiState.preferences.useMaterialYou,
                themeMode = uiState.preferences.themeMode,
                liquidGlassConfig = uiState.preferences.liquidGlass,
                backgroundPreset = uiState.preferences.backgroundPreset,
                customBackgroundPath = uiState.preferences.customBackgroundPath,
                backgroundBlur = uiState.preferences.backgroundBlur,
                darkTheme = isDarkSystem,
                displayScaleMode = uiState.preferences.displayScaleMode
            ) {
                BackHandler(enabled = showVoiceSheet || uiState.isAmbientMode || uiState.destination != HubDestination.HUB) {
                    when {
                        showVoiceSheet -> dismissVoiceSheet()
                        uiState.isAmbientMode -> vm.setAmbientMode(false)
                        else -> vm.selectDestination(HubDestination.HUB)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LivingPodAppShell(
                        vm = vm,
                        appWidgetHost = appWidgetHost,
                        onStartVoice = openThemedVoiceCommand,
                        onRequestAddWidget = requestAddWidget,
                        onRequestAddHomepageWidget = requestAddHomepageWidget,
                        onRemoveWidget = removeWidget,
                        onPickGalleryBackground = pickGalleryBackground,
                        onBrightnessChange = applyBrightness
                    )

                    VoiceCommandOverlaySheet(
                        visible = showVoiceSheet,
                        isListening = uiState.isListeningVoice,
                        partialText = uiState.voicePartialText,
                        rmsDb = uiState.voiceRmsDb,
                        statusMessage = voiceStatusMessage,
                        needsMicPermission = needsMicPermission,
                        onRetryMic = { beginHeadlessListening() },
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onSelectQuickPhrase = { phrase ->
                            dismissVoiceSheet()
                            vm.handleVoiceTranscript(phrase)
                        },
                        onDismiss = dismissVoiceSheet
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost?.startListening() }
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost?.stopListening() }
    }
}

private val HubNavTabs = listOf(
    FloatingNavTab(HubDestination.HUB, R.string.nav_hub, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_hub"),
    FloatingNavTab(HubDestination.ROKU, R.string.nav_roku, Icons.Filled.Tv, Icons.Outlined.Tv, "nav_tab_roku"),
    FloatingNavTab(HubDestination.XBOX, R.string.nav_xbox, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_tab_xbox"),
    FloatingNavTab(HubDestination.WIDGETS, R.string.nav_widgets, Icons.Filled.Widgets, Icons.Outlined.Widgets, "nav_tab_widgets"),
    FloatingNavTab(HubDestination.DEVICES, R.string.nav_devices, Icons.Filled.Devices, Icons.Outlined.Devices, "nav_tab_devices")
)

@Composable
private fun LivingPodAppShell(
    vm: LivingPodViewModel,
    appWidgetHost: AppWidgetHost?,
    onStartVoice: () -> Unit,
    onRequestAddWidget: (AppWidgetProviderInfo) -> Unit,
    onRequestAddHomepageWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onPickGalleryBackground: () -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = uiState.isAmbientMode,
        transitionSpec = {
            (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessLow))) togetherWith
                (fadeOut(tween(200)) + scaleOut(targetScale = 1.03f, animationSpec = tween(200)))
        },
        label = "ambient_mode_transition"
    ) { isAmbient ->
        if (isAmbient) {
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientClockScreen(
                    uiState = uiState,
                    onExitAmbient = { vm.setAmbientMode(false) },
                    onVoiceClick = onStartVoice,
                    onMuteClick = { vm.sendRokuKey("VolumeMute", "Mute toggled") },
                    onPlayPauseClick = { vm.sendRokuKey("Play", "Play / Pause") },
                    onPlayXboxClick = { vm.runPlayXboxScene() }
                )
                VoiceAndFeedbackOverlay(
                    isListening = false,
                    partialText = "",
                    feedback = uiState.feedback,
                    onStopListening = { vm.onVoiceListeningChanged(false) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp || maxWidth > maxHeight

                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientBackdrop(dimAlpha = 0.78f)

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .displayCutoutPadding()
                        ) {
                            FloatingGlassNavRail(
                                tabs = HubNavTabs,
                                selectedDestination = uiState.destination,
                                onSelect = vm::selectDestination
                            )

                            CompositionLocalProvider(LocalFloatingNavBottomClearance provides 0.dp) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    LivingPodDestinationContent(
                                        vm = vm,
                                        appWidgetHost = appWidgetHost,
                                        onStartVoice = onStartVoice,
                                        onRequestAddWidget = onRequestAddWidget,
                                        onRequestAddHomepageWidget = onRequestAddHomepageWidget,
                                        onRemoveWidget = onRemoveWidget,
                                        onPickGalleryBackground = onPickGalleryBackground,
                                        onBrightnessChange = onBrightnessChange
                                    )
                                }
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                FloatingGlassNavBar(
                                    tabs = HubNavTabs,
                                    selectedDestination = uiState.destination,
                                    onSelect = vm::selectDestination
                                )
                            }
                        ) { innerPadding ->
                            CompositionLocalProvider(
                                LocalFloatingNavBottomClearance provides innerPadding.calculateBottomPadding()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = innerPadding.calculateTopPadding())
                                ) {
                                    LivingPodDestinationContent(
                                        vm = vm,
                                        appWidgetHost = appWidgetHost,
                                        onStartVoice = onStartVoice,
                                        onRequestAddWidget = onRequestAddWidget,
                                        onRequestAddHomepageWidget = onRequestAddHomepageWidget,
                                        onRemoveWidget = onRemoveWidget,
                                        onPickGalleryBackground = onPickGalleryBackground,
                                        onBrightnessChange = onBrightnessChange
                                    )
                                }
                            }
                        }
                    }

                    VoiceAndFeedbackOverlay(
                        isListening = false,
                        partialText = "",
                        feedback = uiState.feedback,
                        onStopListening = { vm.onVoiceListeningChanged(false) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (useRail) 16.dp else 108.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LivingPodDestinationContent(
    vm: LivingPodViewModel,
    appWidgetHost: AppWidgetHost?,
    onStartVoice: () -> Unit,
    onRequestAddWidget: (AppWidgetProviderInfo) -> Unit,
    onRequestAddHomepageWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onPickGalleryBackground: () -> Unit,
    onBrightnessChange: (Float) -> Unit
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    var showXboxSignInDialog by remember { mutableStateOf(false) }
    var showMediaAppPicker by remember { mutableStateOf(false) }
    val iconUrlForApp: (String) -> String = { appId ->
        vm.rokuClient.appIconUrl(uiState.preferences.rokuIp, appId)
    }

    AnimatedContent(
        targetState = uiState.destination,
        transitionSpec = {
            val forward = targetState.ordinal >= initialState.ordinal
            val enter = slideInHorizontally(
                initialOffsetX = { if (forward) it / 8 else -it / 8 },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(220)) + scaleIn(
                initialScale = 0.98f,
                animationSpec = tween(220)
            )
            val exit = slideOutHorizontally(
                targetOffsetX = { if (forward) -it / 10 else it / 10 },
                animationSpec = tween(160)
            ) + fadeOut(tween(150))
            enter togetherWith exit
        },
        label = "destination_animated_content"
    ) { destination ->
        when (destination) {
            HubDestination.HUB -> HubDashboardScreen(
                uiState = uiState,
                appIconUrlProvider = iconUrlForApp,
                onNavigate = vm::selectDestination,
                onEnterAmbientMode = { vm.setAmbientMode(true) },
                onToggleKeepScreenOn = vm::toggleKeepScreenOn,
                onToggleMaterialYou = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        vm.setUseMaterialYou(!uiState.preferences.useMaterialYou)
                    } else {
                        vm.showFeedback("Material You requires Android 12 or higher", isError = true)
                    }
                },
                onVoiceClick = onStartVoice,
                onRefresh = {
                    vm.refreshAll()
                    if (uiState.xboxLiveLinked) vm.refreshXboxLiveData(silent = true)
                },
                onPlayXboxScene = vm::runPlayXboxScene,
                onMovieNightScene = vm::runMovieNightScene,
                onAllOffScene = vm::runAllOffScene,
                onSendRokuKey = vm::sendRokuKey,
                onLaunchApp = vm::launchRokuApp,
                onPhoneMediaPrev = vm::phoneMediaPrevious,
                onPhoneMediaPlayPause = vm::phoneMediaPlayPause,
                onPhoneMediaNext = vm::phoneMediaNext,
                onPhoneMediaVolumeChange = vm::setPhoneMediaVolume,
                onOpenPhoneMusicApp = vm::openPhoneMusicApp,
                onSelectMediaApps = {
                    vm.refreshInstalledMediaApps()
                    showMediaAppPicker = true
                },
                onOpenSettings = { vm.selectDestination(HubDestination.SETTINGS) },
                onOpenControlCenter = {
                    vm.refreshQuickSystemState()
                    vm.refreshInstalledMediaApps()
                    vm.selectDestination(HubDestination.CONTROL_CENTER)
                },
                onOpenXboxFriends = vm::openXboxFriendsFromHub,
                onLinkXboxAccount = { showXboxSignInDialog = true },
                appWidgetHost = appWidgetHost,
                onRequestAddHomepageWidget = onRequestAddHomepageWidget,
                onRemoveHomepageWidget = vm::removeHomepageWidget,
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.HUB, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.HUB) }
            )

            HubDestination.ROKU -> RokuRemoteScreen(
                uiState = uiState,
                appIconUrlProvider = iconUrlForApp,
                onSendKey = vm::sendRokuKey,
                onSendText = vm::sendRokuText,
                onLaunchApp = vm::launchRokuApp,
                onOpenDevices = { vm.selectDestination(HubDestination.DEVICES) },
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.ROKU, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.ROKU) }
            )

            HubDestination.XBOX -> XboxControlScreen(
                uiState = uiState,
                onSelectSection = vm::selectXboxTabSection,
                onWakeXbox = vm::wakeXbox,
                onPowerOffXbox = vm::powerOffXbox,
                onSendGamepad = vm::sendXboxGamepad,
                onSendMedia = vm::sendXboxMedia,
                onOpenDevices = { vm.selectDestination(HubDestination.DEVICES) },
                onLinkXboxAccount = { showXboxSignInDialog = true },
                onRefreshXboxLive = { vm.refreshXboxLiveData(silent = false) },
                onUnlinkXboxAccount = vm::unlinkXboxLiveAccount,
                onDownloadClip = vm::downloadXboxClip,
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.XBOX, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.XBOX) }
            )

            HubDestination.WIDGETS -> WidgetsScreen(
                hostedWidgetIds = uiState.preferences.hostedWidgetIds,
                homepageWidgetIds = uiState.preferences.homepageWidgetIds,
                pageLayout = uiState.preferences.layoutFor(CustomizablePage.WIDGETS),
                appWidgetHost = appWidgetHost,
                onRequestAddWidget = onRequestAddWidget,
                onRemoveWidget = onRemoveWidget,
                onTogglePinToHome = vm::toggleWidgetPinnedToHome,
                onReorderHostedWidgets = vm::reorderHostedWidgets,
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.WIDGETS, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.WIDGETS) }
            )

            HubDestination.DEVICES -> DevicesScreen(
                uiState = uiState,
                onScanNetwork = vm::scanLocalNetwork,
                onSelectDiscoveredRoku = vm::selectDiscoveredRoku,
                onSelectDiscoveredXbox = vm::selectDiscoveredXbox,
                onSaveRoku = vm::saveRokuConfig,
                onTestRoku = vm::testRokuConnection,
                onSaveXbox = vm::saveXboxConfig,
                onTestXbox = vm::testXboxConnection,
                onSaveRoomName = vm::setRoomName,
                onToggleKeepScreenOn = vm::toggleKeepScreenOn,
                onSetUse24HourClock = vm::setUse24HourClock,
                onSetUseMaterialYou = vm::setUseMaterialYou,
                onSetDisplayScaleMode = vm::setDisplayScaleMode,
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.DEVICES, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.DEVICES) }
            )

            HubDestination.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onBack = { vm.selectDestination(HubDestination.HUB) },
                onSelectThemeMode = { mode ->
                    if (mode == AppThemeMode.MATERIAL_YOU && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        vm.showFeedback("Material You requires Android 12 or higher", isError = true)
                    } else {
                        vm.setThemeMode(mode)
                    }
                },
                onUpdateLiquidGlass = vm::updateLiquidGlassConfig,
                onResetLiquidGlass = vm::resetLiquidGlassConfig,
                onSelectBackgroundPreset = vm::setBackgroundPreset,
                onPickGalleryBackground = onPickGalleryBackground,
                onSetBackgroundBlur = vm::setBackgroundBlur,
                onOpenMediaAppPicker = {
                    vm.refreshInstalledMediaApps()
                    showMediaAppPicker = true
                },
                onSetDisplayScaleMode = vm::setDisplayScaleMode,
                onSaveRoomName = vm::setRoomName,
                onToggleKeepScreenOn = vm::toggleKeepScreenOn,
                onSetUse24HourClock = vm::setUse24HourClock,
                onOpenDevices = { vm.selectDestination(HubDestination.DEVICES) }
            )

            HubDestination.CONTROL_CENTER -> ControlCenterScreen(
                uiState = uiState,
                onBack = { vm.selectDestination(HubDestination.HUB) },
                onRefreshSystemState = {
                    vm.refreshQuickSystemState()
                    vm.refreshInstalledMediaApps()
                },
                onToggleFlashlight = vm::toggleFlashlight,
                onToggleMediaMute = vm::togglePhoneMediaMute,
                onToggleKeepScreenOn = vm::toggleKeepScreenOn,
                onBrightnessChange = onBrightnessChange,
                onLaunchOtherApp = vm::launchOtherApp,
                onDismissNotification = vm::dismissNotification,
                onClearAllNotifications = vm::clearRecentNotifications,
                onOpenWidgets = { vm.selectDestination(HubDestination.WIDGETS) },
                onAddCustomToggle = vm::addCustomQuickToggle,
                onRemoveCustomToggle = vm::removeCustomQuickToggle,
                onToggleBuiltInVisibility = vm::toggleBuiltInQuickToggleVisibility,
                onExecuteCustomToggle = { toggle -> vm.executeCustomQuickToggle(toggle, onStartVoice) },
                onSavePageLayout = { cfg -> vm.savePageLayout(CustomizablePage.CONTROL_CENTER, cfg) },
                onResetPageLayout = { vm.resetPageLayout(CustomizablePage.CONTROL_CENTER) }
            )
        }
    }

    if (showXboxSignInDialog) {
        XboxLiveSignInDialog(
            onRedirectCaptured = { result ->
                showXboxSignInDialog = false
                vm.completeXboxLiveSignIn(result)
            },
            onDismiss = { showXboxSignInDialog = false }
        )
    }

    if (showMediaAppPicker) {
        MediaAppPickerDialog(
            installedApps = uiState.installedMediaApps,
            selectedPackages = uiState.preferences.controlledMediaApps,
            onTogglePackage = vm::toggleControlledMediaApp,
            onSelectAllAuto = vm::clearControlledMediaApps,
            onRefreshApps = vm::refreshInstalledMediaApps,
            onDismiss = { showMediaAppPicker = false }
        )
    }
}
