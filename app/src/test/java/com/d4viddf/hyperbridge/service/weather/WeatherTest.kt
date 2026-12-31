package com.d4viddf.hyperbridge.service.weather

import java.time.LocalTime
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class WeatherTest {
    private val json = """{"current":{"temperature_2m":23.4,"weather_code":61,"is_day":1},
        "daily":{"temperature_2m_max":[27.6],"temperature_2m_min":[17.5],"precipitation_probability_max":[40]}}"""

    @Test
    fun parsesOpenMeteo() {
        assertEquals(Weather(23, WeatherKind.RAIN, true, 28, 18, 40, "Cali"), Weather.parse(json, "Cali"))
    }

    @Test
    fun missingRainProbabilityIsAllowedButBrokenDataIsNot() {
        assertNull(Weather.parse(json.replace("[40]", "[null]"), null)!!.rainPercent)
        assertNull(Weather.parse("{}", null))
        assertNull(Weather.parse("<html>", null))
    }

    @Test
    fun urlOnlyCarriesRoundedCoordinatesInAnyLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es-CO"))
            val url = Weather.url(3.451647, -76.531985)
            assertTrue(url, url.startsWith("https://api.open-meteo.com/v1/forecast?latitude=3.45&longitude=-76.53&"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun readsUpcomingHoursAndSurvivesBrokenOnes() {
        val hourly = ""","hourly":{"time":["2026-12-30T17:00","2026-12-30T18:00","2026-12-31T00:00"],
            "temperature_2m":[8.2,7.6,5.1],"weather_code":[1,51,0],"is_day":[1,0,0],"precipitation_probability":[10,75,null]}}"""
        val weather = Weather.parse(json.dropLast(1) + hourly, null)!!
        val next = weather.nextHours(LocalDateTime.parse("2026-12-30T17:20"), 5)
        assertEquals(
            listOf(
                HourForecast(LocalDateTime.parse("2026-12-30T18:00"), 8, "🌧️", 75),
                HourForecast(LocalDateTime.parse("2026-12-31T00:00"), 5, "🌙")
            ),
            next
        )
        val broken = Weather.parse(json.dropLast(1) + hourly.replace("T18:00", "T"), null)!!
        assertEquals(23, broken.temperature)
        assertTrue(broken.hours.isEmpty())
    }

    @Test
    fun readsTheDetailsAndTheWeek() {
        val full = """{"current":{"temperature_2m":23.4,"weather_code":3,"is_day":1,"apparent_temperature":25.6,
            "relative_humidity_2m":71,"wind_speed_10m":8.4},
            "daily":{"time":["2026-12-30","2026-12-31"],"temperature_2m_max":[27.6,26.1],"temperature_2m_min":[17.5,16.4],
            "precipitation_probability_max":[40,null],"weather_code":[3,95],"uv_index_max":[9.7,8],
            "sunrise":["2026-12-30T06:05","2026-12-31T06:06"],"sunset":["2026-12-30T18:01","2026-12-31T18:02"]}}"""
        val weather = Weather.parse(full, null)!!
        assertEquals(listOf(26, 71, 8, 10), listOf(weather.feelsLike, weather.humidity, weather.windKmh, weather.uvMax))
        assertEquals(LocalTime.of(6, 5), weather.sunrise)
        assertEquals(LocalTime.of(18, 1), weather.sunset)
        assertEquals(
            listOf(
                DayForecast(LocalDate.of(2026, 12, 30), "☁️", 28, 18, 40),
                DayForecast(LocalDate.of(2026, 12, 31), "⛈️", 26, 16)
            ),
            weather.days
        )
        assertEquals(weather.days.drop(1), weather.daysFrom(LocalDate.of(2026, 12, 31)))
        assertEquals(weather.days, weather.daysFrom(LocalDate.of(2026, 12, 30)))
        assertTrue(Weather.parse(full.replace("2026-12-31\"", "x\""), null)!!.days.isEmpty())
    }

    @Test
    fun mapsCodes() {
        assertEquals(WeatherKind.CLEAR, WeatherKind.fromCode(0))
        assertEquals(WeatherKind.PARTLY_CLOUDY, WeatherKind.fromCode(2))
        assertEquals(WeatherKind.CLOUDY, WeatherKind.fromCode(3))
        assertEquals(WeatherKind.FOG, WeatherKind.fromCode(45))
        assertEquals(WeatherKind.SNOW, WeatherKind.fromCode(75))
        assertEquals(WeatherKind.RAIN, WeatherKind.fromCode(81))
        assertEquals(WeatherKind.SNOW, WeatherKind.fromCode(86))
        assertEquals(WeatherKind.STORM, WeatherKind.fromCode(95))
    }
}
