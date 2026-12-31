package com.d4viddf.hyperbridge.service.weather

import android.content.Context
import android.os.PowerManager
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.BriefIsland
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Short island when rain is likely within two hours. Reuses the forecast already fetched for the pill. */
class RainIslandController(
    private val context: Context,
    private val scope: CoroutineScope,
    onIslandActiveChanged: (Boolean) -> Unit
) {
    private val island = BriefIsland(context, scope, BUSINESS, onActiveChanged = onIslandActiveChanged)
    private val alerts = RainAlerts()
    private var job: Job? = null

    fun start() {
        job = scope.launch {
            WeatherSource.latest.collect { weather ->
                // HyperOS keeps an island added with the screen off hidden; the next forecast tries again.
                if (weather == null || context.getSystemService(PowerManager::class.java)?.isInteractive != true) return@collect
                val hour = alerts.next(weather, LocalDateTime.now()) ?: return@collect
                val time = hour.time.format(DateTimeFormatter.ofPattern("H:mm"))
                island.show("🌧️", context.getString(R.string.rain_alert_title), context.getString(R.string.rain_alert_detail, time, hour.rainPercent), null)
            }
        }
    }

    fun stop() {
        job?.cancel()
        island.hide()
    }

    companion object {
        private const val BUSINESS = "hyperbridge_rain"
        val NOTIFICATION_ID = BUSINESS.hashCode()
    }
}
