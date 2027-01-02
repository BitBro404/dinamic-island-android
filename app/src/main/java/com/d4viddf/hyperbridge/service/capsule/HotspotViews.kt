package com.d4viddf.hyperbridge.service.capsule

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
private fun hotspotSpeed(): SpeedMeter.Speed? {
    val speed by produceState(meter.speed()) {
        while (true) {
            withContext(Dispatchers.IO) { meter.add(SystemClock.elapsedRealtime(), Hotspot.traffic()) }
            value = meter.speed()
            delay(READ_MS)
        }
    }
    return speed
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
    val speed = hotspotSpeed()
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

internal val HOTSPOT_CARD_HEIGHT = 234.dp

@Composable
internal fun HotspotCard(island: CapsuleIsland, modifier: Modifier, onHide: () -> Unit, onTurnOff: () -> Unit) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val speed = hotspotSpeed()
    Column(modifier, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Picture(island.pictures[island.content.cardPic], 26.dp, CircleShape)
            Text(island.content.title.orEmpty(), Modifier.weight(1f), color = ink.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            island.content.detail?.let { Text(it, color = ink.soft, fontSize = 13.sp, maxLines = 1) }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(R.string.hotspot_download to speed?.download, R.string.hotspot_upload to speed?.upload).forEach { (label, bits) ->
                Column(Modifier.weight(1f)) {
                    Text(stringResource(label), color = ink.soft, fontSize = 13.sp, maxLines = 1)
                    Text(speedText(bits), color = ink.main, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
        val start = HotspotIsland.start
        // Read again with each new speed.
        val used = remember(speed, start) { Hotspot.traffic().let { it.downloaded + it.uploaded } - (start?.traffic?.let { it.downloaded + it.uploaded } ?: 0) }
        Text(
            start?.let { stringResource(R.string.hotspot_used, DateFormat.getTimeFormat(context).format(it.at), Formatter.formatShortFileSize(context, used.coerceAtLeast(0))) }.orEmpty(),
            color = ink.soft, fontSize = 13.sp, maxLines = 1
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CardAction(R.string.hotspot_hide, ink.tile, ink.main, onHide)
            // Android only lets its own apps turn it off, so this opens the screen with the switch.
            CardAction(R.string.hotspot_turn_off, TurnOff, Color.White, onTurnOff)
        }
    }
}

/** White on it has a contrast of 5. */
private val TurnOff = Color(0xFFC62828)

@Composable
private fun RowScope.CardAction(label: Int, fill: Color, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(48.dp).clip(CircleShape).background(fill).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) { Text(stringResource(label), color = color, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1) }
}
