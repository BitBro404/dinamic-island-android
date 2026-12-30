package com.d4viddf.hyperbridge.service.weather

import java.time.LocalDateTime

/** Decides when rain is worth an island. In memory, so a service restart can repeat one alert. */
class RainAlerts {
    private var lastAlert: LocalDateTime? = null

    /** The hour rain is expected, or null when there is nothing new to say. */
    fun next(weather: Weather, now: LocalDateTime): HourForecast? {
        if (weather.kind == WeatherKind.RAIN || weather.kind == WeatherKind.STORM) return null
        if (lastAlert?.let { now < it.plusHours(QUIET_HOURS) } == true) return null
        return weather.hours
            .firstOrNull { it.time > now && it.time <= now.plusHours(AHEAD_HOURS) && (it.rainPercent ?: 0) >= MIN_PERCENT }
            ?.also { lastAlert = now }
    }

    private companion object {
        const val AHEAD_HOURS = 2L
        const val QUIET_HOURS = 6L
        const val MIN_PERCENT = 60
    }
}
