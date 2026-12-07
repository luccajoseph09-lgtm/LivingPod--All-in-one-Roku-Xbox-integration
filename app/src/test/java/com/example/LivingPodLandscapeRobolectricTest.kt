package com.example

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.HubDestination
import com.example.data.HubPreferences
import com.example.data.LivingPodUiState
import com.example.data.PhoneBatteryState
import com.example.data.PhoneMediaState
import com.example.data.XboxFriend
import com.example.data.XboxGameClip
import com.example.data.XboxLiveProfile
import com.example.data.XboxTabSection
import com.example.network.XboxSmartGlassProtocol.GamepadButtons
import com.example.network.XboxSmartGlassProtocol.MediaCommands
import com.example.ui.components.FloatingGlassNavRail
import com.example.ui.components.FloatingNavTab
import com.example.ui.screens.HubDashboardScreen
import com.example.ui.screens.RokuRemoteScreen
import com.example.ui.screens.XboxControlScreen
import com.example.ui.theme.LivingPodTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h360dp-land")
class LivingPodLandscapeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `xbox screen landscape displays all power and gamepad controls without scrolling`() {
        var wakeCount = 0
        var powerOffCount = 0
        val gamepadEvents = mutableListOf<Int>()
        val mediaEvents = mutableListOf<Int>()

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
                    onSendGamepad = { mask, _ -> gamepadEvents.add(mask) },
                    onSendMedia = { cmd, _ -> mediaEvents.add(cmd) },
                    onOpenDevices = {},
                    onLinkXboxAccount = {},
                    onRefreshXboxLive = {},
                    onUnlinkXboxAccount = {}
                )
            }
        }

        // Top mode switcher
        composeRule.onNodeWithTag("xbox_section_remote").assertIsDisplayed()
        composeRule.onNodeWithTag("xbox_section_friends").assertIsDisplayed()
        composeRule.onNodeWithTag("xbox_section_clips").assertIsDisplayed()

        // Left pane controls
        composeRule.onNodeWithTag("xbox_power_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("xbox_power_off_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("xbox_wake_only_button").assertIsDisplayed().performClick()
        assertEquals(2, powerOffCount)
        assertEquals(1, wakeCount)

        // Right pane controls — zero-scroll directly visible & clickable
        composeRule.onNodeWithTag("dpad_ok_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("xbox_btn_a").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("xbox_btn_guide").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("xbox_media_play").assertIsDisplayed().performClick()

        assertEquals(listOf(GamepadButtons.A, GamepadButtons.A, GamepadButtons.NEXUS), gamepadEvents)
        assertEquals(listOf(MediaCommands.PLAY_PAUSE), mediaEvents)
    }

    @Test
    fun `xbox friends and clips sections render linked friends online status and clips`() {
        val state = LivingPodUiState(
            xboxTabSection = XboxTabSection.FRIENDS,
            xboxLiveLinked = true,
            xboxLiveProfile = XboxLiveProfile(xuid = "1", gamertag = "LivingPodGamer"),
            xboxFriends = listOf(
                XboxFriend("10", "MasterChief", isOnline = true, presenceState = "Online", presenceText = "Playing Halo Infinite"),
                XboxFriend("11", "OfflinePal", isOnline = false, presenceState = "Offline", presenceText = "Offline")
            ),
            xboxGameClips = listOf(
                XboxGameClip("c1", "Halo Infinite", "Triple Kill", durationSeconds = 28, videoUrl = "https://cdn.xboxlive.com/c1.mp4")
            )
        )

        composeRule.setContent {
            LivingPodTheme {
                XboxControlScreen(
                    uiState = state,
                    onSelectSection = {},
                    onWakeXbox = {},
                    onPowerOffXbox = {},
                    onSendGamepad = { _, _ -> },
                    onSendMedia = { _, _ -> },
                    onOpenDevices = {},
                    onLinkXboxAccount = {},
                    onRefreshXboxLive = {},
                    onUnlinkXboxAccount = {}
                )
            }
        }

        composeRule.onNodeWithText("MasterChief").assertIsDisplayed()
        composeRule.onNodeWithText("Playing Halo Infinite").assertIsDisplayed()
        composeRule.onNodeWithTag("friends_filter_online").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("MasterChief").assertIsDisplayed()
    }

    @Test
    fun `roku screen landscape displays dpad transport volume and inputs without scrolling`() {
        val sentKeys = mutableListOf<String>()
        val state = LivingPodUiState(
            preferences = HubPreferences(rokuIp = "192.168.1.25"),
            rokuOnline = true
        )

        composeRule.setContent {
            LivingPodTheme {
                RokuRemoteScreen(
                    uiState = state,
                    appIconUrlProvider = { "" },
                    onSendKey = { key, _ -> sentKeys.add(key) },
                    onSendText = {},
                    onLaunchApp = {},
                    onOpenDevices = {}
                )
            }
        }

        composeRule.onNodeWithTag("roku_power_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("roku_home_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("dpad_ok_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("roku_play_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("roku_vol_up").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("roku_input_InputHDMI1").assertIsDisplayed().performClick()

        assertEquals(listOf("PowerOff", "Home", "Select", "Play", "VolumeUp", "InputHDMI1"), sentKeys)
    }

    @Test
    fun `hub dashboard landscape displays battery pill friends strip music player and scenes without scrolling`() {
        var allOffTriggered = false
        var playXboxTriggered = false
        var phonePlayPauseClicks = 0
        var phoneNextClicks = 0
        var friendsStripClicked = false
        val quickKeys = mutableListOf<String>()

        val artBitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        val state = LivingPodUiState(
            batteryState = PhoneBatteryState(levelPercent = 67, isCharging = false),
            phoneMediaState = PhoneMediaState(
                isPlaying = true,
                volumeLevel = 10,
                maxVolume = 15,
                outputLabel = "Bluetooth Audio",
                trackTitle = "Midnight City",
                artistName = "M83",
                appName = "Spotify",
                appPackage = "com.spotify.music",
                albumArtBitmap = artBitmap
            ),
            xboxLiveLinked = true,
            xboxFriends = listOf(
                XboxFriend("10", "Spartan117", isOnline = true, presenceState = "Online", presenceText = "Playing Halo")
            )
        )

        composeRule.setContent {
            LivingPodTheme {
                HubDashboardScreen(
                    uiState = state,
                    appIconUrlProvider = { "" },
                    onNavigate = {},
                    onEnterAmbientMode = {},
                    onToggleKeepScreenOn = {},
                    onToggleMaterialYou = {},
                    onVoiceClick = {},
                    onRefresh = {},
                    onPlayXboxScene = { playXboxTriggered = true },
                    onMovieNightScene = {},
                    onAllOffScene = { allOffTriggered = true },
                    onSendRokuKey = { key, _ -> quickKeys.add(key) },
                    onLaunchApp = {},
                    onPhoneMediaPrev = {},
                    onPhoneMediaPlayPause = { phonePlayPauseClicks++ },
                    onPhoneMediaNext = { phoneNextClicks++ },
                    onPhoneMediaVolumeChange = {},
                    onOpenPhoneMusicApp = {},
                    onOpenXboxFriends = { friendsStripClicked = true },
                    onLinkXboxAccount = {}
                )
            }
        }

        // Left pane: battery + online friends strip
        composeRule.onNodeWithTag("phone_battery_pill").assertIsDisplayed()
        composeRule.onNodeWithText("67%").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_xbox_friends_strip").assertIsDisplayed().performClick()
        assertTrue(friendsStripClicked)

        // Right pane: scenes + quick controls + phone music player with song title, app & album art
        composeRule.onNodeWithTag("scene_all_off_card").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("scene_play_xbox_card").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quick_play_pause").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("quick_vol_mute").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("phone_media_player_card").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_media_album_art").assertIsDisplayed()
        composeRule.onNodeWithText("Midnight City").assertIsDisplayed()
        composeRule.onNodeWithText("Spotify").assertIsDisplayed()
        composeRule.onNodeWithTag("phone_media_play_pause").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("phone_media_next").assertIsDisplayed().performClick()

        assertTrue(allOffTriggered)
        assertTrue(playXboxTriggered)
        assertEquals(listOf("Play", "VolumeMute"), quickKeys)
        assertEquals(1, phonePlayPauseClicks)
        assertEquals(1, phoneNextClicks)
    }

    @Test
    fun `landscape floating glass nav rail fits all 5 destinations on 360dp tall screen`() {
        var selected = HubDestination.HUB
        val tabs = listOf(
            FloatingNavTab(HubDestination.HUB, R.string.nav_hub, Icons.Filled.Home, Icons.Filled.Home, "nav_hub"),
            FloatingNavTab(HubDestination.ROKU, R.string.nav_roku, Icons.Filled.Tv, Icons.Filled.Tv, "nav_roku"),
            FloatingNavTab(HubDestination.XBOX, R.string.nav_xbox, Icons.Filled.SportsEsports, Icons.Filled.SportsEsports, "nav_xbox"),
            FloatingNavTab(HubDestination.WIDGETS, R.string.nav_widgets, Icons.Filled.Widgets, Icons.Filled.Widgets, "nav_widgets"),
            FloatingNavTab(HubDestination.DEVICES, R.string.nav_devices, Icons.Filled.Router, Icons.Filled.Router, "nav_devices")
        )

        composeRule.setContent {
            LivingPodTheme {
                FloatingGlassNavRail(
                    tabs = tabs,
                    selectedDestination = selected,
                    onSelect = { selected = it }
                )
            }
        }

        composeRule.onNodeWithTag("nav_hub").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_roku").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_xbox").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_widgets").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("nav_devices").assertIsDisplayed()

        assertEquals(HubDestination.WIDGETS, selected)
    }
}
