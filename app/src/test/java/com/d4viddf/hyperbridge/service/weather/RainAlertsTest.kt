package com.d4viddf.hyperbridge.service.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class RainAlertsTest {
    private val now = LocalDateTime.parse("2026-12-30T17:20")

    private fun weather(vararg hours: Pair<Long, Int?>, kind: WeatherKind = WeatherKind.CLOUDY) = Weather(
        20, kind, true, 25, 15, 80, "Cali",
        hours.map { (ahead, percent) -> HourForecast(now.withMinute(0).plusHours(ahead), 20, "☁️", percent) }
    )

    @Test
    fun alertsForTheFirstLikelyHourWithinTwoHours() {
        assertEquals(now.withMinute(0).plusHours(2), RainAlerts().next(weather(0L to 90, 1L to 30, 2L to 60), now)?.time)
        assertNull(RainAlerts().next(weather(1L to 59, 2L to null, 3L to 90), now))
    }

    @Test
    fun staysQuietWhileItAlreadyRains() {
        assertNull(RainAlerts().next(weather(1L to 90, kind = WeatherKind.RAIN), now))
        assertNull(RainAlerts().next(weather(1L to 90, kind = WeatherKind.STORM), now))
    }

    @Test
    fun alertsOncePerSixHours() {
        val alerts = RainAlerts()
        val rain = weather(1L to 90, 2L to 90, 7L to 90)
        assertEquals(90, alerts.next(rain, now)?.rainPercent)
        assertNull(alerts.next(rain, now.plusMinutes(30)))
        assertEquals(90, alerts.next(rain, now.plusHours(6))?.rainPercent)
    }
}
