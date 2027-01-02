package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import com.d4viddf.hyperbridge.data.AppPreferences
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import android.os.SystemClock
import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.hotspot.Hotspot
import com.d4viddf.hyperbridge.service.hotspot.HotspotIsland
import com.d4viddf.hyperbridge.service.hotspot.SpeedMeter
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Android only has something new every four to eight seconds. */
private const val READ_MS = 4_000L

/** The closed capsule and its card go on with the same readings. */
private val meter = SpeedMeter()

private val CapsuleIsland.devices: Int? get() =
    notification.extras.getInt(HotspotIsland.EXTRA_DEVICES, -1).takeIf { it >= 0 }

/** Reads only while it is on the capsule. */
@Composable
private fun <T> reading(read: () -> T): T {
    val value by produceState(read()) {
        while (true) {
            withContext(Dispatchers.IO) { meter.add(SystemClock.elapsedRealtime(), Hotspot.traffic()) }
            value = read()
            delay(READ_MS)
        }
    }
    return value
}

@Composable
private fun speedText(bits: Long?, isShort: Boolean = false): String {
    val locale = LocalConfiguration.current.locales[0]
    return if (isShort) Hotspot.shortRateText(bits, HotspotIsland.isMbps, locale) else Hotspot.rateText(bits, HotspotIsland.isMbps, locale)
}

/** The speed at the left of the camera and the devices at the right. */
@Composable
internal fun RowScope.HotspotSide(island: CapsuleIsland, isLeft: Boolean, side: SideStyle, height: Dp) {
    val color = side.color?.let { LocalInk.current.accent(safeParseColorFallback(it, Color.White)) } ?: LocalInk.current.main
    val density = LocalDensity.current
    if (!isLeft) {
        Icon(Icons.Rounded.Devices, stringResource(R.string.hotspot_devices_label), Modifier.size(height * 0.46f * side.iconSize / 100), tint = color)
        island.devices?.let { RestText("$it", with(density) { (height * 0.38f * side.textSize / 100).toSp() }, TextAlign.End, color = color) }
        return
    }
    val speed = reading(meter::speed)
    val size = with(density) { (height * 0.3f * side.textSize / 100).toSp() }
    Column(Modifier.weight(1f)) {
        listOf("↓ " to speed?.download, "↑ " to speed?.upload).forEach { (arrow, bits) ->
            BasicText(
                arrow + speedText(bits, island.isShort), maxLines = 1, softWrap = false,
                style = LocalTextStyle.current.merge(TextStyle(color = color, fontWeight = FontWeight.SemiBold, lineHeight = size * 1.15f)),
                autoSize = TextAutoSize.StepBased(minFontSize = size * 0.6f, maxFontSize = size)
            )
        }
    }
}

internal val HOTSPOT_CARD_HEIGHT get() = if (HotspotIsland.isBlocks) 268.dp else 254.dp

private val Download = Color(0xFF34C759)
private val Upload = Color(0xFF64A8FF)
private val TurnOff = Color(0xFFFF8A80)

