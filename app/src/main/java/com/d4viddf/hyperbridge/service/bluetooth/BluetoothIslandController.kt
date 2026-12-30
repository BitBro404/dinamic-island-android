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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.models.HyperIslandData
import com.d4viddf.hyperbridge.service.BridgeNotificationChannels
import com.d4viddf.hyperbridge.service.translators.BaseTranslator
import com.d4viddf.hyperbridge.util.ShizukuManager
import com.d4viddf.hyperbridge.util.emojiBitmap
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.HyperPicture
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Short island with the battery of earphones or a watch when they connect. */
@SuppressLint("MissingPermission")
class BluetoothIslandController(
    context: Context,
    private val scope: CoroutineScope,
    private val preferences: AppPreferences,
    private val onIslandActiveChanged: (Boolean) -> Unit
) : BaseTranslator(context) {
    private val announcements = BluetoothAnnouncements()
    private var registered = false
    private var pending: Job? = null
    private var hideJob: Job? = null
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
        hideJob?.cancel()
        hide()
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
        val data = build(name, detail, battery, kind)
        val notification = NotificationCompat.Builder(context, BridgeNotificationChannels.ACTIVE)
            .setSmallIcon(R.drawable.ic_toggle_bluetooth)
            .setContentTitle(name)
            .setContentText(detail)
            .setSilent(true)
            .setTimeoutAfter(VISIBLE_MS)
            .addExtras(data.resources)
            .build()
        notification.extras.putString("miui.focus.param", data.jsonParam)
        shownAddress = device.address
        onIslandActiveChanged(true)
        ShizukuManager.notify(context, NOTIFICATION_ID, notification)
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(VISIBLE_MS)
            hide()
        }
    }

    private fun build(name: String, detail: String, battery: Int?, kind: BluetoothKind): HyperIslandData {
        val color = if (battery != null && battery <= LOW_BATTERY) RED else GREEN
        val builder = HyperIslandNotification.Builder(context, BUSINESS, name)
        builder.setEnableFloat(false)
        builder.setIslandFirstFloat(false)
        builder.setShowNotification(false)
        builder.setIslandConfig(timeout = (VISIBLE_MS / 1000).toInt(), dismissible = true, highlightColor = color)
        builder.addPicture(HyperPicture(PIC, emojiBitmap(kind.emoji)))
        builder.addPicture(getTransparentPicture(PIC_BADGE_BLANK))
        builder.setChatInfo(title = name, content = detail, pictureKey = PIC, appPkg = PIC_BADGE_BLANK)
        if (battery != null) {
            builder.setBigIslandProgressCircle(PIC, "$battery%", battery, color, true)
        } else {
            builder.setBigIslandInfo(
                left = ImageTextInfoLeft(1, PicInfo(1, PIC), TextInfo("", "")),
                right = ImageTextInfoRight(type = 2, textInfo = TextInfo(detail, ""))
            )
        }
        builder.setSmallIsland(PIC)
        return HyperIslandData(builder.buildResourceBundle(), builder.buildJsonParam())
    }

    private fun hide() {
        if (shownAddress == null) return
        shownAddress = null
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        onIslandActiveChanged(false)
    }

    companion object {
        private const val BUSINESS = "hyperbridge_bluetooth"
        val NOTIFICATION_ID = BUSINESS.hashCode()
        private const val PIC = "bluetooth_icon"
        private const val PIC_BADGE_BLANK = "bluetooth_badge_blank"
        private const val GREEN = "#34C759"
        private const val RED = "#FF3B30"
        private const val LOW_BATTERY = 20
        private const val SETTLE_MS = 2_000L
        private const val VISIBLE_MS = 6_000L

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
