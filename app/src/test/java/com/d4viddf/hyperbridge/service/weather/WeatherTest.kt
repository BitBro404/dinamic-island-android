package com.d4viddf.hyperbridge.service.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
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