@Composable
internal fun HotspotCard(island: CapsuleIsland, modifier: Modifier, onHide: () -> Unit, onTurnOff: () -> Unit) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val history = reading(meter::history)
    val speed = history.lastOrNull()?.speed
    val start = HotspotIsland.start
    // Read again with each new speed.
    val used = remember(history, start) {
        start?.let { Formatter.formatShortFileSize(context, (Hotspot.traffic().total - it.traffic.total).coerceAtLeast(0)) }
    }
    val since = start?.let { DateFormat.getTimeFormat(context).format(it.at) }
    Column(modifier, verticalArrangement = Arrangement.SpaceBetween) {
        if (HotspotIsland.isBlocks) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Picture(island.pictures[island.content.cardPic], 26.dp, CircleShape)
                Title(island, Modifier.weight(1f))
                island.content.detail?.let { Text(it, color = ink.soft, fontSize = 13.sp, maxLines = 1) }
            }
            Row(Modifier.fillMaxWidth().changesUnit(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Block("↓ ", R.string.hotspot_download, speed?.download, Download)
                Block("↑ ", R.string.hotspot_upload, speed?.upload, Upload)
            }
            Text(
                if (since == null || used == null) "" else stringResource(R.string.hotspot_used, since, used),
                color = ink.soft, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Download), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_toggle_hotspot), contentDescription = null, Modifier.size(22.dp), tint = Color.Black)
                }
                Column(Modifier.weight(1f)) {
                    Title(island)
                    val data = if (since == null || used == null) null else stringResource(R.string.hotspot_used_short, used, since)
                    Text(listOfNotNull(island.content.detail, data).joinToString(" · "), color = ink.soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Graph(history, Modifier.fillMaxWidth().height(48.dp))
            Row(Modifier.fillMaxWidth().changesUnit()) {
                if (speed == null) Text(stringResource(R.string.hotspot_measuring), color = ink.soft, fontSize = 16.sp, maxLines = 1)
                else listOf(Triple("↓ ", speed.download, Download), Triple("↑ ", speed.upload, Upload)).forEach { (arrow, bits, color) ->
                    Row(Modifier.weight(1f)) {
                        Text(arrow, color = ink.accent(color), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(speedText(bits), color = ink.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardAction(R.string.hotspot_hide, ink.main, onHide)
            // Android only lets its own apps turn it off, so this opens the screen with the switch.
            CardAction(R.string.hotspot_turn_off, ink.accent(TurnOff), onTurnOff)
        }
    }
}

@Composable
private fun Title(island: CapsuleIsland, modifier: Modifier = Modifier) =
    Text(island.content.title.orEmpty(), modifier, color = LocalInk.current.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)

/** A tap goes from kbps to Mbps and back. */
@Composable
private fun Modifier.changesUnit(): Modifier {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return clip(RoundedCornerShape(16.dp)).clickable(onClickLabel = stringResource(R.string.hotspot_change_unit), role = Role.Button) {
        HotspotIsland.isMbps = !HotspotIsland.isMbps
        scope.launch { AppPreferences(context).setHotspotMbps(HotspotIsland.isMbps) }
    }
}

@Composable
private fun RowScope.Block(arrow: String, label: Int, bits: Long?, color: Color) {
    val ink = LocalInk.current
    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(ink.tile).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Text(arrow + stringResource(label), color = ink.accent(color), fontSize = 13.sp, maxLines = 1)
        if (bits == null) Text(stringResource(R.string.hotspot_measuring), color = ink.soft, fontSize = 20.sp, maxLines = 1)
        else Text(speedText(bits), color = ink.main, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** The last minute, with now at the right. The numbers below say the same to a screen reader. */
@Composable
private fun Graph(history: List<SpeedMeter.Point>, modifier: Modifier) {
    val ink = LocalInk.current
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        drawLine(ink.tile, Offset(0f, size.height - stroke / 2), Offset(size.width, size.height - stroke / 2), stroke)
        val now = history.lastOrNull()?.at ?: return@Canvas
        val top = history.maxOf { maxOf(it.speed.download, it.speed.upload) }.coerceAtLeast(1)
        fun line(color: Color, bits: (SpeedMeter.Speed) -> Long) {
            val path = Path()
            history.forEachIndexed { index, point ->
                val x = size.width * (1 - (now - point.at).toFloat() / SpeedMeter.HISTORY_MS)
                val y = size.height - stroke - (size.height - stroke * 2) * bits(point.speed) / top
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, ink.accent(color), style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        line(Upload) { it.upload }
        line(Download) { it.download }
    }
}

@Composable
private fun RowScope.CardAction(label: Int, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(48.dp).clip(CircleShape).background(LocalInk.current.tile).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(stringResource(label), color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
}
