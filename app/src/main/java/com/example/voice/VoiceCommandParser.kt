package com.example.voice

sealed interface HubVoiceAction {
    data object PlayXboxScene : HubVoiceAction
    data object MovieNightScene : HubVoiceAction
    data object AllOffScene : HubVoiceAction
    data object WakeXbox : HubVoiceAction
    data object PowerOffXbox : HubVoiceAction
    data class RokuKey(val key: String, val label: String) : HubVoiceAction
    data class LaunchAppQuery(val query: String) : HubVoiceAction
    data object ToggleAmbientMode : HubVoiceAction
    data class Unrecognized(val transcript: String) : HubVoiceAction
}

object VoiceCommandParser {

    fun parse(rawTranscript: String): HubVoiceAction {
        val text = rawTranscript.trim().lowercase()
        if (text.isEmpty()) return HubVoiceAction.Unrecognized(rawTranscript)

        return when {
            // Multi-device smart scenes
            (text.contains("play") || text.contains("switch") || text.contains("gaming")) &&
                text.contains("xbox") -> HubVoiceAction.PlayXboxScene

            (text.contains("turn on") || text.contains("wake") || text.contains("start")) &&
                text.contains("xbox") -> HubVoiceAction.WakeXbox

            (text.contains("turn off") || text.contains("power off") || text.contains("shut off") ||
                text.contains("shut down") || text == "xbox off") &&
                text.contains("xbox") -> HubVoiceAction.PowerOffXbox

            text.contains("everything off") || text.contains("all off") ||
                text.contains("goodnight") || text.contains("good night") -> HubVoiceAction.AllOffScene

            text.contains("movie") || text.contains("tv home") -> HubVoiceAction.MovieNightScene

            text.contains("ambient") || text.contains("clock mode") ||
                text.contains("screensaver") -> HubVoiceAction.ToggleAmbientMode

            // TV Power
            (text.contains("turn off") || text.contains("power off") || text.contains("shut off")) &&
                (text.contains("tv") || text.contains("roku")) ->
                HubVoiceAction.RokuKey("PowerOff", "TV Power Off")

            (text.contains("turn on") || text.contains("power on") || text.contains("wake")) &&
                (text.contains("tv") || text.contains("roku")) ->
                HubVoiceAction.RokuKey("PowerOn", "TV Power On")

            // Volume
            text.contains("mute") || text.contains("unmute") ->
                HubVoiceAction.RokuKey("VolumeMute", "Mute Toggle")

            text.contains("volume up") || text.contains("louder") || text.contains("turn it up") ->
                HubVoiceAction.RokuKey("VolumeUp", "Volume Up")

            text.contains("volume down") || text.contains("quieter") || text.contains("softer") ||
                text.contains("turn it down") ->
                HubVoiceAction.RokuKey("VolumeDown", "Volume Down")

            // HDMI Inputs
            text.contains("hdmi 1") || text.contains("hdmi one") ->
                HubVoiceAction.RokuKey("InputHDMI1", "HDMI 1")
            text.contains("hdmi 2") || text.contains("hdmi two") ->
                HubVoiceAction.RokuKey("InputHDMI2", "HDMI 2")
            text.contains("hdmi 3") || text.contains("hdmi three") ->
                HubVoiceAction.RokuKey("InputHDMI3", "HDMI 3")
            text.contains("hdmi 4") || text.contains("hdmi four") ->
                HubVoiceAction.RokuKey("InputHDMI4", "HDMI 4")
            text.contains("live tv") || text.contains("antenna") ->
                HubVoiceAction.RokuKey("InputTuner", "Live TV")

            // App launching: "open netflix", "watch youtube", "launch disney"
            text.startsWith("open ") || text.startsWith("launch ") ||
                text.startsWith("watch ") || text.startsWith("start ") -> {
                val query = text.substringAfter(" ").trim()
                if (query.isNotEmpty()) HubVoiceAction.LaunchAppQuery(query)
                else HubVoiceAction.Unrecognized(rawTranscript)
            }

            // Playback & navigation
            text.contains("pause") || text.contains("resume") || text == "play" ->
                HubVoiceAction.RokuKey("Play", "Play / Pause")
            text.contains("rewind") -> HubVoiceAction.RokuKey("Rev", "Rewind")
            text.contains("fast forward") || text.contains("skip") ->
                HubVoiceAction.RokuKey("Fwd", "Fast Forward")
            text.contains("replay") -> HubVoiceAction.RokuKey("InstantReplay", "Replay")
            text.contains("go home") || text == "home" -> HubVoiceAction.RokuKey("Home", "Home")
            text.contains("go back") || text == "back" -> HubVoiceAction.RokuKey("Back", "Back")
            text == "select" || text == "ok" || text == "enter" ->
                HubVoiceAction.RokuKey("Select", "Select")
            text == "up" -> HubVoiceAction.RokuKey("Up", "Up")
            text == "down" -> HubVoiceAction.RokuKey("Down", "Down")
            text == "left" -> HubVoiceAction.RokuKey("Left", "Left")
            text == "right" -> HubVoiceAction.RokuKey("Right", "Right")

            else -> HubVoiceAction.Unrecognized(rawTranscript)
        }
    }
}
