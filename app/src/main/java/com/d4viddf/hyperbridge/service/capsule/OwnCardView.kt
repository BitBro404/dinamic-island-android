package com.d4viddf.hyperbridge.service.capsule

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import com.d4viddf.hyperbridge.ui.panel.AppButton
import com.d4viddf.hyperbridge.ui.panel.BrightnessRow
import com.d4viddf.hyperbridge.ui.panel.MemoryText
import com.d4viddf.hyperbridge.ui.panel.NoteActivity
import com.d4viddf.hyperbridge.ui.panel.TimersRow
import com.d4viddf.hyperbridge.ui.panel.TorchButton
import com.d4viddf.hyperbridge.ui.panel.VolumeRow
import com.d4viddf.hyperbridge.ui.panel.WeatherActivity
import com.d4viddf.hyperbridge.service.safeParseColorFallback

/** [index] is its place among the [count] cards. As tall as its pieces. */
@Composable
internal fun OwnCardView(card: OwnCard, index: Int, count: Int, modifier: Modifier, onClosed: () -> Unit) {
    val ink = LocalInk.current
    val accent = ink.accent(safeParseColorFallback(card.color, Color.White))
    Column(modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // The camera is between both ends.
        Row(Modifier.fillMaxWidth().heightIn(min = 24.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                card.name, Modifier.widthIn(max = 130.dp), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (count > 1) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(count) { Box(Modifier.size(6.dp).background(if (it == index) accent else ink.tile, CircleShape)) }
            }
        }
        card.pieces.forEach { Piece(it, card, index, accent, onClosed) }
    }
}

@Composable
private fun Piece(piece: OwnCard.Piece, card: OwnCard, index: Int, accent: Color, onClosed: () -> Unit) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val open = { intent: Intent ->
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        onClosed()
    }
    when (piece) {
        OwnCard.Piece.APPS -> {
            val shape = LocalCapsuleStyle.current.notices.icon.toShape(12.dp)
            if (card.apps.isEmpty()) Text(stringResource(R.string.piece_apps_empty), color = ink.soft, fontSize = 14.sp)
            else Row(Modifier.fillMaxWidth(), horizontalArrangement = if (card.apps.size < 4) Arrangement.spacedBy(16.dp) else Arrangement.SpaceBetween) {
                card.apps.forEach { AppButton(it, shape, onOpened = onClosed) }
            }
        }
        OwnCard.Piece.TOOLS -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TorchButton(accent)
            TimersRow(accent, onClosed)
        }
        OwnCard.Piece.BRIGHTNESS -> BrightnessRow(accent)
        OwnCard.Piece.VOLUME -> VolumeRow(accent)
        OwnCard.Piece.WEATHER -> {
            val latest by WeatherSource.latest.collectAsState()
            val weather = latest
            if (weather == null) Text(stringResource(R.string.weather_card_empty), color = ink.soft, fontSize = 14.sp)
            else Tile(Modifier.clickable { open(Intent(context, WeatherActivity::class.java)) }) {
                Text(weather.emoji, fontSize = 22.sp)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(weather.kind.labelRes), color = ink.main, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.weather_island_range, weather.max, weather.min), color = ink.soft, fontSize = 13.sp)
                }
                Text("${weather.temperature}°", color = accent, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        OwnCard.Piece.STATUS -> Tile {
            val battery = remember { batteryPercent(context) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.piece_battery, battery), color = ink.main, fontSize = 14.sp)
                ProgressLine(battery / 100f, accent, isMoving = false, Modifier.fillMaxWidth(), thickness = 6.dp)
                MemoryText()
            }
        }
        OwnCard.Piece.NOTE -> Tile(Modifier.clickable { open(Intent(context, NoteActivity::class.java).putExtra(NoteActivity.EXTRA_CARD, index)) }) {
            Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null, tint = accent)
            Text(
                card.note.ifBlank { stringResource(R.string.piece_note_empty) }, Modifier.weight(1f),
                color = if (card.note.isBlank()) ink.soft else ink.main, fontSize = 14.sp, maxLines = NOTE_LINES, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Tile(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(LocalInk.current.tile).then(modifier).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, content = content
)

private fun batteryPercent(context: Context): Int =
    context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)

private const val NOTE_LINES = 5
