package com.d4viddf.hyperbridge.service.systemtoggles

import android.bluetooth.BluetoothAdapter
import android.provider.Settings

/** What the switches of the quick panel do. Android lets an app change only a few of them, so the rest open the shortest way there. */
object PanelToggles {
    val BIG = listOf(SystemToggle.WIFI, SystemToggle.MOBILE_DATA, SystemToggle.BLUETOOTH, SystemToggle.HOTSPOT)
    val ROUND = SystemToggle.entries - BIG.toSet()

    fun isLit(value: ToggleValue?): Boolean = value == ToggleValue.ON || value == ToggleValue.RING

    /** The screen a tap opens, or null when the app changes it by itself. */
    fun opens(toggle: SystemToggle, value: ToggleValue?): String? = when (toggle) {
        SystemToggle.RINGER, SystemToggle.DO_NOT_DISTURB, SystemToggle.AUTO_BRIGHTNESS -> null
        SystemToggle.WIFI -> Settings.Panel.ACTION_WIFI
        SystemToggle.NFC -> Settings.Panel.ACTION_NFC
        SystemToggle.BLUETOOTH -> if (value == ToggleValue.OFF) BluetoothAdapter.ACTION_REQUEST_ENABLE else settings(toggle)
        else -> settings(toggle)
    }

    fun settings(toggle: SystemToggle): String = when (toggle) {
        SystemToggle.HOTSPOT -> "android.settings.TETHER_SETTINGS"
        SystemToggle.DO_NOT_DISTURB -> "android.settings.ZEN_MODE_SETTINGS"
        else -> toggle.settingsAction ?: Settings.ACTION_SETTINGS
    }

    fun nextRinger(value: ToggleValue?): ToggleValue = when (value) {
        ToggleValue.RING -> ToggleValue.VIBRATE
        ToggleValue.VIBRATE -> ToggleValue.SILENT
        else -> ToggleValue.RING
    }
}
