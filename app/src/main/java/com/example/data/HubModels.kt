package com.example.data

import android.graphics.Bitmap

enum class HubDestination {
    HUB,
    ROKU,
    XBOX,
    WIDGETS,
    DEVICES,
    SETTINGS,
    CONTROL_CENTER
}

enum class AppThemeMode(val label: String, val subtitle: String) {
    OBSIDIAN("Obsidian", "Nocturnal OLED dark with warm amber glow"),
    MATERIAL_YOU("Material You", "Dynamic translucent tones from your wallpaper"),
    LIQUID_GLASS("Liquid Glass", "iOS 27 optical refraction, depth & specular glass")
}

enum class AppBackgroundPreset(val label: String) {
    AUTO_THEME("Theme Auto"),
    LIQUID_AURORA("Liquid Aurora"),
    PRISM_OCEAN("Prism Ocean"),
    COSMIC_WAVES("Cosmic Waves"),
    SUNSET_SILK("Sunset Silk"),
    EMERALD_GLASS("Emerald Mist"),
    GALLERY("My Gallery")
}

data class LiquidGlassConfig(
    val depth: Float = 0.62f,
    val refraction: Float = 0.72f,
    val blur: Float = 0.65f,
    val specularity: Float = 0.78f,
    val tintStrength: Float = 0.52f,
    val tintHue: Float = 195f,
    val tintSaturation: Float = 0.68f
) {
    fun normalized(): LiquidGlassConfig {
        val wrappedHue = ((tintHue % 360f) + 360f) % 360f
        return LiquidGlassConfig(
            depth = depth.coerceIn(0f, 1f),
            refraction = refraction.coerceIn(0f, 1f),
            blur = blur.coerceIn(0f, 1f),
            specularity = specularity.coerceIn(0f, 1f),
            tintStrength = tintStrength.coerceIn(0f, 1f),
            tintHue = wrappedHue,
            tintSaturation = tintSaturation.coerceIn(0f, 1f)
        )
    }
}

enum class HubNotificationCategory {
    DEVICE,
    XBOX,
    MEDIA,
    DOWNLOAD,
    SYSTEM
}

data class HubNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val category: HubNotificationCategory = HubNotificationCategory.SYSTEM,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class QuickSystemState(
    val wifiConnected: Boolean = false,
    val wifiLabel: String = "Wi-Fi",
    val bluetoothEnabled: Boolean = false,
    val flashlightAvailable: Boolean = true,
    val flashlightOn: Boolean = false,
    val mediaMuted: Boolean = false,
    val screenBrightness: Float = 0.75f
)

enum class XboxTabSection {
    REMOTE,
    FRIENDS,
    CLIPS
}

enum class DisplayScaleMode(val label: String, val description: String) {
    AUTO("Auto DPI", "Adapts automatically to your screen DPI & display size"),
    COMPACT("Compact", "Tighter layout to fit more controls at once"),
    BALANCED("Balanced", "Comfortable spacing for everyday phone & dock use"),
    SPACIOUS("Spacious", "Airy, large-target tabletop display look")
}

data class PhoneBatteryState(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
)

data class InstalledMediaApp(
    val packageName: String,
    val label: String,
    val iconBitmap: Bitmap? = null,
    val supportsMediaBrowser: Boolean = false
)

data class ClipDownloadState(
    val clipId: String,
    val progress: Float = 0f,
    val isDownloading: Boolean = false,
    val isCompleted: Boolean = false,
    val savedLabel: String = "",
    val error: String? = null
)

data class PhoneMediaState(
    val isPlaying: Boolean = false,
    val volumeLevel: Int = 5,
    val maxVolume: Int = 15,
    val outputLabel: String = "Phone Speaker",
    val trackTitle: String = "",
    val artistName: String = "",
    val appName: String = "",
    val appPackage: String = "",
    val albumArtBitmap: Bitmap? = null,
    val albumArtUri: String = ""
)

data class XboxLiveProfile(
    val xuid: String,
    val gamertag: String,
    val gamerpicUrl: String = "",
    val gamerscore: String = ""
)

data class XboxFriend(
    val xuid: String,
    val gamertag: String,
    val displayName: String = "",
    val gamerpicUrl: String = "",
    val isOnline: Boolean = false,
    val presenceState: String = "Offline",
    val presenceText: String = "Offline",
    val isFavorite: Boolean = false
)

