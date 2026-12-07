package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.HubPreferences
import com.example.data.LivingPodUiState
import com.example.data.PhoneBatteryState
import com.example.data.XboxTabSection
import com.example.network.XboxLiveClient
import com.example.ui.components.BatteryStatusPill
import com.example.ui.screens.WidgetsScreen
import com.example.ui.screens.XboxControlScreen
import com.example.ui.theme.LivingPodTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-port")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches LivingPod`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LivingPod", appName)
    }

    @Test
    fun `battery status pill displays live percentage`() {
        composeRule.setContent {
            LivingPodTheme {
                BatteryStatusPill(batteryState = PhoneBatteryState(levelPercent = 84, isCharging = true))
            }
        }

        composeRule.onNodeWithTag("phone_battery_pill").assertIsDisplayed()
        composeRule.onNodeWithText("84%").assertIsDisplayed()
    }

    @Test
    fun `xbox live friends json parser sorts online friends first and sanitizes urls`() {
        val json = """
            {
              "people": [
                {
                  "xuid": "2533274790000001",
                  "gamertag": "ZetaOffline",
                  "presenceState": "Offline",
                  "presenceText": "Last seen 3h ago",
                  "displayPicRaw": "http://insecure.example/avatar.png",
                  "isFavorite": false
                },
                {
                  "xuid": "2533274790000002",
                  "gamertag": "AlphaOnline",
                  "presenceState": "Online",
                  "presenceText": "Playing Halo Infinite",
                  "displayPicRaw": "https://images-eds-ssl.xboxlive.com/avatar.png",
                  "isFavorite": true
                }
              ]
            }
        """.trimIndent()

        val friends = XboxLiveClient.parseFriendsJson(json)
        assertEquals(2, friends.size)
        assertEquals("AlphaOnline", friends[0].gamertag)
        assertTrue(friends[0].isOnline)
        assertEquals("Playing Halo Infinite", friends[0].presenceText)
        assertEquals("https://images-eds-ssl.xboxlive.com/avatar.png", friends[0].gamerpicUrl)

        assertEquals("ZetaOffline", friends[1].gamertag)
        assertFalse(friends[1].isOnline)
        assertEquals("", friends[1].gamerpicUrl)
    }

    @Test
    fun `xbox live game clips json parser extracts https download mp4 and large thumbnail`() {
        val json = """
            {
              "gameClips": [
                {
                  "gameClipId": "clip-1",
                  "titleName": "Forza Horizon 5",
                  "clipName": "Clean Drift",
                  "durationInSeconds": 30,
                  "views": 12,
                  "thumbnails": [
                    { "uri": "https://cdn.xboxlive.com/small.jpg", "thumbnailType": "Small" },
                    { "uri": "https://cdn.xboxlive.com/large.jpg", "thumbnailType": "Large" }
                  ],
                  "gameClipUris": [
                    { "uri": "https://cdn.xboxlive.com/clip.mp4", "uriType": "Download" }
                  ]
                },
                {
                  "gameClipId": "clip-insecure",
                  "titleName": "Blocked Clip",
                  "gameClipUris": [
                    { "uri": "http://insecure.example/clip.mp4", "uriType": "Download" }
                  ]
                }
              ]
            }
        """.trimIndent()

        val clips = XboxLiveClient.parseGameClipsJson(json)
        assertEquals(1, clips.size)
        assertEquals("Forza Horizon 5", clips[0].titleName)
        assertEquals("https://cdn.xboxlive.com/large.jpg", clips[0].thumbnailUrl)
        assertEquals("https://cdn.xboxlive.com/clip.mp4", clips[0].videoUrl)
        assertEquals(30, clips[0].durationSeconds)
    }

    @Test
    fun `xbox screen portrait power switch and buttons control only xbox`() {
        var wakeCount = 0
        var powerOffCount = 0

        val state = LivingPodUiState(
            preferences = HubPreferences(
                xboxIp = "192.168.1.50",
                xboxLiveId = "FD00112233445566"
            ),
            xboxOnline = true,
            xboxTabSection = XboxTabSection.REMOTE
        )

        composeRule.setContent {
            LivingPodTheme {
                XboxControlScreen(
                    uiState = state,
                    onSelectSection = {},
                    onWakeXbox = { wakeCount++ },
                    onPowerOffXbox = { powerOffCount++ },
                    onSendGamepad = { _, _ -> },
                    onSendMedia = { _, _ -> },
                    onOpenDevices = {},
                    onLinkXboxAccount = {},
                    onRefreshXboxLive = {},
                    onUnlinkXboxAccount = {}
                )
            }
        }

        composeRule.onNodeWithTag("xbox_power_switch").performClick()
        assertEquals(1, powerOffCount)
        assertEquals(0, wakeCount)

        composeRule.onNodeWithTag("xbox_power_off_button").performClick()
        assertEquals(2, powerOffCount)

        composeRule.onNodeWithTag("xbox_wake_only_button").performClick()
        assertEquals(1, wakeCount)
    }

    @Test
    fun `widgets screen shows empty state and opens picker dialog`() {
        composeRule.setContent {
            LivingPodTheme {
                WidgetsScreen(
                    hostedWidgetIds = emptyList(),
                    appWidgetHost = null,
                    onRequestAddWidget = {},
                    onRemoveWidget = {}
                )
            }
        }

        composeRule.onNodeWithTag("add_widget_button").assertIsDisplayed()
        composeRule.onNodeWithTag("empty_add_widget_button").performClick()
        composeRule.onNodeWithTag("widget_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("close_widget_picker").performClick()
    }

    @Test
    fun `phone media player card displays app badge artwork and transport controls`() {
        val artBitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        var openAppClicks = 0

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.components.PhoneMediaPlayerCard(
                    mediaState = com.example.data.PhoneMediaState(
                        isPlaying = true,
                        volumeLevel = 9,
                        maxVolume = 15,
                        outputLabel = "Bluetooth Audio",
                        trackTitle = "Blinding Lights",
                        artistName = "The Weeknd",
                        appName = "Spotify",
                        appPackage = "com.spotify.music",
                        albumArtBitmap = artBitmap
                    ),
                    compact = false,
                    onPrevious = {},
                    onPlayPause = {},
                    onNext = {},
                    onVolumeChange = {},
                    onOpenMusicApp = { openAppClicks++ }
                )
            }
        }

        composeRule.onNodeWithTag("phone_media_album_art").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_media_app_badge").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Spotify").assertIsDisplayed()
        composeRule.onNodeWithText("Blinding Lights").assertIsDisplayed()
        composeRule.onNodeWithText("The Weeknd • Bluetooth Audio").assertIsDisplayed()
        assertEquals(1, openAppClicks)
    }

    @Test
    fun `themed voice command sheet displays live transcript and executes quick chips`() {
        var selectedPhrase = ""
        var dismissed = false

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.components.VoiceCommandOverlaySheet(
                    visible = true,
                    isListening = true,
                    partialText = "Turn on Xbox",
                    rmsDb = 6.5f,
                    statusMessage = "",
                    needsMicPermission = false,
                    onRetryMic = {},
                    onRequestMicPermission = {},
                    onSelectQuickPhrase = { selectedPhrase = it },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("themed_voice_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("\"Turn on Xbox\"").assertIsDisplayed()
        composeRule.onNodeWithTag("voice_chip_play_xbox").assertIsDisplayed().performClick()
        assertEquals("Play Xbox", selectedPhrase)
        composeRule.onNodeWithTag("close_voice_sheet_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `settings screen shows liquid glass studio sliders and theme controls`() {
        var chosenTheme = com.example.data.AppThemeMode.LIQUID_GLASS
        var resetClicks = 0
        var pickerOpens = 0

        composeRule.setContent {
            LivingPodTheme(themeMode = com.example.data.AppThemeMode.LIQUID_GLASS) {
                com.example.ui.screens.SettingsScreen(
                    uiState = LivingPodUiState(
                        preferences = HubPreferences(
                            themeMode = com.example.data.AppThemeMode.LIQUID_GLASS
                        )
                    ),
                    onBack = {},
                    onSelectThemeMode = { chosenTheme = it },
                    onUpdateLiquidGlass = {},
                    onResetLiquidGlass = { resetClicks++ },
                    onOpenMediaAppPicker = { pickerOpens++ },
                    onSetDisplayScaleMode = {},
                    onSaveRoomName = {},
                    onToggleKeepScreenOn = {},
                    onSetUse24HourClock = {},
                    onOpenDevices = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_option_obsidian").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_option_liquid_glass").assertIsDisplayed()
        composeRule.onNodeWithTag("liquid_glass_studio_card").assertExists()
        composeRule.onNodeWithTag("liquid_slider_depth").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("liquid_slider_refraction").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("liquid_reset_button").performScrollTo().performClick()
        assertEquals(1, resetClicks)

        composeRule.onNodeWithTag("theme_option_obsidian").performScrollTo().performClick()
        assertEquals(com.example.data.AppThemeMode.OBSIDIAN, chosenTheme)
    }

    @Test
    fun `media app picker dialog allows selecting third-party players and auto all`() {
        val toggled = mutableListOf<String>()
        var autoAllClicked = false

        val apps = listOf(
            com.example.data.InstalledMediaApp("com.spotify.music", "Spotify", supportsMediaBrowser = true),
            com.example.data.InstalledMediaApp("com.maxmpz.audioplayer", "Poweramp", supportsMediaBrowser = true)
        )

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.components.MediaAppPickerDialog(
                    installedApps = apps,
                    selectedPackages = setOf("com.spotify.music"),
                    onTogglePackage = { toggled.add(it) },
                    onSelectAllAuto = { autoAllClicked = true },
                    onRefreshApps = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("media_app_picker_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("media_app_row_com.maxmpz.audioplayer").performClick()
        assertEquals(listOf("com.maxmpz.audioplayer"), toggled)

        composeRule.onNodeWithTag("media_apps_auto_all_option").performClick()
        assertTrue(autoAllClicked)
    }

    @Test
    fun `xbox game clips section triggers direct clip download from card`() {
        var downloadedId = ""
        val clip = com.example.data.XboxGameClip(
            id = "clip-99",
            titleName = "Halo Infinite",
            clipName = "Triple Kill",
            durationSeconds = 28,
            videoUrl = "https://gameclipscontent-d2001.xboxlive.com/clip-99.mp4"
        )

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.screens.XboxGameClipsSection(
                    uiState = LivingPodUiState(
                        xboxLiveLinked = true,
                        xboxGameClips = listOf(clip)
                    ),
                    isWide = false,
                    onLinkXboxAccount = {},
                    onRefreshXboxLive = {},
                    onUnlinkXboxAccount = {},
                    onSelectClip = {},
                    onDownloadClip = { downloadedId = it.id }
                )
            }
        }

        composeRule.onNodeWithTag("xbox_clip_download_clip-99").assertIsDisplayed().performClick()
        assertEquals("clip-99", downloadedId)
    }

    @Test
    fun `settings screen displays liquid glass color wheel and background picker`() {
        var galleryPickClicks = 0

        composeRule.setContent {
            LivingPodTheme(themeMode = com.example.data.AppThemeMode.LIQUID_GLASS) {
                com.example.ui.screens.SettingsScreen(
                    uiState = LivingPodUiState(
                        preferences = HubPreferences(
                            themeMode = com.example.data.AppThemeMode.LIQUID_GLASS
                        )
                    ),
                    onBack = {},
                    onSelectThemeMode = {},
                    onUpdateLiquidGlass = {},
                    onResetLiquidGlass = {},
                    onSelectBackgroundPreset = {},
                    onPickGalleryBackground = { galleryPickClicks++ },
                    onSetBackgroundBlur = {},
                    onOpenMediaAppPicker = {},
                    onSetDisplayScaleMode = {},
                    onSaveRoomName = {},
                    onToggleKeepScreenOn = {},
                    onSetUse24HourClock = {},
                    onOpenDevices = {}
                )
            }
        }

        composeRule.onNodeWithTag("liquid_glass_color_wheel").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_background_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_pick_gallery_bg_button").performScrollTo().performClick()
        assertEquals(1, galleryPickClicks)
    }

    @Test
    fun `control center screen displays quick settings tiles and recent notifications`() {
        var flashlightClicks = 0
        var clearedAll = false

        val state = LivingPodUiState(
            recentNotifications = listOf(
                com.example.data.HubNotificationItem(
                    id = "notif-1",
                    title = "Xbox Game Clips",
                    body = "Saved clip to Movies/Xbox Game Clips",
                    category = com.example.data.HubNotificationCategory.DOWNLOAD
                )
            )
        )

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.screens.ControlCenterScreen(
                    uiState = state,
                    onBack = {},
                    onRefreshSystemState = {},
                    onToggleFlashlight = { flashlightClicks++ },
                    onToggleMediaMute = {},
                    onToggleKeepScreenOn = {},
                    onBrightnessChange = {},
                    onLaunchOtherApp = {},
                    onDismissNotification = {},
                    onClearAllNotifications = { clearedAll = true },
                    onOpenWidgets = {}
                )
            }
        }

        composeRule.onNodeWithTag("qs_tile_wifi").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_tile_bluetooth").assertIsDisplayed()
        composeRule.onNodeWithTag("qs_tile_flashlight").assertIsDisplayed().performClick()
        assertEquals(1, flashlightClicks)
        composeRule.onNodeWithTag("control_center_system_notifications_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("notification_item_notif-1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("control_center_clear_all_button").performScrollTo().performClick()
        assertTrue(clearedAll)
    }

    @Test
    fun `layout config codec round trips page layouts and custom quick toggles`() {
        val originalLayouts = com.example.data.LayoutDefaults.defaultAllPages().toMutableMap().apply {
            put(
                com.example.data.CustomizablePage.HUB,
                com.example.data.PageLayoutConfig(
                    orderedCardIds = listOf(
                        com.example.data.HubCardIds.HOMEPAGE_WIDGETS,
                        com.example.data.HubCardIds.SCENES,
                        com.example.data.HubCardIds.QUICK_CONTROLS
                    ),
                    hiddenCardIds = setOf(com.example.data.HubCardIds.QUICK_CHANNELS),
                    swapLandscapePanes = true,
                    stackOverflowIntoPager = true
                )
            )
            put(
                com.example.data.CustomizablePage.WIDGETS,
                com.example.data.LayoutDefaults.defaultLayoutFor(com.example.data.CustomizablePage.WIDGETS)
                    .copy(widgetViewStyle = com.example.data.WidgetLayoutStyle.SWIPE_STACK)
            )
        }

        val encodedLayouts = com.example.data.LayoutConfigCodec.encodePageLayouts(originalLayouts)
        val decodedLayouts = com.example.data.LayoutConfigCodec.decodePageLayouts(encodedLayouts)

        val decodedHub = decodedLayouts[com.example.data.CustomizablePage.HUB]!!
        assertEquals(com.example.data.HubCardIds.HOMEPAGE_WIDGETS, decodedHub.orderedCardIds.first())
        assertTrue(com.example.data.HubCardIds.QUICK_CHANNELS in decodedHub.hiddenCardIds)
        assertTrue(decodedHub.swapLandscapePanes)
        assertEquals(
            com.example.data.WidgetLayoutStyle.SWIPE_STACK,
            decodedLayouts[com.example.data.CustomizablePage.WIDGETS]?.widgetViewStyle
        )

        val toggles = listOf(
            com.example.data.CustomQuickToggle(
                id = "custom_1",
                label = "Mute TV",
                subtitle = "Living Room",
                icon = com.example.data.CustomQuickToggleIcon.VOLUME,
                accent = com.example.data.CustomQuickToggleAccent.SECONDARY,
                actionType = com.example.data.CustomQuickToggleActionType.ROKU_KEY,
                actionPayload = "VolumeMute"
            )
        )
        val encodedToggles = com.example.data.LayoutConfigCodec.encodeCustomToggles(toggles)
        val decodedToggles = com.example.data.LayoutConfigCodec.decodeCustomToggles(encodedToggles)
        assertEquals(1, decodedToggles.size)
        assertEquals("Mute TV", decodedToggles[0].label)
        assertEquals("VolumeMute", decodedToggles[0].actionPayload)
        assertEquals(com.example.data.CustomQuickToggleIcon.VOLUME, decodedToggles[0].icon)
    }

    @Test
    fun `page layout customizer dialog reorders toggles visibility and saves updated config`() {
        var savedConfig: com.example.data.PageLayoutConfig? = null
        val initial = com.example.data.LayoutDefaults.defaultLayoutFor(com.example.data.CustomizablePage.ROKU)

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.components.PageLayoutCustomizerDialog(
                    page = com.example.data.CustomizablePage.ROKU,
                    currentConfig = initial,
                    onSave = { savedConfig = it },
                    onReset = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("layout_customizer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("layout_swap_landscape_switch").performClick()
        composeRule.onNodeWithTag("layout_move_up_${com.example.data.RokuCardIds.DPAD}").performClick()
        composeRule.onNodeWithTag("layout_toggle_${com.example.data.RokuCardIds.CHANNELS}").performScrollTo().performClick()
        composeRule.onNodeWithTag("layout_save_button").performClick()

        val result = savedConfig!!
        assertTrue(result.swapLandscapePanes)
        assertEquals(com.example.data.RokuCardIds.DPAD, result.orderedCardIds.first())
        assertTrue(com.example.data.RokuCardIds.CHANNELS in result.hiddenCardIds)
    }

    @Test
    fun `control center supports adding and executing custom quick settings toggles`() {
        var savedToggle: com.example.data.CustomQuickToggle? = null
        var executedToggleId = ""

        val existingCustom = com.example.data.CustomQuickToggle(
            id = "custom_mute",
            label = "Mute TV",
            subtitle = "Roku Key",
            icon = com.example.data.CustomQuickToggleIcon.VOLUME,
            actionType = com.example.data.CustomQuickToggleActionType.ROKU_KEY,
            actionPayload = "VolumeMute"
        )

        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.screens.ControlCenterScreen(
                    uiState = LivingPodUiState(
                        preferences = HubPreferences(customQuickToggles = listOf(existingCustom))
                    ),
                    onBack = {},
                    onRefreshSystemState = {},
                    onToggleFlashlight = {},
                    onToggleMediaMute = {},
                    onToggleKeepScreenOn = {},
                    onBrightnessChange = {},
                    onLaunchOtherApp = {},
                    onDismissNotification = {},
                    onClearAllNotifications = {},
                    onOpenWidgets = {},
                    onAddCustomToggle = { savedToggle = it },
                    onExecuteCustomToggle = { executedToggleId = it.id }
                )
            }
        }

        composeRule.onNodeWithTag("qs_tile_custom_mute").assertIsDisplayed().performClick()
        assertEquals("custom_mute", executedToggleId)

        composeRule.onNodeWithTag("qs_add_custom_toggle_button").performClick()
        composeRule.onNodeWithTag("custom_quick_toggle_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("custom_toggle_action_xbox_wake").performClick()
        composeRule.onNodeWithTag("custom_toggle_save_button").performClick()

        assertTrue(savedToggle != null)
        assertEquals(com.example.data.CustomQuickToggleActionType.XBOX_WAKE, savedToggle?.actionType)
    }

    @Test
    fun `hub dashboard shows customize layout button and homepage widgets section`() {
        composeRule.setContent {
            LivingPodTheme {
                com.example.ui.screens.HubDashboardScreen(
                    uiState = LivingPodUiState(),
                    appIconUrlProvider = { "" },
                    onNavigate = {},
                    onEnterAmbientMode = {},
                    onToggleKeepScreenOn = {},
                    onToggleMaterialYou = {},
                    onVoiceClick = {},
                    onRefresh = {},
                    onPlayXboxScene = {},
                    onMovieNightScene = {},
                    onAllOffScene = {},
                    onSendRokuKey = { _, _ -> },
                    onLaunchApp = {},
                    onPhoneMediaPrev = {},
                    onPhoneMediaPlayPause = {},
                    onPhoneMediaNext = {},
                    onPhoneMediaVolumeChange = {},
                    onOpenPhoneMusicApp = {},
                    onOpenXboxFriends = {},
                    onLinkXboxAccount = {},
                    onOpenSettings = {},
                    onOpenControlCenter = {}
                )
            }
        }

        composeRule.onNodeWithTag("hub_customize_layout_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("layout_customizer_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("layout_customizer_close").performClick()

        composeRule.onNodeWithTag("hub_homepage_widgets_section").performScrollTo().assertIsDisplayed()
    }
}
