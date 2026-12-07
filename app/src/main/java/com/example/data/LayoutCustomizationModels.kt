package com.example.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Every page in LivingPod that supports full layout customization (every page except Settings).
 */
enum class CustomizablePage(val title: String) {
    HUB("Hub Homepage"),
    ROKU("Roku Remote"),
    XBOX("Xbox Console"),
    WIDGETS("Widgets Board"),
    DEVICES("Devices Setup"),
    CONTROL_CENTER("Control Center")
}

enum class WidgetLayoutStyle(val label: String) {
    GRID("Grid"),
    SWIPE_STACK("Swipe Stack"),
    LIST("Full Width")
}

data class PageCardSpec(
    val id: String,
    val label: String,
    val description: String
)

data class PageLayoutConfig(
    val orderedCardIds: List<String>,
    val hiddenCardIds: Set<String> = emptySet(),
    val swapLandscapePanes: Boolean = false,
    val stackOverflowIntoPager: Boolean = true,
    val widgetViewStyle: WidgetLayoutStyle = WidgetLayoutStyle.GRID
) {
    fun visibleOrderedIds(): List<String> = orderedCardIds.filter { it !in hiddenCardIds }
}

enum class CustomQuickToggleActionType(val label: String) {
    ROKU_KEY("Roku TV Command"),
    XBOX_WAKE("Wake Xbox"),
    XBOX_POWER_OFF("Power Off Xbox"),
    SCENE_PLAY_XBOX("Play Xbox Scene"),
    SCENE_ALL_OFF("All Off Scene"),
    AMBIENT_CLOCK("Ambient Clock"),
    VOICE_COMMAND("Voice Command"),
    LAUNCH_APP("Open App"),
    SYSTEM_SETTINGS("System Panel")
}

enum class CustomQuickToggleIcon(val label: String) {
    BOLT("Bolt"),
    GAMEPAD("Gamepad"),
    TV("TV"),
    MUSIC("Music"),
    LIGHT("Bright"),
    DARK("Night"),
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    APPS("App"),
    HOME("Home"),
    POWER("Power"),
    STAR("Favorite"),
    MIC("Voice"),
    VOLUME("Volume")
}

enum class CustomQuickToggleAccent(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    TERTIARY("Tertiary"),
    ERROR("Alert")
}

data class CustomQuickToggle(
    val id: String,
    val label: String,
    val subtitle: String = "",
    val icon: CustomQuickToggleIcon = CustomQuickToggleIcon.BOLT,
    val accent: CustomQuickToggleAccent = CustomQuickToggleAccent.PRIMARY,
    val actionType: CustomQuickToggleActionType = CustomQuickToggleActionType.ROKU_KEY,
    val actionPayload: String = ""
)

object HubCardIds {
    const val XBOX_FRIENDS = "xbox_friends"
    const val MEDIA_PLAYER = "media_player"
    const val NOW_ACTIVE = "now_active"
    const val SCENES = "scenes"
    const val QUICK_CONTROLS = "quick_controls"
    const val HOMEPAGE_WIDGETS = "homepage_widgets"
    const val QUICK_CHANNELS = "quick_channels"
}

object RokuCardIds {
    const val HEADER = "roku_header"
    const val DPAD = "roku_dpad"
    const val TRANSPORT_VOLUME = "roku_transport_volume"
    const val INPUTS = "roku_inputs"
    const val CHANNELS = "roku_channels"
}

object XboxCardIds {
    const val HERO_POWER = "xbox_hero_power"
    const val CONTROLLER = "xbox_controller"
    const val SETUP_TIPS = "xbox_setup_tips"
}

object DevicesCardIds {
    const val AUTO_DISCOVERY = "devices_auto_discovery"
    const val ROKU_SETUP = "devices_roku_setup"
    const val XBOX_SETUP = "devices_xbox_setup"
    const val DOCK_DISPLAY = "devices_dock_display"
}

object ControlCenterCardIds {
    const val QUICK_SETTINGS = "cc_quick_settings"
    const val BRIGHTNESS = "cc_brightness"
    const val APP_SHORTCUTS = "cc_app_shortcuts"
    const val NOTIFICATIONS = "cc_notifications"
}

object BuiltInQuickToggleIds {
    const val WIFI = "wifi"
    const val BLUETOOTH = "bluetooth"
    const val FLASHLIGHT = "flashlight"
    const val SOUND = "sound"
    const val DOCK_AWAKE = "dock_awake"
    const val DND = "dnd"
    const val CAST = "cast"
    const val BATTERY_SAVER = "battery_saver"

