package com.example

import com.example.media.PhoneMediaController
import com.example.network.XboxLiveClient
import com.example.network.XboxOAuthRedirectResult
import com.example.network.XboxSmartGlassProtocol
import com.example.voice.HubVoiceAction
import com.example.voice.VoiceCommandParser
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LivingPodUnitTest {

    @Test
    fun `xbox power on packet builds valid 0xDD02 SmartGlass payload`() {
        val packet = XboxSmartGlassProtocol.buildPowerOnPacket("fd00-1122-3344-5566")

        // Header: 0xDD 0x02, payload len = 19 (0x0013), version = 0x0000
        assertEquals(0xDD.toByte(), packet[0])
        assertEquals(0x02.toByte(), packet[1])
        assertEquals(0x00.toByte(), packet[2])
        assertEquals(0x13.toByte(), packet[3])
        assertEquals(0x00.toByte(), packet[4])
        assertEquals(0x00.toByte(), packet[5])

        // Payload: 0x00, 0x10 (16), ASCII "FD00112233445566", 0x00
        assertEquals(0x00.toByte(), packet[6])
        assertEquals(16.toByte(), packet[7])
        assertEquals("FD00112233445566", String(packet.copyOfRange(8, 24), Charsets.US_ASCII))
        assertEquals(0x00.toByte(), packet[24])
        assertEquals(25, packet.size)
    }

    @Test
    fun `xbox 0xD00D PowerOff message header matches exact 26-byte OpenXbox spec`() {
        assertEquals(0x0039, XboxSmartGlassProtocol.MessageTypes.POWER_OFF)

        val header = XboxSmartGlassProtocol.buildMessageHeader(
            protectedPayloadLength = 19,
            sequenceNumber = 2,
            targetParticipantId = 0,
            sourceParticipantId = 31,
            messageType = XboxSmartGlassProtocol.MessageTypes.POWER_OFF,
            needsAck = true,
            channelId = 0L
        )

        assertEquals(26, header.size)
        val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        assertEquals(0xD00D.toShort(), buf.short) // 0x00: Packet Type
        assertEquals(19.toShort(), buf.short) // 0x02: Protected payload length
        assertEquals(2, buf.int) // 0x04: Sequence number
        assertEquals(0, buf.int) // 0x08: Target participant ID
        assertEquals(31, buf.int) // 0x0C: Source participant ID
        // 0x10: Flags = version 2 (0x8000) | needAck (0x2000) | PowerOff (0x0039) = 0xA039
        assertEquals(0xA039, buf.short.toInt() and 0xFFFF)
        assertEquals(0L, buf.long) // 0x12: Channel ID (Core = 0)
    }

    @Test
    fun `xbox length-prefixed null string encodes exact big-endian format`() {
        val encoded = XboxSmartGlassProtocol.buildLengthPrefixedNullString("FD00112233445566")
        assertEquals(19, encoded.size)
        assertEquals(0x00.toByte(), encoded[0])
        assertEquals(0x10.toByte(), encoded[1])
        assertEquals("FD00112233445566", String(encoded.copyOfRange(2, 18), Charsets.UTF_8))
        assertEquals(0x00.toByte(), encoded[18])
    }

    @Test
    fun `xbox discovery response parser parses console name uuid and fallback live id`() {
        val nameBytes = XboxSmartGlassProtocol.buildLengthPrefixedNullString("LivingRoomXbox")
        val uuidBytes = XboxSmartGlassProtocol.buildLengthPrefixedNullString("12345678-1234-1234-1234-1234567890AB")
        val fakeCertPayload = "CN=FD00AABBCCDDEEFF".toByteArray(Charsets.US_ASCII)

        val body = ByteArrayOutputStream().apply {
            val prefix = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN).apply {
                putInt(0) // flags
                putShort(1) // clientType = Xbox
            }.array()
            write(prefix)
            write(nameBytes)
            write(uuidBytes)
            write(byteArrayOf(0, 0, 0, 0)) // lastError
            val certLen = ByteBuffer.allocate(2).order(ByteOrder.BIG_ENDIAN)
                .putShort(fakeCertPayload.size.toShort()).array()
            write(certLen)
            write(fakeCertPayload)
        }.toByteArray()

        val header = ByteBuffer.allocate(6).order(ByteOrder.BIG_ENDIAN).apply {
            put(0xDD.toByte())
            put(0x01)
            putShort(body.size.toShort())
            putShort(0x0002)
        }.array()

        val parsed = XboxSmartGlassProtocol.parseDiscoveryResponse("192.168.1.45", header + body)
        assertNotNull(parsed)
        assertEquals("192.168.1.45", parsed!!.ip)
        assertEquals("LivingRoomXbox", parsed.name)
        assertEquals("12345678-1234-1234-1234-1234567890AB", parsed.uuid)
        assertEquals("FD00AABBCCDDEEFF", parsed.liveId)
        assertArrayEquals(fakeCertPayload, parsed.certificateBytes)
    }

    @Test
    fun `xbox discovery response parser rejects malformed or short packets`() {
        assertNull(XboxSmartGlassProtocol.parseDiscoveryResponse("192.168.1.45", byteArrayOf(1, 2, 3)))
        assertNull(XboxSmartGlassProtocol.parseDiscoveryResponse("192.168.1.45", ByteArray(20)))
    }

    @Test
    fun `voice parser isolates xbox power off from roku tv power off and all off`() {
        assertEquals(HubVoiceAction.PowerOffXbox, VoiceCommandParser.parse("turn off xbox"))
        assertEquals(HubVoiceAction.PowerOffXbox, VoiceCommandParser.parse("power off xbox"))
        assertEquals(HubVoiceAction.PowerOffXbox, VoiceCommandParser.parse("xbox off"))
        assertEquals(HubVoiceAction.WakeXbox, VoiceCommandParser.parse("turn on xbox"))
        assertEquals(HubVoiceAction.PlayXboxScene, VoiceCommandParser.parse("play xbox"))
        assertEquals(HubVoiceAction.AllOffScene, VoiceCommandParser.parse("turn everything off"))
        assertEquals(HubVoiceAction.AllOffScene, VoiceCommandParser.parse("goodnight"))

        val tvOff = VoiceCommandParser.parse("turn off tv")
        assertTrue(tvOff is HubVoiceAction.RokuKey && tvOff.key == "PowerOff")

        val hdmi2 = VoiceCommandParser.parse("switch to hdmi 2")
        assertTrue(hdmi2 is HubVoiceAction.RokuKey && hdmi2.key == "InputHDMI2")

        val openApp = VoiceCommandParser.parse("open netflix")
        assertEquals(HubVoiceAction.LaunchAppQuery("netflix"), openApp)

        assertEquals(HubVoiceAction.ToggleAmbientMode, VoiceCommandParser.parse("ambient mode"))
    }

    @Test
    fun `xbox live auth url allowlist blocks non-https and untrusted domains`() {
        assertTrue(XboxLiveClient.isAllowedAuthUrl("https://login.live.com/oauth20_authorize.srf"))
        assertTrue(XboxLiveClient.isAllowedAuthUrl("https://sisu.xboxlive.com/connect/XboxLive"))
        assertTrue(XboxLiveClient.isAllowedAuthUrl("https://login.microsoftonline.com/common/oauth2"))

        assertFalse(XboxLiveClient.isAllowedAuthUrl("http://login.live.com/oauth20_authorize.srf"))
        assertFalse(XboxLiveClient.isAllowedAuthUrl("javascript:alert(1)"))
        assertFalse(XboxLiveClient.isAllowedAuthUrl("https://login.live.com.evil.example/steal"))
        assertFalse(XboxLiveClient.isAllowedAuthUrl("file:///etc/passwd"))
    }

    @Test
    fun `xbox live redirect parser extracts auth code and preserves literal plus signs in tokens`() {
        val codeRedirect = "https://login.live.com/oauth20_desktop.srf?code=M.C501_BAY.2.U.abc-123&lc=1033"
        assertEquals("M.C501_BAY.2.U.abc-123", XboxLiveClient.extractAuthCodeFromRedirectUrl(codeRedirect))

        // Regression test: literal '+' in RPS access_token MUST stay '+' (never become a space)
        val plusToken = "https://login.live.com/oauth20_desktop.srf#access_token=EwB+123%2B456/==&token_type=bearer"
        assertEquals("EwB+123+456/==", XboxLiveClient.extractAccessTokenFromRedirectUrl(plusToken))

        val errorRedirect = "https://login.live.com/oauth20_desktop.srf?error=access_denied&error_description=User+cancelled"
        val err = XboxLiveClient.parseRedirectUrl(errorRedirect)
        assertTrue(err is XboxOAuthRedirectResult.AuthError)
        assertEquals("User cancelled", (err as XboxOAuthRedirectResult.AuthError).description)

        val spoofed = "https://evil.example/oauth20_desktop.srf?code=stolen"
        assertNull(XboxLiveClient.parseRedirectUrl(spoofed))

        val insecure = "http://login.live.com/oauth20_desktop.srf?code=stolen"
        assertNull(XboxLiveClient.parseRedirectUrl(insecure))
    }

    @Test
    fun `xbox live https sanitizer blocks insecure schemes`() {
        assertEquals(
            "https://gameclipscontent-d2001.xboxlive.com/clip.mp4",
            XboxLiveClient.sanitizeHttpsUrl("https://gameclipscontent-d2001.xboxlive.com/clip.mp4")
        )
        assertEquals("", XboxLiveClient.sanitizeHttpsUrl("http://insecure.example/clip.mp4"))
        assertEquals("", XboxLiveClient.sanitizeHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun `phone media controller formats music app labels and sanitizes artwork uris`() {
        assertEquals("Spotify", PhoneMediaController.formatAppNameFromPackage("com.spotify.music"))
        assertEquals("YouTube Music", PhoneMediaController.formatAppNameFromPackage("com.google.android.apps.youtube.music"))
        assertEquals("Apple Music", PhoneMediaController.formatAppNameFromPackage("com.apple.android.music"))
        assertEquals("Myplayer", PhoneMediaController.formatAppNameFromPackage("com.acme.myplayer"))

        assertEquals(
            "https://i.scdn.co/image/abc123",
            PhoneMediaController.sanitizeArtworkUri("https://i.scdn.co/image/abc123")
        )
        assertEquals(
            "content://com.spotify.music/art/1",
            PhoneMediaController.sanitizeArtworkUri("content://com.spotify.music/art/1")
        )
        assertEquals("", PhoneMediaController.sanitizeArtworkUri("http://insecure.example/art.jpg"))
        assertEquals("", PhoneMediaController.sanitizeArtworkUri("file:///sdcard/secret.png"))
    }

    @Test
    fun `display dpi classifier buckets and auto profiles adapt to screen metrics`() {
        assertEquals("mdpi", com.example.ui.theme.DisplayDpiClassifier.classifyBucket(160))
        assertEquals("hdpi", com.example.ui.theme.DisplayDpiClassifier.classifyBucket(240))
        assertEquals("xhdpi", com.example.ui.theme.DisplayDpiClassifier.classifyBucket(320))
        assertEquals("xxhdpi", com.example.ui.theme.DisplayDpiClassifier.classifyBucket(440))
        assertEquals("xxxhdpi", com.example.ui.theme.DisplayDpiClassifier.classifyBucket(560))

        assertEquals(
            com.example.data.DisplayScaleMode.SPACIOUS,
            com.example.ui.theme.DisplayDpiClassifier.resolveAutoProfile(dpi = 440, smallestWidthDp = 600, fontScale = 1.0f)
        )
        assertEquals(
            com.example.data.DisplayScaleMode.COMPACT,
            com.example.ui.theme.DisplayDpiClassifier.resolveAutoProfile(dpi = 420, smallestWidthDp = 340, fontScale = 1.0f)
        )
        assertEquals(
            com.example.data.DisplayScaleMode.BALANCED,
            com.example.ui.theme.DisplayDpiClassifier.resolveAutoProfile(dpi = 420, smallestWidthDp = 392, fontScale = 1.0f)
        )
    }

    @Test
    fun `liquid glass config normalizes optical parameters and wraps hsv tint hue`() {
        val raw = com.example.data.LiquidGlassConfig(
            depth = 1.5f,
            refraction = -0.2f,
            blur = 0.8f,
            specularity = 2.0f,
            tintStrength = -1.0f,
            tintHue = -30f,
            tintSaturation = 1.4f
        )
        val norm = raw.normalized()
        assertEquals(1.0f, norm.depth)
        assertEquals(0.0f, norm.refraction)
        assertEquals(0.8f, norm.blur)
        assertEquals(1.0f, norm.specularity)
        assertEquals(0.0f, norm.tintStrength)
        assertEquals(330f, norm.tintHue, 0.01f)
        assertEquals(1.0f, norm.tintSaturation)

        val wrappedHigh = com.example.data.LiquidGlassConfig(tintHue = 420f, tintSaturation = -0.3f).normalized()
        assertEquals(60f, wrappedHigh.tintHue, 0.01f)
        assertEquals(0.0f, wrappedHigh.tintSaturation)
    }

    @Test
    fun `xbox clip downloader builds safe mp4 filenames and targets Xbox Game Clips folder`() {
        val safe = com.example.network.XboxClipDownloader.buildSafeFileName(
            titleName = "../Halo: Infinite!",
            clipName = "Epic/No-Scope",
            clipId = "clip-00123456"
        )
        assertFalse(safe.contains(".."))
        assertFalse(safe.contains("/"))
        assertTrue(safe.endsWith(".mp4"))
        assertTrue(safe.contains("Halo"))
        assertEquals("Xbox Game Clips", com.example.network.XboxClipDownloader.CLIP_FOLDER_NAME)
        assertTrue(com.example.network.XboxClipDownloader.relativeMediaStorePath().endsWith("Xbox Game Clips"))
        assertEquals("Movies/Xbox Game Clips", com.example.network.XboxClipDownloader.displayFolderPath())
    }

    @Test
    fun `phone media controller parses spotify and poweramp metadata broadcasts and filters apps`() {
        val spotifySnap = PhoneMediaController.parseMetadataBroadcast(
            action = "com.spotify.music.metadatachanged",
            extras = mapOf(
                "track" to "Starboy",
                "artist" to "The Weeknd",
                "album" to "Starboy",
                "playing" to true
            )
        )
        assertNotNull(spotifySnap)
        assertEquals("com.spotify.music", spotifySnap!!.packageName)
        assertEquals("Starboy", spotifySnap.trackTitle)
        assertEquals("The Weeknd", spotifySnap.artistName)
        assertEquals(true, spotifySnap.isPlaying)

        val powerampSnap = PhoneMediaController.parseMetadataBroadcast(
            action = "com.maxmpz.audioplayer.TRACK_CHANGED",
            extras = mapOf(
                "title" to "Midnight City",
                "artist" to "M83",
                "paused" to false
            )
        )
        assertNotNull(powerampSnap)
        assertEquals("com.maxmpz.audioplayer", powerampSnap!!.packageName)
        assertEquals("Midnight City", powerampSnap.trackTitle)
        assertEquals(true, powerampSnap.isPlaying)

        assertTrue(PhoneMediaController.matchesControlledApps("com.spotify.music", emptySet()))
        assertTrue(PhoneMediaController.matchesControlledApps("com.maxmpz.audioplayer", setOf("com.maxmpz.audioplayer")))
        assertFalse(PhoneMediaController.matchesControlledApps("com.spotify.music", setOf("com.maxmpz.audioplayer")))

        assertFalse(PhoneMediaController.shouldConnectMediaBrowser("com.google.android.apps.youtube.music"))
        assertFalse(PhoneMediaController.shouldConnectMediaBrowser("com.spotify.music"))
        assertTrue(PhoneMediaController.shouldConnectMediaBrowser("org.videolan.vlc"))
        assertTrue(PhoneMediaController.shouldConnectMediaBrowser("com.maxmpz.audioplayer"))
    }

    @Test
    fun `layout defaults normalize deduplicates appends missing cards and preserves at least one visible card`() {
        val raw = com.example.data.PageLayoutConfig(
            orderedCardIds = listOf(
                com.example.data.HubCardIds.SCENES,
                com.example.data.HubCardIds.SCENES,
                "unknown_card_id",
                com.example.data.HubCardIds.HOMEPAGE_WIDGETS
            ),
            hiddenCardIds = com.example.data.LayoutDefaults.specsFor(com.example.data.CustomizablePage.HUB)
                .map { it.id }
                .toSet() + "unknown_card_id",
            swapLandscapePanes = true,
            stackOverflowIntoPager = false
        )

        val normalized = com.example.data.LayoutDefaults.normalize(com.example.data.CustomizablePage.HUB, raw)
        val canonicalCount = com.example.data.LayoutDefaults.specsFor(com.example.data.CustomizablePage.HUB).size

        assertEquals(canonicalCount, normalized.orderedCardIds.size)
        assertEquals(com.example.data.HubCardIds.SCENES, normalized.orderedCardIds[0])
        assertEquals(com.example.data.HubCardIds.HOMEPAGE_WIDGETS, normalized.orderedCardIds[1])
        assertFalse(normalized.orderedCardIds.contains("unknown_card_id"))
        // Must never allow all cards to be hidden — keeps the first card visible
        assertTrue(normalized.visibleOrderedIds().isNotEmpty())
        assertEquals(listOf(com.example.data.HubCardIds.SCENES), normalized.visibleOrderedIds())
        assertTrue(normalized.swapLandscapePanes)
        assertFalse(normalized.stackOverflowIntoPager)
    }

    @Test
    fun `container circle button size fits narrow landscape boxes and honors preferred and min bounds`() {
        // Wide box: returns preferred size
        val wide = com.example.ui.theme.DisplayDpiClassifier.computeContainerCircleButtonSize(
            availableWidth = androidx.compose.ui.unit.Dp(400f),
            buttonCount = 4,
            gap = androidx.compose.ui.unit.Dp(12f),
            preferredSize = androidx.compose.ui.unit.Dp(54f),
            minSize = androidx.compose.ui.unit.Dp(38f)
        )
        assertEquals(54f, wide.value, 0.01f)

        // Tight landscape pane: shrinks proportionally so 4 buttons + 3 gaps fit exactly
        val tight = com.example.ui.theme.DisplayDpiClassifier.computeContainerCircleButtonSize(
            availableWidth = androidx.compose.ui.unit.Dp(210f),
            buttonCount = 4,
            gap = androidx.compose.ui.unit.Dp(10f),
            preferredSize = androidx.compose.ui.unit.Dp(54f),
            minSize = androidx.compose.ui.unit.Dp(38f)
        )
        // (210 - 30) / 4 = 45dp
        assertEquals(45f, tight.value, 0.01f)

        // Very tight box: clamps cleanly to minSize
        val ultraTight = com.example.ui.theme.DisplayDpiClassifier.computeContainerCircleButtonSize(
            availableWidth = androidx.compose.ui.unit.Dp(140f),
            buttonCount = 4,
            gap = androidx.compose.ui.unit.Dp(10f),
            preferredSize = androidx.compose.ui.unit.Dp(54f),
            minSize = androidx.compose.ui.unit.Dp(38f)
        )
        assertEquals(38f, ultraTight.value, 0.01f)
    }
}
