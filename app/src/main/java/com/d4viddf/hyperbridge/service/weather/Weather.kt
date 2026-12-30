package com.d4viddf.hyperbridge.service.weather

import com.d4viddf.hyperbridge.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherKind(val emoji: String, val labelRes: Int) {
    CLEAR("☀️", R.string.weather_clear),
    PARTLY_CLOUDY("⛅", R.string.weather_partly_cloudy),
    CLOUDY("☁️", R.string.weather_cloudy),
    FOG("🌫️", R.string.weather_fog),
    RAIN("🌧️", R.string.weather_rain),
    SNOW("❄️", R.string.weather_snow),
    STORM("⛈️", R.string.weather_storm);

    companion object {
        /** WMO codes, as documented by Open-Meteo. */
        fun fromCode(code: Int): WeatherKind = when (code) {
            0 -> CLEAR
            1, 2 -> PARTLY_CLOUDY
            45, 48 -> FOG
            in 51..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            in 95..99 -> STORM
            else -> CLOUDY
        }
    }
}

data class Weather(
    val temperature: Int,
    val kind: WeatherKind,
    val isDay: Boolean,
    val max: Int,
    val min: Int,
    val rainPercent: Int?,
    val city: String?
) {
    val emoji: String get() = if (kind == WeatherKind.CLEAR && !isDay) "🌙" else kind.emoji

    companion object {
        /** Two decimals is about 1 km: enough for weather, and all that ever leaves the phone. */
        fun url(latitude: Double, longitude: Double): String = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f" +
                "&current=temperature_2m,weather_code,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&forecast_days=1&timezone=auto",
            latitude, longitude
        )

        fun parse(json: String, city: String?): Weather? = runCatching {
            val root = Json.parseToJsonElement(json).jsonObject
            val current = root.getValue("current").jsonObject
            val daily = root.getValue("daily").jsonObject
            fun today(key: String) = daily[key]?.jsonArray?.firstOrNull()?.rounded()
            Weather(
                temperature = current["temperature_2m"]?.rounded()!!,
                kind = WeatherKind.fromCode(current["weather_code"]?.rounded()!!),
                isDay = current["is_day"]?.rounded() != 0,
                max = today("temperature_2m_max")!!,
                min = today("temperature_2m_min")!!,
                rainPercent = today("precipitation_probability_max"),
                city = city
            )
        }.getOrNull()

        private fun JsonElement.rounded(): Int? = jsonPrimitive.doubleOrNull?.roundToInt()
    }
}