    val ALL = listOf(
        WIFI to "Wi-Fi",
        BLUETOOTH to "Bluetooth",
        FLASHLIGHT to "Flashlight",
        SOUND to "Sound",
        DOCK_AWAKE to "Dock Awake",
        DND to "Do Not Disturb",
        CAST to "Cast Screen",
        BATTERY_SAVER to "Battery Saver"
    )
}

object LayoutDefaults {
    fun specsFor(page: CustomizablePage): List<PageCardSpec> = when (page) {
        CustomizablePage.HUB -> listOf(
            PageCardSpec(HubCardIds.XBOX_FRIENDS, "Xbox Friends", "Online Xbox friends quick strip"),
            PageCardSpec(HubCardIds.MEDIA_PLAYER, "Phone Music Player", "Now playing & phone volume controls"),
            PageCardSpec(HubCardIds.NOW_ACTIVE, "Now Active / Setup", "Active TV channel or quick setup"),
            PageCardSpec(HubCardIds.SCENES, "One-Tap Scenes", "Play Xbox, TV Home & All Off cards"),
            PageCardSpec(HubCardIds.QUICK_CONTROLS, "TV Quick Controls", "Volume, playback & HDMI quick deck"),
            PageCardSpec(HubCardIds.HOMEPAGE_WIDGETS, "Homepage Widgets", "Pinned Android app widgets"),
            PageCardSpec(HubCardIds.QUICK_CHANNELS, "Quick Channels", "Favorite Roku apps launcher strip")
        )
        CustomizablePage.ROKU -> listOf(
            PageCardSpec(RokuCardIds.HEADER, "TV Status & Power", "Roku status, keyboard & power buttons"),
            PageCardSpec(RokuCardIds.DPAD, "Navigation D-Pad", "Circular D-Pad, Back, Home & Options"),
            PageCardSpec(RokuCardIds.TRANSPORT_VOLUME, "Playback & Volume", "Rewind, Play/Pause, Forward & Volume"),
            PageCardSpec(RokuCardIds.INPUTS, "HDMI Inputs", "Quick HDMI 1–4 & Live TV switcher"),
            PageCardSpec(RokuCardIds.CHANNELS, "Installed Channels", "Launch apps directly on Roku TV")
        )
        CustomizablePage.XBOX -> listOf(
            PageCardSpec(XboxCardIds.HERO_POWER, "Xbox Power & Status", "Power toggle, Wake & Power Off controls"),
            PageCardSpec(XboxCardIds.CONTROLLER, "Direct Gamepad", "D-Pad, A/B/X/Y, Guide & media keys"),
            PageCardSpec(XboxCardIds.SETUP_TIPS, "SmartGlass Tips", "Quick console pairing & wake tips")
        )
        CustomizablePage.WIDGETS -> listOf(
            PageCardSpec("widget_board", "App Widgets Board", "Hosted widgets from installed apps")
        )
        CustomizablePage.DEVICES -> listOf(
            PageCardSpec(DevicesCardIds.AUTO_DISCOVERY, "Wi-Fi Auto-Discovery", "Scan local network for Roku & Xbox"),
            PageCardSpec(DevicesCardIds.ROKU_SETUP, "Roku TV Setup", "Manual IP & friendly name"),
            PageCardSpec(DevicesCardIds.XBOX_SETUP, "Xbox Console Setup", "IP, Live ID & MAC wake setup"),
            PageCardSpec(DevicesCardIds.DOCK_DISPLAY, "Dock & Display", "Room name, DPI density & dock toggles")
        )
        CustomizablePage.CONTROL_CENTER -> listOf(
            PageCardSpec(ControlCenterCardIds.QUICK_SETTINGS, "Quick Settings Grid", "System & custom quick toggle tiles"),
            PageCardSpec(ControlCenterCardIds.BRIGHTNESS, "Screen Brightness", "Live screen brightness slider"),
            PageCardSpec(ControlCenterCardIds.APP_SHORTCUTS, "Other App Shortcuts", "Installed app launchers & panels"),
            PageCardSpec(ControlCenterCardIds.NOTIFICATIONS, "Recent Notifications", "Activity feed & Android History")
        )
    }

    fun defaultLayoutFor(page: CustomizablePage): PageLayoutConfig {
        return PageLayoutConfig(
            orderedCardIds = specsFor(page).map { it.id },
            hiddenCardIds = emptySet(),
            swapLandscapePanes = false,
            stackOverflowIntoPager = true,
            widgetViewStyle = WidgetLayoutStyle.GRID
        )
    }

    fun defaultAllPages(): Map<CustomizablePage, PageLayoutConfig> {
        return CustomizablePage.entries.associateWith { defaultLayoutFor(it) }
    }

