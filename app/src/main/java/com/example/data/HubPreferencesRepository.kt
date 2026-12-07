package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hubDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "livingpod_preferences"
)

class HubPreferencesRepository(private val context: Context) {

    private object Keys {
        val ROOM_NAME = stringPreferencesKey("room_name")
        val ROKU_IP = stringPreferencesKey("roku_ip")
        val ROKU_NAME = stringPreferencesKey("roku_name")
        val XBOX_IP = stringPreferencesKey("xbox_ip")
        val XBOX_NAME = stringPreferencesKey("xbox_name")
        val XBOX_LIVE_ID = stringPreferencesKey("xbox_live_id")
        val XBOX_MAC = stringPreferencesKey("xbox_mac")
        val XBOX_HDMI_INPUT = stringPreferencesKey("xbox_hdmi_input")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
        val USE_MATERIAL_YOU = booleanPreferencesKey("use_material_you")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLASS_DEPTH = floatPreferencesKey("glass_depth")
        val GLASS_REFRACTION = floatPreferencesKey("glass_refraction")
        val GLASS_BLUR = floatPreferencesKey("glass_blur")
        val GLASS_SPECULARITY = floatPreferencesKey("glass_specularity")
        val GLASS_TINT = floatPreferencesKey("glass_tint")
        val GLASS_TINT_HUE = floatPreferencesKey("glass_tint_hue")
        val GLASS_TINT_SATURATION = floatPreferencesKey("glass_tint_saturation")
        val BACKGROUND_PRESET = stringPreferencesKey("background_preset")
        val CUSTOM_BACKGROUND_PATH = stringPreferencesKey("custom_background_path")
        val BACKGROUND_BLUR = floatPreferencesKey("background_blur")
        val DISPLAY_SCALE_MODE = stringPreferencesKey("display_scale_mode")
        val HOSTED_WIDGET_IDS = stringPreferencesKey("hosted_widget_ids")
        val HOMEPAGE_WIDGET_IDS = stringPreferencesKey("homepage_widget_ids")
        val PAGE_LAYOUTS_JSON = stringPreferencesKey("page_layouts_json")
        val CUSTOM_QUICK_TOGGLES_JSON = stringPreferencesKey("custom_quick_toggles_json")
        val HIDDEN_BUILTIN_TOGGLES = stringPreferencesKey("hidden_builtin_toggles")
        val CONTROLLED_MEDIA_APPS = stringPreferencesKey("controlled_media_apps")
    }

