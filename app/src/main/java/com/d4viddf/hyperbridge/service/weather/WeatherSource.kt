package com.d4viddf.hyperbridge.service.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.resume

/** Weather at the approximate location. Refreshes only when asked, and at most every 30 minutes. */
class WeatherSource(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onChanged: () -> Unit
) {
    private var weather: Weather? = null
        set(value) {
            field = value
            latestWeather.value = value
        }
    private var fetchedAt = 0L
    private var nextAttemptAt = 0L
    private var job: Job? = null

    @Synchronized
    fun current(): Weather? {
        if (weather != null && SystemClock.elapsedRealtime() - fetchedAt >= MAX_AGE_MS) weather = null
        return weather
    }

    @Synchronized
    fun refreshIfStale() {
        if (job?.isActive == true || SystemClock.elapsedRealtime() < nextAttemptAt) return
        if (!hasLocationPermission(context)) return
        nextAttemptAt = SystemClock.elapsedRealtime() + RETRY_MS
        job = scope.launch(Dispatchers.IO) {
            val fresh = runCatching { fetch() }
                // The exception text can carry the URL, and with it the coordinates.
                .onFailure { Log.w(TAG, "Weather refresh failed: ${it.javaClass.simpleName}") }
                .getOrNull() ?: return@launch
            synchronized(this@WeatherSource) {
                weather = fresh
                fetchedAt = SystemClock.elapsedRealtime()
                nextAttemptAt = fetchedAt + REFRESH_MS
            }
            onChanged()
        }
    }

    @Synchronized
    fun clear() {
        job?.cancel()
        weather = null
        nextAttemptAt = 0L
    }

    private suspend fun fetch(): Weather? {
        val location = locate() ?: return null
        val connection = URL(Weather.url(location.latitude, location.longitude)).openConnection() as HttpsURLConnection
        val body = try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
        return Weather.parse(body, cityName(location))
    }

    @SuppressLint("MissingPermission")
    private suspend fun locate(): Location? {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) } ?: return null
        val fresh = withTimeoutOrNull(20_000L) {
            suspendCancellableCoroutine<Location?> { continuation ->
                manager.getCurrentLocation(provider, null, context.mainExecutor) { continuation.resume(it) }
            }
        }
        return fresh ?: manager.getLastKnownLocation(provider)
    }

    @Suppress("DEPRECATION")
    private fun cityName(location: Location): String? = runCatching {
        Geocoder(context).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
    }.getOrNull()

    companion object {
        private const val TAG = "WeatherSource"
        private val latestWeather = MutableStateFlow<Weather?>(null)

        /** Read by the panel, which runs in the same process. */
        val latest: StateFlow<Weather?> = latestWeather

        private const val REFRESH_MS = 30 * 60_000L
        private const val RETRY_MS = 5 * 60_000L
        private const val MAX_AGE_MS = 3 * 60 * 60_000L

        fun hasLocationPermission(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
}