data class XboxGameClip(
    val id: String,
    val titleName: String,
    val clipName: String = "",
    val dateRecorded: String = "",
    val durationSeconds: Int = 0,
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val views: Int = 0
)

data class RokuDevice(
    val ip: String,
    val name: String,
    val modelName: String = "Roku TV",
    val serialNumber: String = "",
    val isOnline: Boolean = true
)

data class RokuApp(
    val id: String,
    val name: String,
    val type: String = "appl",
    val version: String = ""
)

data class RokuMediaState(
    val activeAppId: String = "",
    val activeAppName: String = "",
    val playerState: String = "",
    val isPlaying: Boolean = false
)

data class XboxDevice(
    val ip: String,
    val name: String,
    val liveId: String = "",
    val macAddress: String = "",
    val isOnline: Boolean = false
)

data class HubPreferences(
    val roomName: String = "Living Room",
    val rokuIp: String = "",
    val rokuName: String = "Roku TV",
    val xboxIp: String = "",
    val xboxName: String = "Xbox",
    val xboxLiveId: String = "",
    val xboxMac: String = "",
    val xboxHdmiInput: String = "InputHDMI1",
    val keepScreenOn: Boolean = true,
    val use24HourClock: Boolean = false,
    val useMaterialYou: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.OBSIDIAN,
    val liquidGlass: LiquidGlassConfig = LiquidGlassConfig(),
    val backgroundPreset: AppBackgroundPreset = AppBackgroundPreset.AUTO_THEME,
    val customBackgroundPath: String = "",
    val backgroundBlur: Float = 0.14f,
    val displayScaleMode: DisplayScaleMode = DisplayScaleMode.AUTO,
    val hostedWidgetIds: List<Int> = emptyList(),
    val homepageWidgetIds: List<Int> = emptyList(),
    val pageLayouts: Map<CustomizablePage, PageLayoutConfig> = LayoutDefaults.defaultAllPages(),
    val customQuickToggles: List<CustomQuickToggle> = emptyList(),
    val hiddenBuiltInQuickToggles: Set<String> = emptySet(),
    val controlledMediaApps: Set<String> = emptySet()
) {
    fun layoutFor(page: CustomizablePage): PageLayoutConfig =
        LayoutDefaults.normalize(page, pageLayouts[page])
}

data class CommandFeedback(
    val message: String,
    val isError: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class LivingPodUiState(
    val destination: HubDestination = HubDestination.HUB,
    val xboxTabSection: XboxTabSection = XboxTabSection.REMOTE,
    val preferences: HubPreferences = HubPreferences(),
    val batteryState: PhoneBatteryState = PhoneBatteryState(),
    val phoneMediaState: PhoneMediaState = PhoneMediaState(),
    val installedMediaApps: List<InstalledMediaApp> = emptyList(),
    val clipDownloads: Map<String, ClipDownloadState> = emptyMap(),
    val recentNotifications: List<HubNotificationItem> = emptyList(),
    val quickSystemState: QuickSystemState = QuickSystemState(),
    val isAmbientMode: Boolean = false,
    val rokuOnline: Boolean = false,
    val rokuDevice: RokuDevice? = null,
    val rokuApps: List<RokuApp> = emptyList(),
    val rokuMediaState: RokuMediaState = RokuMediaState(),
    val xboxOnline: Boolean = false,
    val xboxLiveLinked: Boolean = false,
    val xboxLiveProfile: XboxLiveProfile? = null,
    val xboxFriends: List<XboxFriend> = emptyList(),
    val xboxGameClips: List<XboxGameClip> = emptyList(),
    val isLoadingXboxLive: Boolean = false,
    val xboxLiveError: String? = null,
    val discoveredRokus: List<RokuDevice> = emptyList(),
    val discoveredXboxes: List<XboxDevice> = emptyList(),
    val isScanningNetwork: Boolean = false,
    val isBusyAction: Boolean = false,
    val isListeningVoice: Boolean = false,
    val voicePartialText: String = "",
    val voiceRmsDb: Float = 0f,
    val feedback: CommandFeedback? = null
)
