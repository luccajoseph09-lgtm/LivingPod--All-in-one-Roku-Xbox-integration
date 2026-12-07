package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppBackgroundPreset
import com.example.data.AppThemeMode
import com.example.data.ClipDownloadState
import com.example.data.CommandFeedback
import com.example.data.CustomQuickToggle
import com.example.data.CustomQuickToggleActionType
import com.example.data.CustomizablePage
import com.example.data.DisplayScaleMode
import com.example.data.HubDestination
import com.example.data.HubNotificationCategory
import com.example.data.HubNotificationItem
import com.example.data.HubPreferencesRepository
import com.example.data.LayoutDefaults
import com.example.data.LiquidGlassConfig
import com.example.data.LivingPodUiState
import com.example.data.PageLayoutConfig
import com.example.data.PhoneBatteryState
import com.example.data.RokuApp
import com.example.data.RokuDevice
import com.example.data.XboxDevice
import com.example.data.XboxGameClip
import com.example.data.XboxLiveAuthStorage
import com.example.data.XboxLiveProfile
import com.example.data.XboxLiveSessionTokens
import com.example.data.XboxTabSection
import com.example.media.PhoneMediaController
import com.example.network.RokuEcpClient
import com.example.network.XboxClipDownloader
import com.example.network.XboxDirectResult
import com.example.network.XboxLiveClient
import com.example.network.XboxLocalClient
import com.example.network.XboxOAuthRedirectResult
import com.example.system.QuickSettingsController
import com.example.voice.HubVoiceAction
import com.example.voice.VoiceCommandParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LivingPodViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepo = HubPreferencesRepository(application)
    private val xboxLiveAuthStorage = XboxLiveAuthStorage(application)
    private val phoneMediaController = PhoneMediaController(application)
    val rokuClient = RokuEcpClient()
    private val xboxClient = XboxLocalClient()
    private val xboxLiveClient = XboxLiveClient()
    private val xboxClipDownloader = XboxClipDownloader()

    private val _uiState = MutableStateFlow(LivingPodUiState())
    val uiState: StateFlow<LivingPodUiState> = _uiState.asStateFlow()

    private var xboxLiveSession: XboxLiveSessionTokens? = null
    private var pollingJob: Job? = null
    private var feedbackClearJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepo.preferencesFlow.collectLatest { prefs ->
                val previousRokuIp = _uiState.value.preferences.rokuIp
                val previousXboxIp = _uiState.value.preferences.xboxIp
                _uiState.update { it.copy(preferences = prefs) }
                phoneMediaController.setControlledApps(prefs.controlledMediaApps)

                if (prefs.rokuIp != previousRokuIp && prefs.rokuIp.isNotBlank()) {
                    refreshRokuStatus(prefs.rokuIp, loadApps = true)
                }
                if (prefs.xboxIp != previousXboxIp && prefs.xboxIp.isNotBlank()) {
                    refreshXboxStatus(prefs.xboxIp)
                }
            }
        }
        refreshInstalledMediaApps()
        refreshQuickSystemState()
        viewModelScope.launch(Dispatchers.IO) {
            XboxClipDownloader.ensureClipDirectoryReady(application)
        }
        phoneMediaController.startObserving { mediaState ->
            val prevTitle = _uiState.value.phoneMediaState.trackTitle
            _uiState.update { it.copy(phoneMediaState = mediaState) }
            if (mediaState.trackTitle.isNotBlank() && mediaState.trackTitle != prevTitle) {
                val detail = listOf(mediaState.artistName, mediaState.appName)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { mediaState.outputLabel }
                recordNotification(
                    title = "Now Playing: ${mediaState.trackTitle}",
                    body = detail,
                    category = HubNotificationCategory.MEDIA
                )
            }
        }
        restoreXboxLiveSession()
        startStatusPolling()
    }

    override fun onCleared() {
        phoneMediaController.stopObserving()
        super.onCleared()
    }

    private fun restoreXboxLiveSession() {
        val saved = xboxLiveAuthStorage.loadSession() ?: return
        if (saved.isExpired()) {
            if (saved.refreshToken.isNotBlank()) {
                viewModelScope.launch {
                    xboxLiveClient.refreshXboxSession(saved.refreshToken).onSuccess { refreshed ->
                        xboxLiveSession = refreshed
                        xboxLiveAuthStorage.saveSession(refreshed)
                        _uiState.update {
                            it.copy(
                                xboxLiveLinked = true,
                                xboxLiveProfile = XboxLiveProfile(
                                    xuid = refreshed.xuid,
                                    gamertag = refreshed.gamertag.ifBlank { "Xbox Account" }
                                )
                            )
                        }
                        refreshXboxLiveData(silent = true)
                    }.onFailure {
                        xboxLiveAuthStorage.clearSession()
                    }
                }
            } else {
                xboxLiveAuthStorage.clearSession()
            }
            return
        }
        xboxLiveSession = saved
        _uiState.update {
            it.copy(
                xboxLiveLinked = true,
                xboxLiveProfile = XboxLiveProfile(
                    xuid = saved.xuid,
                    gamertag = saved.gamertag.ifBlank { "Xbox Account" }
                )
            )
        }
        refreshXboxLiveData(silent = true)
    }

    private fun startStatusPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            delay(500)
            var tick = 0
            while (isActive) {
                val prefs = _uiState.value.preferences
                if (prefs.rokuIp.isNotBlank()) {
                    refreshRokuStatus(
                        ip = prefs.rokuIp,
                        loadApps = _uiState.value.rokuApps.isEmpty()
                    )
                }
                if (prefs.xboxIp.isNotBlank()) {
                    refreshXboxStatus(prefs.xboxIp)
                }
                // Refresh live Xbox friends presence every ~64 seconds while account is linked
                if (tick > 0 && tick % 8 == 0 && xboxLiveSession != null) {
                    refreshXboxLiveData(silent = true)
                }
                tick++
                delay(8000)
            }
        }
    }

    fun selectDestination(destination: HubDestination) {
        _uiState.update { it.copy(destination = destination, isAmbientMode = false) }
    }

    fun selectXboxTabSection(section: XboxTabSection) {
        _uiState.update { it.copy(xboxTabSection = section) }
        if ((section == XboxTabSection.FRIENDS || section == XboxTabSection.CLIPS) &&
            xboxLiveSession != null &&
            (_uiState.value.xboxFriends.isEmpty() || _uiState.value.xboxGameClips.isEmpty())
        ) {
            refreshXboxLiveData(silent = true)
        }
    }

    fun openXboxFriendsFromHub() {
        _uiState.update {
            it.copy(
                destination = HubDestination.XBOX,
                xboxTabSection = XboxTabSection.FRIENDS,
                isAmbientMode = false
            )
        }
        if (xboxLiveSession != null) {
            refreshXboxLiveData(silent = true)
        }
    }

    // --- Phone Media Controls (MediaSessionManager + AudioManager) ---

    fun phoneMediaPrevious() {
        phoneMediaController.sendPrevious()
        viewModelScope.launch {
            delay(180)
            _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
        }
    }

    fun phoneMediaPlayPause() {
        phoneMediaController.sendPlayPause()
        viewModelScope.launch {
            delay(220)
            _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
        }
    }

    fun phoneMediaNext() {
        phoneMediaController.sendNext()
        viewModelScope.launch {
            delay(180)
            _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
        }
    }

    fun setPhoneMediaVolume(level: Int) {
        phoneMediaController.setMediaVolume(level)
        _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
    }

    fun openPhoneMusicApp() {
        val opened = phoneMediaController.openDefaultMusicApp()
        if (!opened) {
            showFeedback("Open Spotify, YouTube Music, or your music app to start playing", isError = false)
        }
    }

    fun refreshInstalledMediaApps() {
        viewModelScope.launch {
            val apps = withContext(Dispatchers.IO) {
                phoneMediaController.discoverInstalledMediaApps()
            }
            _uiState.update {
                it.copy(
                    installedMediaApps = apps,
                    phoneMediaState = phoneMediaController.readState()
                )
            }
        }
    }

    fun toggleControlledMediaApp(packageName: String) {
        val current = _uiState.value.preferences.controlledMediaApps
        val next = if (packageName in current) current - packageName else current + packageName
        viewModelScope.launch {
            preferencesRepo.setControlledMediaApps(next)
            phoneMediaController.setControlledApps(next)
            _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
        }
    }

    fun clearControlledMediaApps() {
        viewModelScope.launch {
            preferencesRepo.setControlledMediaApps(emptySet())
            phoneMediaController.setControlledApps(emptySet())
            _uiState.update { it.copy(phoneMediaState = phoneMediaController.readState()) }
            showFeedback("Media player set to All Apps (Auto)")
        }
    }

    fun downloadXboxClip(clip: XboxGameClip) {
        val existing = _uiState.value.clipDownloads[clip.id]
        if (existing?.isDownloading == true) return

        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    clipDownloads = state.clipDownloads + (
                        clip.id to ClipDownloadState(
                            clipId = clip.id,
                            progress = 0.05f,
                            isDownloading = true
                        )
                    )
                )
            }
            showFeedback("Downloading ${clip.titleName} clip…")

            val result = xboxClipDownloader.downloadClip(
                context = getApplication<Application>(),
                clip = clip,
                onProgress = { progress ->
                    _uiState.update { state ->
                        state.copy(
                            clipDownloads = state.clipDownloads + (
                                clip.id to ClipDownloadState(
                                    clipId = clip.id,
                                    progress = progress,
                                    isDownloading = true
                                )
                            )
                        )
                    }
                }
            )

            result.onSuccess { savedLabel ->
                _uiState.update { state ->
                    state.copy(
                        clipDownloads = state.clipDownloads + (
                            clip.id to ClipDownloadState(
                                clipId = clip.id,
                                progress = 1f,
                                isDownloading = false,
                                isCompleted = true,
                                savedLabel = savedLabel
                            )
                        )
                    )
                }
                showFeedback("Saved clip to $savedLabel")
            }.onFailure { err ->
                val msg = err.message ?: "Couldn't download Xbox clip"
                _uiState.update { state ->
                    state.copy(
                        clipDownloads = state.clipDownloads + (
                            clip.id to ClipDownloadState(
                                clipId = clip.id,
                                progress = 0f,
                                isDownloading = false,
                                isCompleted = false,
                                error = msg
                            )
                        )
                    )
                }
                showFeedback(msg, isError = true)
            }
        }
    }

    // --- Xbox Live Account Linking, Online Friends & Game Clips ---

    fun completeXboxLiveSignIn(redirectResult: XboxOAuthRedirectResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingXboxLive = true, xboxLiveError = null) }
            val sessionResult = when (redirectResult) {
                is XboxOAuthRedirectResult.AuthCode -> {
                    xboxLiveClient.exchangeAuthCodeForXboxSession(redirectResult.code)
                }
                is XboxOAuthRedirectResult.AccessToken -> {
                    xboxLiveClient.exchangeMicrosoftTokenForXboxSession(
                        redirectResult.accessToken,
                        redirectResult.refreshToken
                    )
                }
                is XboxOAuthRedirectResult.AuthError -> {
                    val msg = redirectResult.description.ifBlank { redirectResult.error }
                    Result.failure(IllegalStateException("Microsoft sign-in cancelled or failed: $msg"))
                }
            }

            sessionResult.onSuccess { session ->
                xboxLiveSession = session
                xboxLiveAuthStorage.saveSession(session)
                _uiState.update {
                    it.copy(
                        xboxLiveLinked = true,
                        xboxLiveProfile = XboxLiveProfile(
                            xuid = session.xuid,
                            gamertag = session.gamertag.ifBlank { "Xbox Account" }
                        ),
                        xboxLiveError = null
                    )
                }
                showFeedback("Linked Xbox account ${session.gamertag.ifBlank { "" }}".trim())
                refreshXboxLiveData(silent = true)
            }.onFailure { err ->
                val msg = err.message ?: "Couldn't link Xbox account"
                _uiState.update { it.copy(isLoadingXboxLive = false, xboxLiveError = msg) }
                showFeedback(msg, isError = true)
            }
        }
    }

    fun refreshXboxLiveData(silent: Boolean = false) {
        viewModelScope.launch {
            var session = xboxLiveSession
            if (session == null) {
                if (!silent) showFeedback("Sign in with Xbox to refresh friends & clips", isError = true)
                return@launch
            }
            if (session.isExpired()) {
                if (session.refreshToken.isNotBlank()) {
                    val refreshed = xboxLiveClient.refreshXboxSession(session.refreshToken).getOrNull()
                    if (refreshed != null) {
                        session = refreshed
                        xboxLiveSession = refreshed
                        xboxLiveAuthStorage.saveSession(refreshed)
                    } else {
                        xboxLiveSession = null
                        xboxLiveAuthStorage.clearSession()
                        _uiState.update { it.copy(xboxLiveLinked = false, xboxLiveError = "Session expired — sign in again") }
                        if (!silent) showFeedback("Xbox session expired — tap Sign in with Xbox", isError = true)
                        return@launch
                    }
                } else {
                    xboxLiveSession = null
                    xboxLiveAuthStorage.clearSession()
                    _uiState.update { it.copy(xboxLiveLinked = false, xboxLiveError = "Session expired — sign in again") }
                    if (!silent) showFeedback("Xbox session expired — tap Sign in with Xbox", isError = true)
                    return@launch
                }
            }

            _uiState.update { it.copy(isLoadingXboxLive = true, xboxLiveError = null) }
            val profileDeferred = async { xboxLiveClient.fetchProfile(session) }
            val friendsDeferred = async { xboxLiveClient.fetchFriends(session) }
            val clipsDeferred = async { xboxLiveClient.fetchGameClips(session) }

            val profileRes = profileDeferred.await()
            val friendsRes = friendsDeferred.await()
            val clipsRes = clipsDeferred.await()

            val firstErr = friendsRes.exceptionOrNull()?.message
                ?: clipsRes.exceptionOrNull()?.message

            _uiState.update { current ->
                current.copy(
                    xboxLiveProfile = profileRes.getOrNull() ?: current.xboxLiveProfile,
                    xboxFriends = friendsRes.getOrElse { current.xboxFriends },
                    xboxGameClips = clipsRes.getOrElse { current.xboxGameClips },
                    isLoadingXboxLive = false,
                    xboxLiveError = firstErr
                )
            }

            if (!silent) {
                if (firstErr != null) {
                    showFeedback(firstErr, isError = true)
                } else {
                    val online = _uiState.value.xboxFriends.count { it.isOnline }
                    val clips = _uiState.value.xboxGameClips.size
                    showFeedback("$online friends online • $clips clips loaded")
                }
            }
        }
    }

    fun unlinkXboxLiveAccount() {
        xboxLiveSession = null
        xboxLiveAuthStorage.clearSession()
        runCatching { CookieManager.getInstance().removeAllCookies(null) }
        _uiState.update {
            it.copy(
                xboxLiveLinked = false,
                xboxLiveProfile = null,
                xboxFriends = emptyList(),
                xboxGameClips = emptyList(),
                isLoadingXboxLive = false,
                xboxLiveError = null
            )
        }
        showFeedback("Xbox account unlinked")
    }

    fun setAmbientMode(enabled: Boolean) {
        _uiState.update { it.copy(isAmbientMode = enabled) }
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.preferences.keepScreenOn
        viewModelScope.launch {
            preferencesRepo.setKeepScreenOn(next)
            showFeedback(if (next) "Dock Awake enabled" else "Screen auto-sleep restored")
        }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setUse24HourClock(enabled) }
    }

    fun setUseMaterialYou(enabled: Boolean) {
        setThemeMode(if (enabled) AppThemeMode.MATERIAL_YOU else AppThemeMode.OBSIDIAN)
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferencesRepo.setThemeMode(mode)
            showFeedback("Theme switched to ${mode.label}")
        }
    }

    fun updateLiquidGlassConfig(config: LiquidGlassConfig) {
        val safe = config.normalized()
        // Update UI immediately for smooth 60fps live slider dragging
        _uiState.update { it.copy(preferences = it.preferences.copy(liquidGlass = safe)) }
        viewModelScope.launch {
            preferencesRepo.setLiquidGlassConfig(safe)
        }
    }

    fun resetLiquidGlassConfig() {
        val defaults = LiquidGlassConfig()
        _uiState.update { it.copy(preferences = it.preferences.copy(liquidGlass = defaults)) }
        viewModelScope.launch {
            preferencesRepo.setLiquidGlassConfig(defaults)
            showFeedback("Liquid Glass optics reset to defaults")
        }
    }

    fun setDisplayScaleMode(mode: DisplayScaleMode) {
        viewModelScope.launch {
            preferencesRepo.setDisplayScaleMode(mode)
            showFeedback("Display density set to ${mode.label}")
        }
    }

    // --- App Background Presets & Zero-Permission Gallery Wallpaper ---

    fun setBackgroundPreset(preset: AppBackgroundPreset) {
        _uiState.update { it.copy(preferences = it.preferences.copy(backgroundPreset = preset)) }
        viewModelScope.launch {
            preferencesRepo.setBackgroundPreset(preset)
            showFeedback("Background set to ${preset.label}")
        }
    }

    fun setBackgroundBlur(blur: Float) {
        val safe = blur.coerceIn(0f, 1f)
        _uiState.update { it.copy(preferences = it.preferences.copy(backgroundBlur = safe)) }
        viewModelScope.launch {
            preferencesRepo.setBackgroundBlur(safe)
        }
    }

    fun saveCustomGalleryBackground(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val savedPath = withContext(Dispatchers.IO) {
                runCatching {
                    // Clean up previous wallpaper files so Coil never displays a stale cache
                    app.filesDir.listFiles { file ->
                        file.name.startsWith("livingpod_custom_bg_")
                    }?.forEach { runCatching { it.delete() } }

                    val targetFile = File(app.filesDir, "livingpod_custom_bg_${System.currentTimeMillis()}.jpg")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        targetFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: return@runCatching null
                    if (targetFile.length() > 0L) targetFile.absolutePath else null
                }.getOrNull()
            }

            if (savedPath != null) {
                preferencesRepo.setCustomBackgroundPath(savedPath)
                showFeedback("Gallery wallpaper applied")
            } else {
                showFeedback("Couldn't load photo from gallery", isError = true)
            }
        }
    }

    // --- Control Center: Quick Settings & Recent Notifications ---

    fun refreshQuickSystemState() {
        val app = getApplication<Application>()
        val current = _uiState.value.quickSystemState
        val updated = QuickSettingsController.readSystemState(
            context = app,
            currentFlashlightOn = current.flashlightOn,
            currentBrightness = current.screenBrightness
        )
        _uiState.update { it.copy(quickSystemState = updated) }
    }

    fun toggleFlashlight() {
        val app = getApplication<Application>()
        val next = !_uiState.value.quickSystemState.flashlightOn
        val ok = QuickSettingsController.setFlashlight(app, next)
        if (ok) {
            _uiState.update { it.copy(quickSystemState = it.quickSystemState.copy(flashlightOn = next)) }
            showFeedback(if (next) "Flashlight turned on" else "Flashlight turned off")
        } else {
            showFeedback("Flashlight unavailable on this device", isError = true)
        }
    }

    fun togglePhoneMediaMute() {
        val app = getApplication<Application>()
        val muted = QuickSettingsController.toggleMediaMute(app)
        _uiState.update {
            it.copy(
                quickSystemState = it.quickSystemState.copy(mediaMuted = muted),
                phoneMediaState = phoneMediaController.readState()
            )
        }
        showFeedback(if (muted) "Phone sound muted" else "Phone sound unmuted")
    }

    fun setInAppBrightness(fraction: Float) {
        val safe = fraction.coerceIn(0.12f, 1f)
        _uiState.update {
            it.copy(quickSystemState = it.quickSystemState.copy(screenBrightness = safe))
        }
    }

    fun launchOtherApp(packageName: String) {
        val app = getApplication<Application>()
        val launched = QuickSettingsController.launchAppPackage(app, packageName)
        if (!launched) {
            showFeedback("Couldn't open selected app", isError = true)
        }
    }

    fun recordNotification(
        title: String,
        body: String,
        category: HubNotificationCategory = HubNotificationCategory.SYSTEM
    ) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isBlank()) return
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val newest = state.recentNotifications.firstOrNull()
            if (newest != null &&
                newest.title == cleanTitle &&
                newest.body == cleanBody &&
                (now - newest.timestampMillis) < 10_000L
            ) {
                return@update state
            }
            val item = HubNotificationItem(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                body = cleanBody,
                category = category,
                timestampMillis = now
            )
            state.copy(recentNotifications = (listOf(item) + state.recentNotifications).take(40))
        }
    }

    fun dismissNotification(id: String) {
        _uiState.update { state ->
            state.copy(recentNotifications = state.recentNotifications.filterNot { it.id == id })
        }
    }

    fun clearRecentNotifications() {
        _uiState.update { it.copy(recentNotifications = emptyList()) }
    }

    fun setRoomName(name: String) {
        viewModelScope.launch {
            preferencesRepo.setRoomName(name)
            showFeedback("Room updated to ${name.trim().ifBlank { "Living Room" }}")
        }
    }

    fun updateBatteryState(levelPercent: Int, isCharging: Boolean) {
        _uiState.update {
            it.copy(
                batteryState = PhoneBatteryState(
                    levelPercent = levelPercent.coerceIn(0, 100),
                    isCharging = isCharging
                )
            )
        }
    }

    fun addHostedWidget(widgetId: Int) {
        viewModelScope.launch {
            preferencesRepo.addHostedWidgetId(widgetId)
            showFeedback("Widget added to Widgets board")
        }
    }

    fun addHomepageWidget(widgetId: Int) {
        viewModelScope.launch {
            preferencesRepo.addHostedWidgetId(widgetId)
            preferencesRepo.addHomepageWidgetId(widgetId)
            showFeedback("Widget pinned to Hub Homepage")
        }
    }

    fun removeHomepageWidget(widgetId: Int) {
        viewModelScope.launch {
            preferencesRepo.removeHomepageWidgetId(widgetId)
            showFeedback("Widget unpinned from Homepage")
        }
    }

    fun toggleWidgetPinnedToHome(widgetId: Int) {
        val currentlyPinned = widgetId in _uiState.value.preferences.homepageWidgetIds
        viewModelScope.launch {
            if (currentlyPinned) {
                preferencesRepo.removeHomepageWidgetId(widgetId)
                showFeedback("Unpinned widget from Homepage")
            } else {
                preferencesRepo.addHomepageWidgetId(widgetId)
                showFeedback("Pinned widget to Hub Homepage")
            }
        }
    }

    fun reorderHostedWidgets(orderedIds: List<Int>) {
        viewModelScope.launch {
            preferencesRepo.setHostedWidgetIds(orderedIds)
        }
    }

    fun removeHostedWidget(widgetId: Int) {
        viewModelScope.launch {
            preferencesRepo.removeHostedWidgetId(widgetId)
            preferencesRepo.removeHomepageWidgetId(widgetId)
            showFeedback("Widget removed")
        }
    }

    // --- Page Layout Customization ---

    fun savePageLayout(page: CustomizablePage, config: PageLayoutConfig) {
        val normalized = LayoutDefaults.normalize(page, config)
        _uiState.update { state ->
            state.copy(
                preferences = state.preferences.copy(
                    pageLayouts = state.preferences.pageLayouts + (page to normalized)
                )
            )
        }
        viewModelScope.launch {
            preferencesRepo.savePageLayout(page, normalized)
            showFeedback("Saved ${page.title} layout")
        }
    }

    fun resetPageLayout(page: CustomizablePage) {
        val defaults = LayoutDefaults.defaultLayoutFor(page)
        _uiState.update { state ->
            state.copy(
                preferences = state.preferences.copy(
                    pageLayouts = state.preferences.pageLayouts + (page to defaults)
                )
            )
        }
        viewModelScope.launch {
            preferencesRepo.resetPageLayout(page)
            showFeedback("Reset ${page.title} layout to default")
        }
    }

    // --- Custom Quick Settings Toggles ---

    fun addCustomQuickToggle(toggle: CustomQuickToggle) {
        val updated = (_uiState.value.preferences.customQuickToggles + toggle).distinctBy { it.id }
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(customQuickToggles = updated))
        }
        viewModelScope.launch {
            preferencesRepo.saveCustomQuickToggles(updated)
            showFeedback("Added \"${toggle.label}\" to Quick Settings")
        }
    }

    fun removeCustomQuickToggle(id: String) {
        val updated = _uiState.value.preferences.customQuickToggles.filterNot { it.id == id }
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(customQuickToggles = updated))
        }
        viewModelScope.launch {
            preferencesRepo.saveCustomQuickToggles(updated)
            showFeedback("Removed custom Quick Settings toggle")
        }
    }

    fun toggleBuiltInQuickToggleVisibility(toggleId: String) {
        val current = _uiState.value.preferences.hiddenBuiltInQuickToggles
        val next = if (toggleId in current) current - toggleId else current + toggleId
        _uiState.update { state ->
            state.copy(preferences = state.preferences.copy(hiddenBuiltInQuickToggles = next))
        }
        viewModelScope.launch {
            preferencesRepo.setHiddenBuiltInQuickToggles(next)
        }
    }

    fun executeCustomQuickToggle(toggle: CustomQuickToggle, onStartVoice: () -> Unit) {
        val app = getApplication<Application>()
        when (toggle.actionType) {
            CustomQuickToggleActionType.ROKU_KEY -> {
                val key = toggle.actionPayload.ifBlank { "Home" }
                sendRokuKey(key, toggle.label)
            }
            CustomQuickToggleActionType.XBOX_WAKE -> wakeXbox()
            CustomQuickToggleActionType.XBOX_POWER_OFF -> powerOffXbox()
            CustomQuickToggleActionType.SCENE_PLAY_XBOX -> runPlayXboxScene()
            CustomQuickToggleActionType.SCENE_ALL_OFF -> runAllOffScene()
            CustomQuickToggleActionType.AMBIENT_CLOCK -> setAmbientMode(true)
            CustomQuickToggleActionType.VOICE_COMMAND -> onStartVoice()
            CustomQuickToggleActionType.LAUNCH_APP -> {
                if (toggle.actionPayload.isNotBlank()) {
                    launchOtherApp(toggle.actionPayload)
                } else {
                    showFeedback("No app assigned to ${toggle.label}", isError = true)
                }
            }
            CustomQuickToggleActionType.SYSTEM_SETTINGS -> {
                when (toggle.actionPayload.lowercase()) {
                    "wifi" -> QuickSettingsController.openWifiPanel(app)
                    "bluetooth" -> QuickSettingsController.openBluetoothSettings(app)
                    "volume" -> QuickSettingsController.openVolumePanel(app)
                    "display" -> QuickSettingsController.openDisplaySettings(app)
                    "dnd" -> QuickSettingsController.openDndSettings(app)
                    "cast" -> QuickSettingsController.openCastSettings(app)
                    "battery" -> QuickSettingsController.openBatterySaverSettings(app)
                    "notifications" -> QuickSettingsController.openNotificationHistory(app)
                    else -> QuickSettingsController.openDisplaySettings(app)
                }
            }
        }
    }

    fun setXboxHdmiInput(inputKey: String) {
        viewModelScope.launch {
            preferencesRepo.setXboxHdmiInput(inputKey)
            showFeedback("Xbox input set to ${formatHdmiLabel(inputKey)}")
        }
    }

    fun scanLocalNetwork() {
        if (_uiState.value.isScanningNetwork) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningNetwork = true) }
            val appContext = getApplication<Application>()
            val rokuDeferred = async { rokuClient.discoverRokuDevices(appContext) }
            val xboxDeferred = async { xboxClient.discoverXboxConsoles(appContext) }

            val rokus = rokuDeferred.await()
            val xboxes = xboxDeferred.await()

            _uiState.update {
                it.copy(
                    discoveredRokus = rokus,
                    discoveredXboxes = xboxes,
                    isScanningNetwork = false
                )
            }

            val total = rokus.size + xboxes.size
            if (total > 0) {
                showFeedback("Found ${rokus.size} Roku & ${xboxes.size} Xbox on Wi-Fi")
            } else {
                showFeedback(
                    "No devices auto-discovered — enter IP manually below",
                    isError = false
                )
            }
        }
    }

    fun selectDiscoveredRoku(device: RokuDevice) {
        saveRokuConfig(device.ip, device.name)
    }

    fun selectDiscoveredXbox(device: XboxDevice) {
        val current = _uiState.value.preferences
        saveXboxConfig(
            ip = device.ip,
            name = device.name,
            liveId = device.liveId.ifBlank { current.xboxLiveId },
            mac = device.macAddress.ifBlank { current.xboxMac }
        )
    }

    fun saveRokuConfig(ip: String, name: String) {
        viewModelScope.launch {
            preferencesRepo.saveRokuConfig(ip, name)
            if (ip.isNotBlank()) {
                testRokuConnection(ip)
            } else {
                _uiState.update { it.copy(rokuOnline = false, rokuDevice = null, rokuApps = emptyList()) }
                showFeedback("Roku TV cleared")
            }
        }
    }

    fun testRokuConnection(ipOverride: String? = null) {
        val ip = (ipOverride ?: _uiState.value.preferences.rokuIp).trim()
        if (ip.isEmpty()) {
            showFeedback("Enter your Roku TV IP address first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val infoResult = rokuClient.fetchDeviceInfo(ip)
            infoResult.onSuccess { device ->
                preferencesRepo.saveRokuConfig(ip, device.name)
                val apps = rokuClient.fetchInstalledApps(ip).getOrDefault(emptyList())
                val active = rokuClient.fetchActiveState(ip).getOrDefault(_uiState.value.rokuMediaState)
                _uiState.update {
                    it.copy(
                        rokuOnline = true,
                        rokuDevice = device,
                        rokuApps = apps,
                        rokuMediaState = active,
                        isBusyAction = false
                    )
                }
                showFeedback("Connected to ${device.name} (${apps.size} apps)")
            }.onFailure { err ->
                _uiState.update { it.copy(rokuOnline = false, isBusyAction = false) }
                showFeedback("Couldn't reach Roku at $ip (${err.message ?: "check Wi-Fi"})", isError = true)
            }
        }
    }

    fun saveXboxConfig(ip: String, name: String, liveId: String, mac: String) {
        viewModelScope.launch {
            preferencesRepo.saveXboxConfig(ip, name, liveId, mac)
            if (ip.isNotBlank()) {
                val appContext = getApplication<Application>()
                val direct = xboxClient.queryXboxDirect(ip, appContext)
                if (direct != null) {
                    val resolvedLiveId = liveId.ifBlank { direct.liveId }
                    val resolvedName = name.ifBlank { direct.name }
                    if (resolvedLiveId != liveId) {
                        preferencesRepo.saveXboxConfig(ip, resolvedName, resolvedLiveId, mac)
                    }
                    _uiState.update { it.copy(xboxOnline = true) }
                    showFeedback(
                        if (resolvedLiveId.isNotBlank()) "Saved & reached $resolvedName • Live ID ready"
                        else "Saved & reached $resolvedName on Wi-Fi"
                    )
                } else {
                    val reachable = xboxClient.checkXboxReachable(ip, appContext)
                    _uiState.update { it.copy(xboxOnline = reachable) }
                    showFeedback(
                        if (reachable) "Saved & reached $name on Wi-Fi"
                        else "Saved $name (currently asleep or unreachable)"
                    )
                }
            } else {
                _uiState.update { it.copy(xboxOnline = false) }
                showFeedback("Xbox settings saved")
            }
        }
    }

    fun testXboxConnection(ipOverride: String? = null) {
        val ip = (ipOverride ?: _uiState.value.preferences.xboxIp).trim()
        if (ip.isEmpty()) {
            showFeedback("Enter your Xbox IP address first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val appContext = getApplication<Application>()
            val directInfo = xboxClient.queryXboxDirect(ip, appContext)
            if (directInfo != null) {
                val prefs = _uiState.value.preferences
                val resolvedLiveId = directInfo.liveId.ifBlank { prefs.xboxLiveId }
                val resolvedName = directInfo.name.ifBlank { prefs.xboxName }
                if (resolvedLiveId != prefs.xboxLiveId || ip != prefs.xboxIp) {
                    preferencesRepo.saveXboxConfig(ip, resolvedName, resolvedLiveId, prefs.xboxMac)
                }
                _uiState.update { it.copy(xboxOnline = true, isBusyAction = false) }
                showFeedback(
                    if (directInfo.liveId.isNotBlank()) {
                        "Connected to $resolvedName • Live ID detected"
                    } else {
                        "Connected to $resolvedName at $ip"
                    }
                )
            } else {
                val reachable = xboxClient.checkXboxReachable(ip, appContext)
                _uiState.update { it.copy(xboxOnline = reachable, isBusyAction = false) }
                showFeedback(
                    if (reachable) "Xbox responded at $ip"
                    else "No reply from $ip — Xbox may be asleep or on another Wi-Fi",
                    isError = !reachable
                )
            }
        }
    }

    fun refreshAll() {
        val prefs = _uiState.value.preferences
        viewModelScope.launch {
            if (prefs.rokuIp.isNotBlank()) refreshRokuStatus(prefs.rokuIp, loadApps = true)
            if (prefs.xboxIp.isNotBlank()) refreshXboxStatus(prefs.xboxIp)
            showFeedback("Refreshed device status")
        }
    }

    private suspend fun refreshRokuStatus(ip: String, loadApps: Boolean) {
        val infoResult = rokuClient.fetchDeviceInfo(ip)
        if (infoResult.isSuccess) {
            val device = infoResult.getOrNull()
            val active = rokuClient.fetchActiveState(ip).getOrDefault(_uiState.value.rokuMediaState)
            val apps = if (loadApps) {
                rokuClient.fetchInstalledApps(ip).getOrDefault(_uiState.value.rokuApps)
            } else {
                _uiState.value.rokuApps
            }
            _uiState.update {
                it.copy(
                    rokuOnline = true,
                    rokuDevice = device ?: it.rokuDevice,
                    rokuMediaState = active,
                    rokuApps = apps
                )
            }
        } else {
            _uiState.update { it.copy(rokuOnline = false) }
        }
    }

    private suspend fun refreshXboxStatus(ip: String) {
        val appContext = getApplication<Application>()
        val direct = xboxClient.queryXboxDirect(ip, appContext)
        if (direct != null) {
            val prefs = _uiState.value.preferences
            if (prefs.xboxLiveId.isBlank() && direct.liveId.isNotBlank()) {
                preferencesRepo.saveXboxConfig(
                    ip = prefs.xboxIp,
                    name = prefs.xboxName.ifBlank { direct.name },
                    liveId = direct.liveId,
                    mac = prefs.xboxMac
                )
            }
            _uiState.update { it.copy(xboxOnline = true) }
        } else {
            val online = xboxClient.checkXboxReachable(ip, appContext)
            _uiState.update { it.copy(xboxOnline = online) }
        }
    }

    fun sendRokuKey(key: String, friendlyLabel: String? = null) {
        val ip = _uiState.value.preferences.rokuIp
        if (ip.isBlank()) {
            showFeedback("Pair your Roku TV in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            rokuClient.sendKeypress(ip, key).onSuccess {
                friendlyLabel?.let { showFeedback(it) }
                if (key == "Home" || key.startsWith("Input") || key == "Play") {
                    delay(450)
                    refreshRokuStatus(ip, loadApps = false)
                }
            }.onFailure {
                showFeedback("Roku didn't respond — check TV Wi-Fi", isError = true)
            }
        }
    }

    fun sendRokuText(text: String) {
        val ip = _uiState.value.preferences.rokuIp
        if (ip.isBlank()) {
            showFeedback("Pair your Roku TV in Devices first", isError = true)
            return
        }
        if (text.isBlank()) return
        viewModelScope.launch {
            rokuClient.sendText(ip, text).onSuccess {
                showFeedback("Sent \"$text\" to Roku")
            }.onFailure {
                showFeedback("Failed to send text to Roku", isError = true)
            }
        }
    }

    fun launchRokuApp(app: RokuApp) {
        val ip = _uiState.value.preferences.rokuIp
        if (ip.isBlank()) {
            showFeedback("Pair your Roku TV in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            rokuClient.launchApp(ip, app.id).onSuccess {
                showFeedback("Launching ${app.name}")
                delay(650)
                refreshRokuStatus(ip, loadApps = false)
            }.onFailure {
                showFeedback("Couldn't launch ${app.name}", isError = true)
            }
        }
    }

    fun wakeXbox() {
        val prefs = _uiState.value.preferences
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val appContext = getApplication<Application>()
            val result = xboxClient.wakeXbox(appContext, prefs.xboxIp, prefs.xboxLiveId, prefs.xboxMac)
            result.onSuccess { outcome ->
                if (outcome.detectedLiveId.isNotBlank() && prefs.xboxLiveId.isBlank()) {
                    preferencesRepo.saveXboxConfig(
                        ip = prefs.xboxIp,
                        name = prefs.xboxName,
                        liveId = outcome.detectedLiveId,
                        mac = prefs.xboxMac
                    )
                }
                if (outcome.confirmedAwake) {
                    _uiState.update { it.copy(xboxOnline = true) }
                }
                showFeedback(outcome.summary, isError = false)
                if (!outcome.confirmedAwake && prefs.xboxIp.isNotBlank()) {
                    delay(2000)
                    refreshXboxStatus(prefs.xboxIp)
                }
            }.onFailure { err ->
                showFeedback(err.message ?: "Configure Xbox Live ID in Devices", isError = true)
            }
            _uiState.update { it.copy(isBusyAction = false) }
        }
    }

    /**
     * Turns off ONLY the Xbox console directly over SmartGlass UDP:5050 (MessageType 0x0039).
     * Uses linked Xbox Live credentials as fallback if the Xbox restricts anonymous guests.
     * Never sends any command to the Roku TV.
     */
    fun powerOffXbox() {
        val prefs = _uiState.value.preferences
        if (prefs.xboxIp.isBlank()) {
            showFeedback("Enter your Xbox IP address in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val session = xboxLiveSession
            val result = xboxClient.powerOffXboxDirect(
                ip = prefs.xboxIp,
                liveId = prefs.xboxLiveId,
                userHash = session?.userHash.orEmpty(),
                xstsToken = session?.xstsToken.orEmpty()
            )
            when (result) {
                is XboxDirectResult.Success -> {
                    showFeedback(result.detail)
                    _uiState.update { it.copy(xboxOnline = false) }
                    delay(2500)
                    refreshXboxStatus(prefs.xboxIp)
                }
                is XboxDirectResult.Failure -> {
                    showFeedback(result.reason, isError = true)
                }
            }
            _uiState.update { it.copy(isBusyAction = false) }
        }
    }

    /** Sends a direct Xbox SmartGlass gamepad button press exclusively to the Xbox console. */
    fun sendXboxGamepad(buttonMask: Int, label: String) {
        val ip = _uiState.value.preferences.xboxIp
        if (ip.isBlank()) {
            showFeedback("Enter your Xbox IP in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            val session = xboxLiveSession
            val result = xboxClient.sendGamepadButton(
                ip = ip,
                buttonMask = buttonMask,
                label = label,
                userHash = session?.userHash.orEmpty(),
                xstsToken = session?.xstsToken.orEmpty()
            )
            when (result) {
                is XboxDirectResult.Success -> showFeedback(result.detail)
                is XboxDirectResult.Failure -> showFeedback(result.reason, isError = true)
            }
        }
    }

    /** Sends a direct Xbox SmartGlass media command exclusively to the Xbox console. */
    fun sendXboxMedia(commandId: Int, label: String) {
        val ip = _uiState.value.preferences.xboxIp
        if (ip.isBlank()) {
            showFeedback("Enter your Xbox IP in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            val session = xboxLiveSession
            val result = xboxClient.sendMediaCommand(
                ip = ip,
                commandId = commandId,
                label = label,
                userHash = session?.userHash.orEmpty(),
                xstsToken = session?.xstsToken.orEmpty()
            )
            when (result) {
                is XboxDirectResult.Success -> showFeedback(result.detail)
                is XboxDirectResult.Failure -> showFeedback(result.reason, isError = true)
            }
        }
    }

    /** One-tap Hub scene: Wake Xbox + Wake Roku TV + switch TV to Xbox HDMI */
    fun runPlayXboxScene() {
        val prefs = _uiState.value.preferences
        if (prefs.rokuIp.isBlank() && prefs.xboxLiveId.isBlank() && prefs.xboxMac.isBlank()) {
            showFeedback("Set up Roku TV or Xbox in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val steps = mutableListOf<String>()

            if (prefs.xboxLiveId.isNotBlank() || prefs.xboxMac.isNotBlank() || prefs.xboxIp.isNotBlank()) {
                val appContext = getApplication<Application>()
                val wakeRes = xboxClient.wakeXbox(appContext, prefs.xboxIp, prefs.xboxLiveId, prefs.xboxMac)
                wakeRes.onSuccess { outcome ->
                    if (outcome.confirmedAwake) {
                        _uiState.update { it.copy(xboxOnline = true) }
                    }
                    steps.add(if (outcome.confirmedAwake) "Woke ${prefs.xboxName}" else "Sent wake to ${prefs.xboxName}")
                }
            }

            if (prefs.rokuIp.isNotBlank()) {
                rokuClient.sendKeypress(prefs.rokuIp, "PowerOn")
                delay(280)
                val hdmiRes = rokuClient.sendKeypress(prefs.rokuIp, prefs.xboxHdmiInput)
                if (hdmiRes.isSuccess) steps.add("Switched TV to ${formatHdmiLabel(prefs.xboxHdmiInput)}")
                delay(500)
                refreshRokuStatus(prefs.rokuIp, loadApps = false)
            }

            _uiState.update { it.copy(isBusyAction = false) }
            if (steps.isNotEmpty()) {
                showFeedback(steps.joinToString(" • "))
            } else {
                showFeedback("Could not reach TV or Xbox — verify Wi-Fi & settings", isError = true)
            }
        }
    }

    /** One-tap Hub scene: Wake Roku TV & open Home screen */
    fun runMovieNightScene() {
        val ip = _uiState.value.preferences.rokuIp
        if (ip.isBlank()) {
            showFeedback("Pair your Roku TV in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            rokuClient.sendKeypress(ip, "PowerOn")
            delay(250)
            val res = rokuClient.sendKeypress(ip, "Home")
            delay(500)
            refreshRokuStatus(ip, loadApps = false)
            _uiState.update { it.copy(isBusyAction = false) }
            if (res.isSuccess) {
                showFeedback("Roku TV ready on Home screen")
            } else {
                showFeedback("Couldn't reach Roku TV", isError = true)
            }
        }
    }

    /** One-tap Hub scene: Turns off BOTH Roku TV and Xbox console */
    fun runAllOffScene() {
        val prefs = _uiState.value.preferences
        if (prefs.rokuIp.isBlank() && prefs.xboxIp.isBlank()) {
            showFeedback("Pair your Roku TV or Xbox in Devices first", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusyAction = true) }
            val completed = mutableListOf<String>()

            val session = xboxLiveSession
            val xboxJob = if (prefs.xboxIp.isNotBlank()) {
                async {
                    xboxClient.powerOffXboxDirect(
                        ip = prefs.xboxIp,
                        liveId = prefs.xboxLiveId,
                        userHash = session?.userHash.orEmpty(),
                        xstsToken = session?.xstsToken.orEmpty()
                    )
                }
            } else null

            val rokuJob = if (prefs.rokuIp.isNotBlank()) {
                async { rokuClient.sendKeypress(prefs.rokuIp, "PowerOff") }
            } else null

            val xboxRes = xboxJob?.await()
            val rokuRes = rokuJob?.await()

            if (rokuRes?.isSuccess == true) {
                completed.add(prefs.rokuName)
                _uiState.update { it.copy(rokuOnline = false) }
            }
            if (xboxRes is XboxDirectResult.Success) {
                completed.add(prefs.xboxName)
                _uiState.update { it.copy(xboxOnline = false) }
            }

            _uiState.update { it.copy(isBusyAction = false) }
            if (completed.isNotEmpty()) {
                showFeedback("Powered off ${completed.joinToString(" & ")}")
            } else {
                val errDetail = (xboxRes as? XboxDirectResult.Failure)?.reason
                    ?: "Couldn't reach Roku TV or Xbox"
                showFeedback(errDetail, isError = true)
            }
        }
    }

    fun onVoiceListeningChanged(listening: Boolean, partial: String = "") {
        _uiState.update {
            it.copy(
                isListeningVoice = listening,
                voicePartialText = if (listening) partial else "",
                voiceRmsDb = if (listening) it.voiceRmsDb else 0f
            )
        }
    }

    fun onVoiceRmsChanged(rmsDb: Float) {
        _uiState.update { it.copy(voiceRmsDb = rmsDb.coerceIn(0f, 12f)) }
    }

    fun handleVoiceTranscript(transcript: String) {
        onVoiceListeningChanged(false)
        when (val action = VoiceCommandParser.parse(transcript)) {
            HubVoiceAction.PlayXboxScene -> runPlayXboxScene()
            HubVoiceAction.MovieNightScene -> runMovieNightScene()
            HubVoiceAction.AllOffScene -> runAllOffScene()
            HubVoiceAction.WakeXbox -> wakeXbox()
            HubVoiceAction.PowerOffXbox -> powerOffXbox()
            HubVoiceAction.ToggleAmbientMode -> setAmbientMode(!_uiState.value.isAmbientMode)
            is HubVoiceAction.RokuKey -> sendRokuKey(action.key, action.label)
            is HubVoiceAction.LaunchAppQuery -> {
                val match = _uiState.value.rokuApps.firstOrNull { app ->
                    app.name.contains(action.query, ignoreCase = true)
                }
                if (match != null) {
                    launchRokuApp(match)
                } else {
                    showFeedback("No installed Roku app matched \"${action.query}\"", isError = true)
                }
            }
            is HubVoiceAction.Unrecognized -> {
                showFeedback("Heard \"${action.transcript}\" — try \"Play Xbox\" or \"Volume up\"", isError = true)
            }
        }
    }

    fun showFeedback(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(feedback = CommandFeedback(message, isError)) }
        val lower = message.lowercase()
        val category = when {
            lower.contains("clip") || lower.contains("saved clip") || lower.contains("downloading") ->
                HubNotificationCategory.DOWNLOAD
            lower.contains("xbox") || lower.contains("friends") ->
                HubNotificationCategory.XBOX
            lower.contains("roku") || lower.contains("hdmi") || lower.contains("tv") || lower.contains("powered off") ->
                HubNotificationCategory.DEVICE
            lower.contains("media") || lower.contains("music") || lower.contains("spotify") ->
                HubNotificationCategory.MEDIA
            else -> HubNotificationCategory.SYSTEM
        }
        val title = when (category) {
            HubNotificationCategory.DOWNLOAD -> "Xbox Game Clips"
            HubNotificationCategory.XBOX -> "Xbox Activity"
            HubNotificationCategory.DEVICE -> "Living Room TV"
            HubNotificationCategory.MEDIA -> "Media Controls"
            HubNotificationCategory.SYSTEM -> if (isError) "System Notice" else "LivingPod"
        }
        recordNotification(title = title, body = message, category = category)

        feedbackClearJob?.cancel()
        feedbackClearJob = viewModelScope.launch {
            delay(3600)
            _uiState.update { it.copy(feedback = null) }
        }
    }

    fun formatHdmiLabel(inputKey: String): String = when (inputKey) {
        "InputHDMI1" -> "HDMI 1"
        "InputHDMI2" -> "HDMI 2"
        "InputHDMI3" -> "HDMI 3"
        "InputHDMI4" -> "HDMI 4"
        "InputTuner" -> "Live TV"
        else -> inputKey.removePrefix("Input")
    }
}
