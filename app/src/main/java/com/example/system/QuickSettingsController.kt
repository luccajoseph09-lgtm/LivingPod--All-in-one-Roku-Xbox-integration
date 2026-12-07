package com.example.system

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.example.data.QuickSystemState

/**
 * Play-policy-compliant Quick Settings & System Panel controller.
 * Uses zero sensitive/restricted permissions — combines direct Android APIs
 * (CameraManager torch, AudioManager mute/volume, ConnectivityManager Wi-Fi status)
 * with Android Settings Panels and system intents.
 */
object QuickSettingsController {

    fun readSystemState(
        context: Context,
        currentFlashlightOn: Boolean = false,
        currentBrightness: Float = 0.75f
    ): QuickSystemState {
        val wifiConnected = isWifiConnected(context)
        val bluetoothOn = isBluetoothEnabled(context)
        val flashAvailable = runCatching {
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        }.getOrDefault(false)
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val isMuted = runCatching {
            audioManager?.isStreamMute(AudioManager.STREAM_MUSIC) == true ||
                (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) == 0)
        }.getOrDefault(false)

        return QuickSystemState(
            wifiConnected = wifiConnected,
            wifiLabel = if (wifiConnected) "Connected" else "Off",
            bluetoothEnabled = bluetoothOn,
            flashlightAvailable = flashAvailable,
            flashlightOn = currentFlashlightOn && flashAvailable,
            mediaMuted = isMuted,
            screenBrightness = currentBrightness.coerceIn(0.10f, 1f)
        )
    }

    private fun isWifiConnected(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    private fun isBluetoothEnabled(context: Context): Boolean = runCatching {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bm?.adapter?.isEnabled == true
    }.getOrDefault(false)

    /**
     * Toggles the device LED flashlight directly via CameraManager.setTorchMode (API 23+, no permission needed).
     */
    fun setFlashlight(context: Context, enable: Boolean): Boolean = runCatching {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return false
        val backFlashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false

        cameraManager.setTorchMode(backFlashCameraId, enable)
        true
    }.getOrDefault(false)

    /**
     * Toggles media stream mute directly via AudioManager (zero permissions required).
     */
    fun toggleMediaMute(context: Context): Boolean = runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return false
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_TOGGLE_MUTE,
            AudioManager.FLAG_SHOW_UI
        )
        audioManager.isStreamMute(AudioManager.STREAM_MUSIC) ||
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }.getOrDefault(false)

    fun openWifiPanel(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (launchIntent(context, Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))) return true
        }
        return launchIntent(context, Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    fun openBluetoothSettings(context: Context): Boolean {
        return launchIntent(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openVolumePanel(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (launchIntent(context, Intent(Settings.Panel.ACTION_VOLUME))) return true
        }
        return launchIntent(context, Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    fun openDndSettings(context: Context): Boolean {
        return launchIntent(context, Intent("android.settings.ZEN_MODE_SETTINGS")) ||
            launchIntent(context, Intent(Settings.ACTION_SOUND_SETTINGS))
    }

    fun openCastSettings(context: Context): Boolean {
        return launchIntent(context, Intent(Settings.ACTION_CAST_SETTINGS)) ||
            launchIntent(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openBatterySaverSettings(context: Context): Boolean {
        return launchIntent(context, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) ||
            launchIntent(context, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
    }

    fun openDisplaySettings(context: Context): Boolean {
        return launchIntent(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    fun openNotificationHistory(context: Context): Boolean {
        return launchIntent(context, Intent("android.settings.NOTIFICATION_HISTORY")) ||
            launchIntent(context, Intent(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS)) ||
            launchIntent(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun openAppNotificationsSettings(context: Context): Boolean {
        return launchIntent(context, Intent(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS)) ||
            launchIntent(context, Intent(Settings.ACTION_SETTINGS))
    }

    fun launchAppPackage(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        return launchIntent(context, intent)
    }

    private fun launchIntent(context: Context, intent: Intent): Boolean = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