    val preferencesFlow: Flow<HubPreferences> = context.hubDataStore.data.map { prefs ->
        val legacyMaterialYou = prefs[Keys.USE_MATERIAL_YOU] ?: false
        val resolvedTheme = prefs[Keys.THEME_MODE]?.let { raw ->
            AppThemeMode.entries.firstOrNull { it.name == raw }
        } ?: if (legacyMaterialYou) AppThemeMode.MATERIAL_YOU else AppThemeMode.OBSIDIAN

        val defaults = LiquidGlassConfig()
        val liquidGlass = LiquidGlassConfig(
            depth = prefs[Keys.GLASS_DEPTH] ?: defaults.depth,
            refraction = prefs[Keys.GLASS_REFRACTION] ?: defaults.refraction,
            blur = prefs[Keys.GLASS_BLUR] ?: defaults.blur,
            specularity = prefs[Keys.GLASS_SPECULARITY] ?: defaults.specularity,
            tintStrength = prefs[Keys.GLASS_TINT] ?: defaults.tintStrength,
            tintHue = prefs[Keys.GLASS_TINT_HUE] ?: defaults.tintHue,
            tintSaturation = prefs[Keys.GLASS_TINT_SATURATION] ?: defaults.tintSaturation
        ).normalized()

        val bgPreset = prefs[Keys.BACKGROUND_PRESET]?.let { raw ->
            AppBackgroundPreset.entries.firstOrNull { it.name == raw }
        } ?: AppBackgroundPreset.AUTO_THEME

        HubPreferences(
            roomName = prefs[Keys.ROOM_NAME] ?: "Living Room",
            rokuIp = prefs[Keys.ROKU_IP] ?: "",
            rokuName = prefs[Keys.ROKU_NAME] ?: "Roku TV",
            xboxIp = prefs[Keys.XBOX_IP] ?: "",
            xboxName = prefs[Keys.XBOX_NAME] ?: "Xbox",
            xboxLiveId = prefs[Keys.XBOX_LIVE_ID] ?: "",
            xboxMac = prefs[Keys.XBOX_MAC] ?: "",
            xboxHdmiInput = prefs[Keys.XBOX_HDMI_INPUT] ?: "InputHDMI1",
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
            useMaterialYou = resolvedTheme == AppThemeMode.MATERIAL_YOU,
            themeMode = resolvedTheme,
            liquidGlass = liquidGlass,
            backgroundPreset = bgPreset,
            customBackgroundPath = prefs[Keys.CUSTOM_BACKGROUND_PATH] ?: "",
            backgroundBlur = (prefs[Keys.BACKGROUND_BLUR] ?: 0.14f).coerceIn(0f, 1f),
            displayScaleMode = prefs[Keys.DISPLAY_SCALE_MODE]?.let { raw ->
                DisplayScaleMode.entries.firstOrNull { it.name == raw }
            } ?: DisplayScaleMode.AUTO,
            hostedWidgetIds = prefs[Keys.HOSTED_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty(),
            homepageWidgetIds = prefs[Keys.HOMEPAGE_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty(),
            pageLayouts = LayoutConfigCodec.decodePageLayouts(prefs[Keys.PAGE_LAYOUTS_JSON]),
            customQuickToggles = LayoutConfigCodec.decodeCustomToggles(prefs[Keys.CUSTOM_QUICK_TOGGLES_JSON]),
            hiddenBuiltInQuickToggles = prefs[Keys.HIDDEN_BUILTIN_TOGGLES]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty(),
            controlledMediaApps = prefs[Keys.CONTROLLED_MEDIA_APPS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
        )
    }

    suspend fun saveRokuConfig(ip: String, name: String) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.ROKU_IP] = ip.trim()
            if (name.isNotBlank()) {
                prefs[Keys.ROKU_NAME] = name.trim()
            }
        }
    }

