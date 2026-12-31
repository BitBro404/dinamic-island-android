package com.d4viddf.hyperbridge.service.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.BriefIsland
import kotlinx.coroutines.CoroutineScope

/** Short island when the battery drops to 20 % and to 10 %. */
class LowBatteryIslandController(
    private val context: Context,
    scope: CoroutineScope,
    onIslandActiveChanged: (Boolean) -> Unit
) {
    private val island = BriefIsland(context, scope, BUSINESS, onActiveChanged = onIslandActiveChanged)
    private val alerts = LowBatteryAlerts()
    private var level = 0
    private var pending = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1).takeIf { it >= 0 }?.let { it * 100 / scale } ?: return
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                if (alerts.onLevel(level, plugged)) pending = true
                if (plugged) pending = false
            }
            // HyperOS keeps an island added with the screen off hidden, so it waits for SCREEN_ON.
            if (pending && context.getSystemService(PowerManager::class.java)?.isInteractive == true) {
                pending = false
                island.show("🪫", context.getString(R.string.low_battery_title), context.getString(R.string.low_battery_detail, level), level)
            }
        }
    }

    fun start() {
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply { addAction(Intent.ACTION_SCREEN_ON) })
    }

    fun stop() {
        runCatching { context.unregisterReceiver(receiver) }
        island.hide()
    }

    companion object {
        private const val BUSINESS = "hyperbridge_low_battery"
        val NOTIFICATION_ID = BUSINESS.hashCode()
    }
}