    fun normalize(page: CustomizablePage, config: PageLayoutConfig?): PageLayoutConfig {
        val canonicalIds = specsFor(page).map { it.id }
        val canonicalSet = canonicalIds.toSet()
        if (config == null) return defaultLayoutFor(page)

        val cleanedOrder = config.orderedCardIds
            .filter { it in canonicalSet }
            .distinct()
            .toMutableList()
        canonicalIds.forEach { id ->
            if (id !in cleanedOrder) cleanedOrder.add(id)
        }

        val cleanedHidden = config.hiddenCardIds
            .filter { it in canonicalSet }
            .toMutableSet()
        // Never allow hiding every single card on a page
        if (cleanedHidden.size >= cleanedOrder.size && cleanedOrder.isNotEmpty()) {
            cleanedHidden.remove(cleanedOrder.first())
        }

        return config.copy(
            orderedCardIds = cleanedOrder,
            hiddenCardIds = cleanedHidden
        )
    }
}

object LayoutConfigCodec {

    fun encodePageLayouts(layouts: Map<CustomizablePage, PageLayoutConfig>): String {
        val root = JSONObject()
        CustomizablePage.entries.forEach { page ->
            val cfg = LayoutDefaults.normalize(page, layouts[page])
            val obj = JSONObject().apply {
                put("order", JSONArray(cfg.orderedCardIds))
                put("hidden", JSONArray(cfg.hiddenCardIds.toList()))
                put("swapLandscape", cfg.swapLandscapePanes)
                put("stackPager", cfg.stackOverflowIntoPager)
                put("widgetStyle", cfg.widgetViewStyle.name)
            }
            root.put(page.name, obj)
        }
        return root.toString()
    }

    fun decodePageLayouts(raw: String?): Map<CustomizablePage, PageLayoutConfig> {
        if (raw.isNullOrBlank()) return LayoutDefaults.defaultAllPages()
        return runCatching {
            val root = JSONObject(raw)
            CustomizablePage.entries.associateWith { page ->
                val obj = root.optJSONObject(page.name)
                if (obj == null) {
                    LayoutDefaults.defaultLayoutFor(page)
                } else {
                    val orderArr = obj.optJSONArray("order")
                    val orderList = buildList {
                        if (orderArr != null) {
                            for (i in 0 until orderArr.length()) {
                                val v = orderArr.optString(i)
                                if (v.isNotBlank()) add(v)
                            }
                        }
                    }
                    val hiddenArr = obj.optJSONArray("hidden")
                    val hiddenSet = buildSet {
                        if (hiddenArr != null) {
                            for (i in 0 until hiddenArr.length()) {
                                val v = hiddenArr.optString(i)
                                if (v.isNotBlank()) add(v)
                            }
                        }
                    }
                    val style = WidgetLayoutStyle.entries.firstOrNull {
                        it.name == obj.optString("widgetStyle")
                    } ?: WidgetLayoutStyle.GRID
                    LayoutDefaults.normalize(
                        page,
                        PageLayoutConfig(
                            orderedCardIds = orderList,
                            hiddenCardIds = hiddenSet,
                            swapLandscapePanes = obj.optBoolean("swapLandscape", false),
                            stackOverflowIntoPager = obj.optBoolean("stackPager", true),
                            widgetViewStyle = style
                        )
                    )
                }
            }
        }.getOrElse { LayoutDefaults.defaultAllPages() }
    }

    fun encodeCustomToggles(toggles: List<CustomQuickToggle>): String {
        val arr = JSONArray()
        toggles.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("label", t.label)
                    put("subtitle", t.subtitle)
                    put("icon", t.icon.name)
                    put("accent", t.accent.name)
                    put("actionType", t.actionType.name)
                    put("actionPayload", t.actionPayload)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCustomToggles(raw: String?): List<CustomQuickToggle> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val label = obj.optString("label").trim()
                    if (id.isBlank() || label.isBlank()) continue
                    val icon = CustomQuickToggleIcon.entries.firstOrNull {
                        it.name == obj.optString("icon")
                    } ?: CustomQuickToggleIcon.BOLT
                    val accent = CustomQuickToggleAccent.entries.firstOrNull {
                        it.name == obj.optString("accent")
                    } ?: CustomQuickToggleAccent.PRIMARY
                    val actionType = CustomQuickToggleActionType.entries.firstOrNull {
                        it.name == obj.optString("actionType")
                    } ?: CustomQuickToggleActionType.ROKU_KEY
                    add(
                        CustomQuickToggle(
                            id = id,
                            label = label,
                            subtitle = obj.optString("subtitle").trim(),
                            icon = icon,
                            accent = accent,
                            actionType = actionType,
                            actionPayload = obj.optString("actionPayload").trim()
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