    suspend fun saveXboxConfig(
        ip: String,
        name: String,
        liveId: String,
        mac: String
    ) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.XBOX_IP] = ip.trim()
            if (name.isNotBlank()) {
                prefs[Keys.XBOX_NAME] = name.trim()
            }
            prefs[Keys.XBOX_LIVE_ID] = liveId.trim().uppercase()
            prefs[Keys.XBOX_MAC] = mac.trim().uppercase()
        }
    }

    suspend fun setXboxHdmiInput(inputKey: String) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.XBOX_HDMI_INPUT] = inputKey
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.USE_24H_CLOCK] = enabled
        }
    }

    suspend fun setUseMaterialYou(enabled: Boolean) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.USE_MATERIAL_YOU] = enabled
            prefs[Keys.THEME_MODE] = if (enabled) AppThemeMode.MATERIAL_YOU.name else AppThemeMode.OBSIDIAN.name
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
            prefs[Keys.USE_MATERIAL_YOU] = mode == AppThemeMode.MATERIAL_YOU
        }
    }

    suspend fun setLiquidGlassConfig(config: LiquidGlassConfig) {
        val safe = config.normalized()
        context.hubDataStore.edit { prefs ->
            prefs[Keys.GLASS_DEPTH] = safe.depth
            prefs[Keys.GLASS_REFRACTION] = safe.refraction
            prefs[Keys.GLASS_BLUR] = safe.blur
            prefs[Keys.GLASS_SPECULARITY] = safe.specularity
            prefs[Keys.GLASS_TINT] = safe.tintStrength
            prefs[Keys.GLASS_TINT_HUE] = safe.tintHue
            prefs[Keys.GLASS_TINT_SATURATION] = safe.tintSaturation
        }
    }

    suspend fun setBackgroundPreset(preset: AppBackgroundPreset) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_PRESET] = preset.name
        }
    }

    suspend fun setCustomBackgroundPath(path: String) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_BACKGROUND_PATH] = path
            if (path.isNotBlank()) {
                prefs[Keys.BACKGROUND_PRESET] = AppBackgroundPreset.GALLERY.name
            }
        }
    }

    suspend fun setBackgroundBlur(blur: Float) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_BLUR] = blur.coerceIn(0f, 1f)
        }
    }

    suspend fun setControlledMediaApps(packages: Set<String>) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.CONTROLLED_MEDIA_APPS] = packages
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .sorted()
                .joinToString(",")
        }
    }

    suspend fun setDisplayScaleMode(mode: DisplayScaleMode) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_SCALE_MODE] = mode.name
        }
    }

    suspend fun setRoomName(roomName: String) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.ROOM_NAME] = roomName.trim().ifBlank { "Living Room" }
        }
    }

    suspend fun addHostedWidgetId(widgetId: Int) {
        context.hubDataStore.edit { prefs ->
            val current = prefs[Keys.HOSTED_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
            if (widgetId !in current) {
                prefs[Keys.HOSTED_WIDGET_IDS] = (current + widgetId).joinToString(",")
            }
        }
    }

    suspend fun removeHostedWidgetId(widgetId: Int) {
        context.hubDataStore.edit { prefs ->
            val updated = prefs[Keys.HOSTED_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
                .filter { it != widgetId }
            prefs[Keys.HOSTED_WIDGET_IDS] = updated.joinToString(",")
            val updatedHome = prefs[Keys.HOMEPAGE_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
                .filter { it != widgetId }
            prefs[Keys.HOMEPAGE_WIDGET_IDS] = updatedHome.joinToString(",")
        }
    }

    suspend fun setHostedWidgetIds(widgetIds: List<Int>) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.HOSTED_WIDGET_IDS] = widgetIds.distinct().joinToString(",")
        }
    }

    suspend fun addHomepageWidgetId(widgetId: Int) {
        context.hubDataStore.edit { prefs ->
            val currentHome = prefs[Keys.HOMEPAGE_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
            if (widgetId !in currentHome) {
                prefs[Keys.HOMEPAGE_WIDGET_IDS] = (currentHome + widgetId).joinToString(",")
            }
            val currentHosted = prefs[Keys.HOSTED_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
            if (widgetId !in currentHosted) {
                prefs[Keys.HOSTED_WIDGET_IDS] = (currentHosted + widgetId).joinToString(",")
            }
        }
    }

    suspend fun removeHomepageWidgetId(widgetId: Int) {
        context.hubDataStore.edit { prefs ->
            val updatedHome = prefs[Keys.HOMEPAGE_WIDGET_IDS]
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                .orEmpty()
                .filter { it != widgetId }
            prefs[Keys.HOMEPAGE_WIDGET_IDS] = updatedHome.joinToString(",")
        }
    }

    suspend fun savePageLayout(page: CustomizablePage, config: PageLayoutConfig) {
        context.hubDataStore.edit { prefs ->
            val current = LayoutConfigCodec.decodePageLayouts(prefs[Keys.PAGE_LAYOUTS_JSON]).toMutableMap()
            current[page] = LayoutDefaults.normalize(page, config)
            prefs[Keys.PAGE_LAYOUTS_JSON] = LayoutConfigCodec.encodePageLayouts(current)
        }
    }

    suspend fun resetPageLayout(page: CustomizablePage) {
        savePageLayout(page, LayoutDefaults.defaultLayoutFor(page))
    }

    suspend fun saveCustomQuickToggles(toggles: List<CustomQuickToggle>) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_QUICK_TOGGLES_JSON] = LayoutConfigCodec.encodeCustomToggles(toggles)
        }
    }

    suspend fun setHiddenBuiltInQuickToggles(hiddenIds: Set<String>) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.HIDDEN_BUILTIN_TOGGLES] = hiddenIds.sorted().joinToString(",")
        }
    }
}
