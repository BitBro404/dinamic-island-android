package com.d4viddf.hyperbridge.service.systemtoggles

import android.app.NotificationManager
import android.content.Context
import android.location.LocationManager
import android.media.AudioManager
import android.nfc.NfcAdapter
import android.os.PowerManager
import android.provider.Settings
import com.d4viddf.hyperbridge.service.hotspot.Hotspot

/** How each switch of the system is now. Null when the phone does not tell. */
class SystemToggleReader(private val context: Context) {
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val resolver = context.contentResolver

    fun value(toggle: SystemToggle): ToggleValue? = runCatching {
        when (toggle) {
            SystemToggle.BATTERY_SAVER -> powerManager?.let { SystemToggleSignals.fromBoolean(it.isPowerSaveMode) }
            SystemToggle.AIRPLANE_MODE -> SystemToggleSignals.fromBoolean(airplaneOn())
            SystemToggle.DO_NOT_DISTURB -> notificationManager?.let { SystemToggleSignals.fromInterruptionFilter(it.currentInterruptionFilter) }
            SystemToggle.RINGER -> audioManager?.let { SystemToggleSignals.fromRingerMode(it.ringerMode) }
            SystemToggle.BLUETOOTH -> globalFlag(SystemToggleIslandController.BLUETOOTH_ON)
            SystemToggle.WIFI -> globalInt("wifi_on")?.let { SystemToggleSignals.fromWifiSetting(it) }
            SystemToggle.MOBILE_DATA -> globalFlag(SystemToggleIslandController.MOBILE_DATA)
            // No public way to read its state, but its network interface is only there while it is on.
            SystemToggle.HOTSPOT -> SystemToggleSignals.fromBoolean(Hotspot.findInterface() != null)
            SystemToggle.NFC -> NfcAdapter.getDefaultAdapter(context)?.let { SystemToggleSignals.fromBoolean(it.isEnabled) }
            SystemToggle.LOCATION -> locationManager?.let { SystemToggleSignals.fromBoolean(it.isLocationEnabled) }
            SystemToggle.AUTO_BRIGHTNESS -> SystemToggleSignals.fromBoolean(
                Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            )
        }
    }.getOrNull()

    fun airplaneOn(): Boolean = globalInt(Settings.Global.AIRPLANE_MODE_ON) == 1

    private fun globalInt(name: String): Int? = runCatching { Settings.Global.getInt(resolver, name) }.getOrNull()

    private fun globalFlag(name: String): ToggleValue? = globalInt(name)?.let { SystemToggleSignals.fromBoolean(it != 0) }
}
