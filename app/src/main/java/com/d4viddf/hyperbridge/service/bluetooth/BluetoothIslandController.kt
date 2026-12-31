package com.d4viddf.hyperbridge.service.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.BriefIsland
import com.d4viddf.hyperbridge.service.capsule.CapsuleEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Short island with the battery of earphones or a watch when they connect. */
@SuppressLint("MissingPermission")
class BluetoothIslandController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val preferences: AppPreferences,
    onIslandActiveChanged: (Boolean) -> Unit
) {
    private val island = BriefIsland(context, scope, BUSINESS, CapsuleEvent.TYPE_ON) { active ->
        if (!active) shownAddress = null
        onIslandActiveChanged(active)
    }
    private val announcements = BluetoothAnnouncements()
    private var registered = false
    private var pending: Job? = null
    private var shownAddress: String? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            if (!hasPermission(context)) return
            val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> onConnected(device)
                ACTION_BATTERY_LEVEL_CHANGED -> {
                    // The level often arrives a little after the connection: fill it in.
                    val battery = validBattery(intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1)) ?: return
                    val kind = BluetoothKind.fromMajorClass(device.bluetoothClass?.majorDeviceClass) ?: return
                    if (device.address == shownAddress) post(device, kind, battery)
                }
            }
        }
    }

    fun start() {
        scope.launch {
            preferences.bluetoothIslandFlow.collectLatest { enabled -> if (enabled) register() else stop() }
        }
    }

    fun stop() {
        if (registered) runCatching { context.unregisterReceiver(receiver) }
        registered = false
        pending?.cancel()
        island.hide()
    }

    private fun register() {
        if (registered) return
        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED).apply { addAction(ACTION_BATTERY_LEVEL_CHANGED) }
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        registered = true
    }

    private fun onConnected(device: BluetoothDevice) {
        if (device.bondState != BluetoothDevice.BOND_BONDED) return
        val kind = BluetoothKind.fromMajorClass(device.bluetoothClass?.majorDeviceClass) ?: return
        if (context.getSystemService(PowerManager::class.java)?.isInteractive != true) return
        if (!announcements.shouldAnnounce(device.address, kind, SystemClock.elapsedRealtime())) return
        pending?.cancel()
        pending = scope.launch {
            delay(SETTLE_MS)
            post(device, kind, readBattery(device))
        }
    }

    private fun post(device: BluetoothDevice, kind: BluetoothKind, battery: Int?) {
        val name = device.alias ?: device.name ?: return
        val detail = battery?.let { context.getString(R.string.bluetooth_island_battery, it) }
            ?: context.getString(R.string.bluetooth_island_connected)
        shownAddress = device.address
        island.show(kind.emoji, name, detail, battery)
    }

    companion object {
        private const val BUSINESS = "hyperbridge_bluetooth"
        val NOTIFICATION_ID = BUSINESS.hashCode()
        private const val SETTLE_MS = 2_000L

        // Hidden constants of BluetoothDevice, stable since Android 8.
        private const val ACTION_BATTERY_LEVEL_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

        /** Hidden getter; when a ROM blocks it, the island just shows the name until the broadcast. */
        private fun readBattery(device: BluetoothDevice): Int? = runCatching {
            validBattery(BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as Int)
        }.getOrNull()

        /** Earphones and watches connected right now. */
        fun connectedDevices(context: Context): List<ConnectedBluetooth> {
            if (!hasPermission(context)) return emptyList()
            return runCatching {
                // Hidden getter too: the public API only lists connections per profile, asynchronously.
                val isConnected = BluetoothDevice::class.java.getMethod("isConnected")
                context.getSystemService(BluetoothManager::class.java).adapter?.bondedDevices.orEmpty()
                    .filter { isConnected.invoke(it) == true }
                    .mapNotNull { device ->
                        val kind = BluetoothKind.fromMajorClass(device.bluetoothClass?.majorDeviceClass)
                        val name = device.alias ?: device.name
                        if (kind == null || name == null) null else ConnectedBluetooth(name, kind, readBattery(device))
                    }
            }.onFailure { Log.w("BluetoothIsland", "Cannot list connected devices", it) }.getOrDefault(emptyList())
        }

        fun hasPermission(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    }
}
