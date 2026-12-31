package com.d4viddf.hyperbridge.ui.panel

import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import com.d4viddf.hyperbridge.service.weather.DayForecast

/** Weather on its own card, away from the quick panel. */
class WeatherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            HyperBridgeTheme(darkTheme = true) {
                IslandSheet(onClosed = ::finish) {
                    val weather by WeatherSource.latest.collectAsState()
                    weather?.let { WeatherCard(it) }
                        ?: Text(stringResource(R.string.weather_card_empty), color = Grey, fontSize = 15.sp)
                }
            }
        }
    }

    // A card left open behind another app would cover it on return.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }
}

@Composable
private fun WeatherCard(weather: Weather) {
    val scroll = rememberScrollState()
    Column(
        // Only scrolls when large text does not fit, so a swipe up still closes the card.
        Modifier.verticalScroll(scroll, enabled = scroll.maxValue > 0),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        WeatherRow(weather)
        Details(weather)
        HoursRow(weather)
        val today = LocalDate.now()
        weather.daysFrom(today).forEach { DayRow(it, isToday = it.date == today) }
        Text("Open-Meteo", color = Grey, fontSize = 11.sp)
    }
}

@Composable
private fun WeatherRow(weather: Weather) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(weather.emoji, fontSize = 36.sp)
        Column(Modifier.weight(1f)) {
            Text(weather.city ?: stringResource(weather.kind.labelRes), color = Color.White, fontSize = 17.sp)
            Text(
                listOfNotNull(
                    stringResource(weather.kind.labelRes),
                    weather.rainPercent?.let { stringResource(R.string.weather_island_rain, it) }
                ).joinToString(" · "),
                color = Grey, fontSize = 13.sp
            )
            Text(stringResource(R.string.weather_island_range, weather.max, weather.min), color = Grey, fontSize = 13.sp)
        }
        Text("${weather.temperature}°", color = Color.White, fontSize = 36.sp)
    }
}

@Composable
private fun Details(weather: Weather) {
    val time = timeFormat("h:mm a")
    val values = listOfNotNull(
        weather.feelsLike?.let { R.string.weather_feels_like to "$it°" },
        weather.humidity?.let { R.string.weather_humidity to "$it%" },
        weather.windKmh?.let { R.string.weather_wind to "$it km/h" },
        weather.uvMax?.let { R.string.weather_uv to "$it" },
        weather.sunrise?.let { R.string.weather_sunrise to it.format(time) },
        weather.sunset?.let { R.string.weather_sunset to it.format(time) }
    )
    values.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (label, value) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Tile).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(stringResource(label), color = Grey, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(value, color = Color.White, fontSize = 15.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun HoursRow(weather: Weather) {
    val hours = weather.nextHours(LocalDateTime.now(), 24)
    if (hours.isEmpty()) return
    val format = timeFormat("h a")
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        hours.forEach { hour ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(hour.time.format(format), color = Grey, fontSize = 11.sp, maxLines = 1)
                Text(hour.emoji, fontSize = 18.sp)
                Text("${hour.temperature}°", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun DayRow(day: DayForecast, isToday: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (isToday) stringResource(R.string.weather_today)
            else day.date.format(DateTimeFormatter.ofPattern("EEEE", locale)).replaceFirstChar { it.titlecase(locale) },
            Modifier.weight(1f), color = Color.White, fontSize = 15.sp, maxLines = 1
        )
        Text(day.emoji, fontSize = 18.sp)
        Text(
            day.rainPercent?.takeIf { it >= MIN_RAIN_SHOWN }?.let { "$it%" }.orEmpty(),
            Modifier.width(48.dp), color = RainBlue, fontSize = 13.sp, textAlign = TextAlign.End
        )
        Text("${day.min}°", Modifier.width(44.dp), color = Grey, fontSize = 15.sp, textAlign = TextAlign.End)
        Text("${day.max}°", Modifier.width(44.dp), color = Color.White, fontSize = 15.sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun timeFormat(twelveHours: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else twelveHours, locale)
}

private const val MIN_RAIN_SHOWN = 20
private val RainBlue = Color(0xFF64D2FF)
