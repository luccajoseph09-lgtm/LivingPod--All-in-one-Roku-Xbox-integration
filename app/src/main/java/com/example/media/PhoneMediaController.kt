package com.example.media

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.MediaMetadata
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import com.example.data.InstalledMediaApp
import com.example.data.PhoneMediaState
import java.net.URI
import java.util.Locale

data class BroadcastTrackSnapshot(
    val packageName: String,
    val trackTitle: String,
    val artistName: String,
    val albumName: String = "",
    val artworkUri: String = "",
    val isPlaying: Boolean? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Play-Creator-Program-compliant phone media controller (NO NotificationListenerService,
 * NO QUERY_ALL_PACKAGES):
 * 1. Discovers installed music & 3rd-party audio apps via declared <queries> intents.
 * 2. Connects to MediaBrowserService apps via framework MediaBrowser -> MediaController
 *    to read live track title, artist, album art & playback state and dispatch targeted controls.
 * 3. Listens to standard public music metadata broadcasts (Spotify Device Broadcast Status,
 *    Poweramp, Samsung Music, Musicolet, Apple Music, Amazon Music, SoundCloud, AOSP Music).
 * 4. Routes Play/Pause/Prev/Next to selected MediaController -> targeted MEDIA_BUTTON receiver
 *    -> AudioManager.dispatchMediaKeyEvent fallback.
 */
class PhoneMediaController(private val context: Context) {

    companion object {
        private val KNOWN_MUSIC_APPS = mapOf(
            "com.spotify.music" to "Spotify",
            "com.spotify.lite" to "Spotify Lite",
            "com.google.android.apps.youtube.music" to "YouTube Music",
            "com.google.android.youtube" to "YouTube",
            "com.apple.android.music" to "Apple Music",
            "com.amazon.mp3" to "Amazon Music",
            "com.soundcloud.android" to "SoundCloud",
            "com.aspiro.tidal" to "TIDAL",
            "com.pandora.android" to "Pandora",
            "deezer.android.app" to "Deezer",
            "com.audible.application" to "Audible",
            "au.com.shiftyjelly.pocketcasts" to "Pocket Casts",
            "com.maxmpz.audioplayer" to "Poweramp",
            "in.krosbits.musicolet" to "Musicolet",
            "org.videolan.vlc" to "VLC",
            "com.foobar2000.foobar2000" to "foobar2000",
            "com.sec.android.app.music" to "Samsung Music",
            "com.kodarkooperativet.blackplayerex" to "BlackPlayer EX",
            "com.kodarkooperativet.blackplayerfree" to "BlackPlayer",
            "com.jetappfactory.jetaudio" to "jetAudio",
            "com.shaiban.audioplayer.mplayer" to "Pulsar",
            "code.name.monkey.retromusic" to "Retro Music",
            "tv.plex.labs.plexamp" to "Plexamp",
            "com.bandcamp.android" to "Bandcamp",
            "com.google.android.apps.podcasts" to "Google Podcasts",
            "com.iheartradio.android.phone" to "iHeartRadio",
            "com.sirius" to "SiriusXM"
        )

        /**
         * Media apps whose MediaBrowserService strictly allowlists only SystemUI,
         * Android Auto, Wear OS, or Google Assistant in onGetRoot(), causing Android's
         * framework MediaBrowser to fail with E/MediaBrowser: onConnectFailed for any
         * third-party caller. These apps remain selectable and controllable via
         * AudioManager, targeted MEDIA_BUTTON intents, and public metadata broadcasts.
         */
        private val RESTRICTED_BROWSER_SERVICES = setOf(
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube",
            "com.google.android.apps.podcasts",
            "com.google.android.music",
            "com.google.android.apps.books",
            "com.spotify.music",
            "com.spotify.lite",
            "com.apple.android.music",
            "com.amazon.mp3",
            "com.audible.application",
            "com.pandora.android",
            "com.sirius"
        )

        fun shouldConnectMediaBrowser(packageName: String): Boolean {
            if (packageName.isBlank()) return false
            return packageName !in RESTRICTED_BROWSER_SERVICES
        }

        val METADATA_BROADCAST_ACTIONS = listOf(
            "com.spotify.music.metadatachanged",
            "com.spotify.music.playbackstatechanged",
            "com.android.music.metachanged",
            "com.android.music.playstatechanged",
            "com.android.music.playbackcomplete",
            "com.maxmpz.audioplayer.TRACK_CHANGED",
            "com.maxmpz.audioplayer.STATUS_CHANGED",
            "com.amazon.mp3.metachanged",
            "com.amazon.mp3.playstatechanged",
            "com.apple.android.music.metachanged",
            "com.apple.android.music.playstatechanged",
            "com.soundcloud.android.metachanged",
            "com.soundcloud.android.playstatechanged",
            "com.sec.android.app.music.metachanged",
            "com.sec.android.app.music.playstatechanged",
            "com.miui.player.metachanged",
            "com.miui.player.playstatechanged",
            "com.sonyericsson.music.metachanged",
            "com.htc.music.metachanged",
            "fm.last.android.metachanged"
        )

        fun formatAppNameFromPackage(packageName: String): String {
            if (packageName.isBlank()) return ""
            KNOWN_MUSIC_APPS[packageName]?.let { return it }
            val segments = packageName.split('.').filter {
                it.isNotBlank() && it !in setOf("com", "org", "net", "android", "google", "apps", "app", "mobile")
            }
            val raw = segments.lastOrNull() ?: packageName.substringAfterLast('.')
            return raw.replace('_', ' ').replace('-', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { part ->
                    part.replaceFirstChar { ch -> ch.titlecase(Locale.US) }
                }
        }

        fun sanitizeArtworkUri(rawUri: String?): String {
            if (rawUri.isNullOrBlank()) return ""
            val trimmed = rawUri.trim()
            val scheme = runCatching { URI(trimmed).scheme?.lowercase(Locale.US) }.getOrNull()
            return if (scheme == "https" || scheme == "content") trimmed else ""
        }

        fun inferPackageFromBroadcastAction(action: String): String {
            return when {
                action.startsWith("com.spotify.music.") -> "com.spotify.music"
                action.startsWith("com.maxmpz.audioplayer.") -> "com.maxmpz.audioplayer"
                action.startsWith("com.amazon.mp3.") -> "com.amazon.mp3"
                action.startsWith("com.apple.android.music.") -> "com.apple.android.music"
                action.startsWith("com.soundcloud.android.") -> "com.soundcloud.android"
                action.startsWith("com.sec.android.app.music.") -> "com.sec.android.app.music"
                action.startsWith("com.miui.player.") -> "com.miui.player"
                else -> ""
            }
        }

        fun parseMetadataBroadcast(
            action: String,
            extras: Map<String, Any?>,
            previous: BroadcastTrackSnapshot? = null
        ): BroadcastTrackSnapshot? {
            if (action.isBlank()) return null

            val explicitPkg = (extras["package"] as? String)
                ?: (extras["scrobbling_source"] as? String)
                ?: (extras["app_package"] as? String)
                ?: inferPackageFromBroadcastAction(action)
                ?: ""

            val track = ((extras["track"] as? String)
                ?: (extras["title"] as? String)
                ?: (extras["trackName"] as? String)
                ?: (extras["name"] as? String)
                ?: "").trim()

            val artist = ((extras["artist"] as? String)
                ?: (extras["artistName"] as? String)
                ?: (extras["author"] as? String)
                ?: "").trim()

            val album = ((extras["album"] as? String)
                ?: (extras["albumName"] as? String)
                ?: "").trim()

            val rawArt = (extras["artwork"] as? String)
                ?: (extras["art_uri"] as? String)
                ?: (extras["album_art_uri"] as? String)
                ?: (extras["cover_uri"] as? String)
                ?: ""
            val artUri = sanitizeArtworkUri(rawArt)

            val playingExtra: Boolean? = when {
                extras["playing"] is Boolean -> extras["playing"] as Boolean
                extras["isplaying"] is Boolean -> extras["isplaying"] as Boolean
                extras["paused"] is Boolean -> !(extras["paused"] as Boolean)
                action.endsWith("playbackcomplete", ignoreCase = true) -> false
                else -> null
            }

            val resolvedPkg = explicitPkg.ifBlank { previous?.packageName.orEmpty() }
            val resolvedTrack = track.ifBlank { previous?.trackTitle.orEmpty() }
            val resolvedArtist = artist.ifBlank {
                if (track.isNotBlank()) "" else previous?.artistName.orEmpty()
            }
            val resolvedAlbum = album.ifBlank {
                if (track.isNotBlank()) "" else previous?.albumName.orEmpty()
            }
            val resolvedArt = artUri.ifBlank {
                if (track.isNotBlank()) "" else previous?.artworkUri.orEmpty()
            }

            if (resolvedTrack.isBlank() && playingExtra == null) return null

            return BroadcastTrackSnapshot(
                packageName = resolvedPkg,
                trackTitle = resolvedTrack,
                artistName = resolvedArtist,
                albumName = resolvedAlbum,
                artworkUri = resolvedArt,
                isPlaying = playingExtra ?: previous?.isPlaying
            )
        }

        fun matchesControlledApps(packageName: String, controlledApps: Set<String>): Boolean {
            if (controlledApps.isEmpty()) return true
            if (packageName.isBlank()) return false
            return packageName in controlledApps
        }
    }

    private data class BrowserSessionHandle(
        val packageName: String,
        val browser: MediaBrowser,
        var controller: MediaController? = null,
        var callback: MediaController.Callback? = null,
        var lastUpdatedMs: Long = 0L
    )

    private data class AppDiscoveryCache(
        val apps: List<InstalledMediaApp> = emptyList(),
        val browserServices: Map<String, ComponentName> = emptyMap(),
        val mediaButtonReceivers: Map<String, ComponentName> = emptyMap()
    )

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var onStateChangedCallback: ((PhoneMediaState) -> Unit)? = null
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null
    private var volumeReceiver: BroadcastReceiver? = null
    private var metadataBroadcastReceiver: BroadcastReceiver? = null

    private var controlledApps: Set<String> = emptySet()
    private var discoveryCache = AppDiscoveryCache()
    private val browserHandles = LinkedHashMap<String, BrowserSessionHandle>()
    private val rejectedBrowserPackages = HashSet<String>()
    private var latestBroadcastTrack: BroadcastTrackSnapshot? = null
    private var isObserving = false

    fun setControlledApps(packages: Set<String>) {
        if (controlledApps == packages) return
        controlledApps = packages
        // Clear broadcast cache if it no longer matches the selected apps filter
        latestBroadcastTrack?.let { snap ->
            if (!matchesControlledApps(snap.packageName, controlledApps)) {
                latestBroadcastTrack = null
            }
        }
        if (isObserving) {
            mainHandler.post {
                reconnectMediaBrowsers()
                emitCurrentState()
            }
        }
    }

    fun discoverInstalledMediaApps(): List<InstalledMediaApp> {
        val pm = context.packageManager
        val ownPkg = context.packageName
        val browserServices = LinkedHashMap<String, ComponentName>()
        val mediaButtonReceivers = LinkedHashMap<String, ComponentName>()
        val discoveredPackages = LinkedHashMap<String, String>()
        val iconCache = HashMap<String, Bitmap?>()

        // 1. MediaBrowserService apps (highest fidelity: live metadata + direct TransportControls)
        runCatching {
            val services = pm.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
            services.forEach { info ->
                val svc = info.serviceInfo ?: return@forEach
                val pkg = svc.packageName ?: return@forEach
                if (isExcludedPackage(pkg, ownPkg)) return@forEach
                val canBindService = svc.exported && svc.permission.isNullOrBlank() && shouldConnectMediaBrowser(pkg)
                if (canBindService) {
                    browserServices.putIfAbsent(pkg, ComponentName(pkg, svc.name))
                }
                if (!discoveredPackages.containsKey(pkg)) {
                    discoveredPackages[pkg] = resolveAppLabel(pm, pkg, info.loadLabel(pm)?.toString())
                    iconCache[pkg] = loadAppIconBitmap(pm, pkg)
                }
            }
        }

        // 2. CATEGORY_APP_MUSIC launcher apps
        runCatching {
            val musicIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
            pm.queryIntentActivities(musicIntent, 0).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (isExcludedPackage(pkg, ownPkg)) return@forEach
                if (!discoveredPackages.containsKey(pkg)) {
                    discoveredPackages[pkg] = resolveAppLabel(pm, pkg, info.loadLabel(pm)?.toString())
                    iconCache[pkg] = loadAppIconBitmap(pm, pkg)
                }
            }
        }

        // 3. ACTION_MEDIA_BUTTON receivers (3rd-party players supporting headset/dock buttons)
        runCatching {
            pm.queryBroadcastReceivers(Intent(Intent.ACTION_MEDIA_BUTTON), 0).forEach { info ->
                val act = info.activityInfo ?: return@forEach
                val pkg = act.packageName ?: return@forEach
                if (isExcludedPackage(pkg, ownPkg)) return@forEach
                mediaButtonReceivers.putIfAbsent(pkg, ComponentName(pkg, act.name))
                if (!discoveredPackages.containsKey(pkg)) {
                    discoveredPackages[pkg] = resolveAppLabel(pm, pkg, info.loadLabel(pm)?.toString())
                    iconCache[pkg] = loadAppIconBitmap(pm, pkg)
                }
            }
        }

        // 4. Audio VIEW handlers (local & 3rd-party audio players like VLC, Musicolet, Poweramp)
        runCatching {
            val audioIntent = Intent(Intent.ACTION_VIEW).setType("audio/*")
            pm.queryIntentActivities(audioIntent, 0).forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                if (isExcludedPackage(pkg, ownPkg)) return@forEach
                if (!discoveredPackages.containsKey(pkg)) {
                    discoveredPackages[pkg] = resolveAppLabel(pm, pkg, info.loadLabel(pm)?.toString())
                    iconCache[pkg] = loadAppIconBitmap(pm, pkg)
                }
            }
        }

        val apps = discoveredPackages.entries.map { (pkg, label) ->
            InstalledMediaApp(
                packageName = pkg,
                label = label,
                iconBitmap = iconCache[pkg],
                supportsMediaBrowser = browserServices.containsKey(pkg)
            )
        }.sortedWith(
            compareByDescending<InstalledMediaApp> { it.packageName in KNOWN_MUSIC_APPS }
                .thenByDescending { it.supportsMediaBrowser }
                .thenBy { it.label.lowercase(Locale.US) }
        )

        discoveryCache = AppDiscoveryCache(
            apps = apps,
            browserServices = browserServices,
            mediaButtonReceivers = mediaButtonReceivers
        )
        return apps
    }

    fun readState(): PhoneMediaState {
        val am = audioManager
        val maxVol = runCatching { am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull()
            ?.coerceAtLeast(1)
            ?: 15
        val curVol = runCatching { am?.getStreamVolume(AudioManager.STREAM_MUSIC) }
            .getOrNull()
            ?.coerceIn(0, maxVol)
            ?: 0
        val output = if (am != null) detectOutputDeviceLabel(am) else "Phone Speaker"
        val audioActive = runCatching { am?.isMusicActive == true }.getOrDefault(false)

        // Priority 1: Connected MediaBrowser -> MediaController session matching controlledApps
        val activeHandle = selectBestConnectedController()
        if (activeHandle != null) {
            val controller = activeHandle.controller
            val metadata = controller?.metadata
            val pbState = controller?.playbackState
            val title = extractTitle(metadata)
            val artist = extractArtist(metadata)
            val artBmp = extractArtworkBitmap(metadata) ?: findAppIcon(activeHandle.packageName)
            val artUri = extractArtworkUri(metadata)
            val sessionPlaying = pbState?.state == PlaybackState.STATE_PLAYING ||
                pbState?.state == PlaybackState.STATE_BUFFERING

            if (title.isNotBlank() || sessionPlaying) {
                return PhoneMediaState(
                    isPlaying = sessionPlaying || audioActive,
                    volumeLevel = curVol,
                    maxVolume = maxVol,
                    outputLabel = output,
                    trackTitle = title,
                    artistName = artist,
                    appName = resolveAppDisplayName(activeHandle.packageName),
                    appPackage = activeHandle.packageName,
                    albumArtBitmap = artBmp,
                    albumArtUri = artUri
                )
            }
        }

        // Priority 2: Recent public metadata broadcast (Spotify Device Broadcast Status, Poweramp, etc.)
        val broadcast = latestBroadcastTrack
        if (broadcast != null && matchesControlledApps(broadcast.packageName, controlledApps)) {
            val pkg = broadcast.packageName
            val playing = broadcast.isPlaying ?: audioActive
            return PhoneMediaState(
                isPlaying = playing || audioActive,
                volumeLevel = curVol,
                maxVolume = maxVol,
                outputLabel = output,
                trackTitle = broadcast.trackTitle,
                artistName = broadcast.artistName,
                appName = if (pkg.isNotBlank()) resolveAppDisplayName(pkg) else "",
                appPackage = pkg,
                albumArtBitmap = if (broadcast.artworkUri.isBlank() && pkg.isNotBlank()) findAppIcon(pkg) else null,
                albumArtUri = broadcast.artworkUri
            )
        }

        // Priority 3: Show user-selected controlled app (or system default music app) + live AudioManager state
        val preferredApp = resolvePreferredFallbackApp()
        return PhoneMediaState(
            isPlaying = audioActive,
            volumeLevel = curVol,
            maxVolume = maxVol,
            outputLabel = output,
            appName = preferredApp?.label.orEmpty(),
            appPackage = preferredApp?.packageName.orEmpty(),
            albumArtBitmap = preferredApp?.iconBitmap
        )
    }

    fun startObserving(onStateChanged: (PhoneMediaState) -> Unit) {
        onStateChangedCallback = onStateChanged
        isObserving = true

        if (discoveryCache.apps.isEmpty()) {
            discoverInstalledMediaApps()
        }

        emitCurrentState()

        val am = audioManager
        if (am != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && playbackCallback == null) {
            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    emitCurrentState()
                }
            }
            playbackCallback = cb
            runCatching { am.registerAudioPlaybackCallback(cb, mainHandler) }
        }

        if (volumeReceiver == null) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    emitCurrentState()
                }
            }
            volumeReceiver = receiver
            val filter = IntentFilter().apply {
                addAction("android.media.VOLUME_CHANGED_ACTION")
                addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
                addAction(Intent.ACTION_HEADSET_PLUG)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    @Suppress("DEPRECATION")
                    context.registerReceiver(receiver, filter)
                }
            }
        }

        registerMetadataBroadcastReceiver()
        mainHandler.post { reconnectMediaBrowsers() }
    }

    fun stopObserving() {
        isObserving = false
        onStateChangedCallback = null

        val am = audioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            playbackCallback?.let { cb ->
                runCatching { am?.unregisterAudioPlaybackCallback(cb) }
            }
            playbackCallback = null
        }
        volumeReceiver?.let { receiver ->
            runCatching { context.unregisterReceiver(receiver) }
        }
        volumeReceiver = null

        metadataBroadcastReceiver?.let { receiver ->
            runCatching { context.unregisterReceiver(receiver) }
        }
        metadataBroadcastReceiver = null

        mainHandler.post { disconnectAllMediaBrowsers() }
    }

    fun sendPlayPause() {
        val controller = selectBestConnectedController()?.controller
        if (controller != null) {
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            runCatching {
                if (playing) controller.transportControls.pause()
                else controller.transportControls.play()
                return
            }
        }
        if (sendTargetedMediaButton(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)) return
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun sendPrevious() {
        val controller = selectBestConnectedController()?.controller
        if (controller != null) {
            runCatching {
                controller.transportControls.skipToPrevious()
                return
            }
        }
        if (sendTargetedMediaButton(KeyEvent.KEYCODE_MEDIA_PREVIOUS)) return
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun sendNext() {
        val controller = selectBestConnectedController()?.controller
        if (controller != null) {
            runCatching {
                controller.transportControls.skipToNext()
                return
            }
        }
        if (sendTargetedMediaButton(KeyEvent.KEYCODE_MEDIA_NEXT)) return
        sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun sendMediaKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    fun setMediaVolume(level: Int) {
        val am = audioManager ?: return
        val maxVol = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
            .getOrDefault(15)
            .coerceAtLeast(1)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, level.coerceIn(0, maxVol), 0)
        }
    }

    fun openDefaultMusicApp(): Boolean {
        val targetPackage = selectBestConnectedController()?.packageName
            ?.takeIf { it.isNotBlank() }
            ?: latestBroadcastTrack?.packageName?.takeIf { it.isNotBlank() && matchesControlledApps(it, controlledApps) }
            ?: controlledApps.firstOrNull()

        if (!targetPackage.isNullOrBlank()) {
            val launch = runCatching {
                context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()
            if (launch != null) {
                return runCatching {
                    context.startActivity(launch)
                    true
                }.getOrDefault(false)
            }
        }

        return runCatching {
            val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun sendTargetedMediaButton(keyCode: Int): Boolean {
        if (controlledApps.isEmpty()) return false
        val targetPkg = selectBestConnectedController()?.packageName
            ?: latestBroadcastTrack?.packageName?.takeIf { it in controlledApps }
            ?: controlledApps.firstOrNull()
            ?: return false

        val receiverComponent = discoveryCache.mediaButtonReceivers[targetPkg]
        val now = SystemClock.uptimeMillis()
        return runCatching {
            val downIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                if (receiverComponent != null) component = receiverComponent else setPackage(targetPkg)
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            }
            val upIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                if (receiverComponent != null) component = receiverComponent else setPackage(targetPkg)
                putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            }
            context.sendBroadcast(downIntent)
            context.sendBroadcast(upIntent)
            true
        }.getOrDefault(false)
    }

    private fun registerMetadataBroadcastReceiver() {
        if (metadataBroadcastReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val bundle = intent.extras
                val extrasMap = HashMap<String, Any?>()
                if (bundle != null) {
                    @Suppress("DEPRECATION")
                    for (key in bundle.keySet()) {
                        extrasMap[key] = bundle.get(key)
                    }
                }
                val parsed = parseMetadataBroadcast(action, extrasMap, latestBroadcastTrack) ?: return
                if (!matchesControlledApps(parsed.packageName, controlledApps)) return
                latestBroadcastTrack = parsed
                emitCurrentState()
            }
        }
        metadataBroadcastReceiver = receiver
        val filter = IntentFilter().apply {
            METADATA_BROADCAST_ACTIONS.forEach { addAction(it) }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(receiver, filter)
            }
        }
    }

    private fun reconnectMediaBrowsers() {
        disconnectAllMediaBrowsers()
        if (!isObserving) return

        val eligibleServices = discoveryCache.browserServices.filterKeys { pkg ->
            shouldConnectMediaBrowser(pkg) && pkg !in rejectedBrowserPackages
        }
        val candidateServices = if (controlledApps.isNotEmpty()) {
            eligibleServices.filterKeys { it in controlledApps }
        } else {
            eligibleServices.entries.take(6).associate { it.key to it.value }
        }

        candidateServices.forEach { (pkg, component) ->
            connectSingleMediaBrowser(pkg, component)
        }
    }

    private fun connectSingleMediaBrowser(pkg: String, component: ComponentName) {
        if (!shouldConnectMediaBrowser(pkg) || pkg in rejectedBrowserPackages) return
        runCatching {
            lateinit var browser: MediaBrowser
            val connectionCallback = object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() {
                    runCatching {
                        val token = browser.sessionToken
                        val controller = MediaController(context, token)
                        val handle = browserHandles[pkg] ?: return
                        val ctrlCb = object : MediaController.Callback() {
                            override fun onMetadataChanged(metadata: MediaMetadata?) {
                                handle.lastUpdatedMs = System.currentTimeMillis()
                                emitCurrentState()
                            }

                            override fun onPlaybackStateChanged(state: PlaybackState?) {
                                handle.lastUpdatedMs = System.currentTimeMillis()
                                emitCurrentState()
                            }
                        }
                        controller.registerCallback(ctrlCb, mainHandler)
                        handle.controller = controller
                        handle.callback = ctrlCb
                        handle.lastUpdatedMs = System.currentTimeMillis()
                        emitCurrentState()
                    }
                }

                override fun onConnectionSuspended() {
                    detachBrowserHandle(pkg)
                }

                override fun onConnectionFailed() {
                    rejectedBrowserPackages.add(pkg)
                    detachBrowserHandle(pkg)
                }
            }
            browser = MediaBrowser(context, component, connectionCallback, Bundle.EMPTY)
            browserHandles[pkg] = BrowserSessionHandle(packageName = pkg, browser = browser)
            browser.connect()
        }
    }

    private fun detachBrowserHandle(pkg: String) {
        val handle = browserHandles.remove(pkg) ?: return
        runCatching {
            handle.callback?.let { cb -> handle.controller?.unregisterCallback(cb) }
        }
        runCatching {
            handle.browser.disconnect()
        }
    }

    private fun disconnectAllMediaBrowsers() {
        val keys = browserHandles.keys.toList()
        keys.forEach { detachBrowserHandle(it) }
    }

    private fun selectBestConnectedController(): BrowserSessionHandle? {
        val connected = browserHandles.values.filter {
            it.controller != null && matchesControlledApps(it.packageName, controlledApps)
        }
        if (connected.isEmpty()) return null

        // 1. Actively playing session
        connected.firstOrNull { handle ->
            val state = handle.controller?.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        }?.let { return it }

        // 2. Session that has a track title, most recently updated first
        connected.filter { extractTitle(it.controller?.metadata).isNotBlank() }
            .maxByOrNull { it.lastUpdatedMs }
            ?.let { return it }

        // 3. Most recently updated connected session
        return connected.maxByOrNull { it.lastUpdatedMs }
    }

    private fun extractTitle(metadata: MediaMetadata?): String {
        if (metadata == null) return ""
        return (metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "").trim()
    }

    private fun extractArtist(metadata: MediaMetadata?): String {
        if (metadata == null) return ""
        return (metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: "").trim()
    }

    private fun extractArtworkBitmap(metadata: MediaMetadata?): Bitmap? {
        if (metadata == null) return null
        return metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
    }

    private fun extractArtworkUri(metadata: MediaMetadata?): String {
        if (metadata == null) return ""
        val raw = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)
        return sanitizeArtworkUri(raw)
    }

    private fun resolvePreferredFallbackApp(): InstalledMediaApp? {
        if (controlledApps.isNotEmpty()) {
            discoveryCache.apps.firstOrNull { it.packageName in controlledApps }?.let { return it }
            val pkg = controlledApps.first()
            return InstalledMediaApp(
                packageName = pkg,
                label = resolveAppDisplayName(pkg),
                iconBitmap = findAppIcon(pkg)
            )
        }
        return discoveryCache.apps.firstOrNull()
    }

    private fun resolveAppDisplayName(pkg: String): String {
        discoveryCache.apps.firstOrNull { it.packageName == pkg }?.let { return it.label }
        return resolveAppLabel(context.packageManager, pkg, null)
    }

    private fun findAppIcon(pkg: String): Bitmap? {
        discoveryCache.apps.firstOrNull { it.packageName == pkg }?.iconBitmap?.let { return it }
        return loadAppIconBitmap(context.packageManager, pkg)
    }

    private fun isExcludedPackage(pkg: String, ownPkg: String): Boolean {
        return pkg.isBlank() ||
            pkg == ownPkg ||
            pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg.contains("resolver") ||
            pkg.contains("bluetooth")
    }

    private fun resolveAppLabel(pm: PackageManager, pkg: String, candidate: String?): String {
        val trimmed = candidate?.trim().orEmpty()
        if (trimmed.isNotBlank() && trimmed != pkg) return trimmed
        val appLabel = runCatching {
            val appInfo = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(appInfo).toString().trim()
        }.getOrNull().orEmpty()
        return if (appLabel.isNotBlank() && appLabel != pkg) appLabel else formatAppNameFromPackage(pkg)
    }

    private fun loadAppIconBitmap(pm: PackageManager, pkg: String): Bitmap? {
        return runCatching {
            val drawable = pm.getApplicationIcon(pkg)
            val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    private fun emitCurrentState() {
        onStateChangedCallback?.invoke(readState())
    }

    private fun detectOutputDeviceLabel(am: AudioManager): String {
        val devices = runCatching { am.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return "Phone Speaker"
        return when {
            devices.any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
            } -> "Bluetooth Audio"
            devices.any {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE
            } -> "Wired / USB Audio"
            else -> "Phone Speaker"
        }
    }
}
