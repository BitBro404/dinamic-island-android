package com.d4viddf.hyperbridge.service.capsule

import android.content.Context
import android.graphics.Bitmap
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.service.capsule.SideStyle.Shows
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

private val CAMERA = 30.dp

/** What a closed capsule has to show. [auto] draws a side as the app decides, with the sizes of the [SideStyle]. */
internal class RestContent(
    val scope: SideScope?,
    val packageName: String?,
    val app: CapsuleApp?,
    val picture: Bitmap?,
    val text: String?,
    val title: String?,
    val clock: IslandClock? = null,
    val progress: Int? = null,
    val accent: Color?,
    val auto: @Composable RowScope.(isLeft: Boolean, side: SideStyle) -> Unit
)

/** Both sides of the camera, as the user chose them. */
@Composable
internal fun Sides(rest: RestContent, height: Dp) {
    val sides = LocalCapsuleStyle.current.sidesOf(rest.scope, rest.packageName)
    Row(Modifier.fillMaxWidth().height(height).padding(horizontal = height * 0.22f), verticalAlignment = Alignment.CenterVertically) {
        Side(rest, sides.left ?: SideStyle(), isLeft = true, height, Modifier.weight(1f))
        Box(Modifier.width(CAMERA))
        Side(rest, sides.right ?: SideStyle(), isLeft = false, height, Modifier.weight(1f))
    }
}

@Composable
private fun Side(rest: RestContent, side: SideStyle, isLeft: Boolean, height: Dp, modifier: Modifier) = Row(
    modifier.offset(side.x.dp, side.y.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, if (isLeft) Alignment.Start else Alignment.End),
    verticalAlignment = Alignment.CenterVertically
) {
    val context = LocalContext.current
    val ink = LocalInk.current
    val chosen = side.color?.let { ink.accent(safeParseColorFallback(it, Color.White)) }
    val picture = height * 0.62f * side.iconSize / 100
    val shape = LocalCapsuleStyle.current.notices.icon.toShape(6.dp)
    val textSize = with(LocalDensity.current) { (height * 0.38f * side.textSize / 100).toSp() }
    val align = if (isLeft) TextAlign.Start else TextAlign.End

    @Composable
    fun Words(text: String?) =
        if (text == null) rest.auto(this, isLeft, side) else RestText(text, textSize, align, scrolls = LocalCapsuleStyle.current.notices.scrolls, color = chosen ?: ink.main)

    @Composable
    fun Shown(bitmap: Bitmap?) = if (bitmap == null) rest.auto(this, isLeft, side) else Picture(bitmap, picture, shape)

    // What this notice does not have, such as a picture, leaves the side as it was.
    when (side.shows) {
        Shows.AUTO -> rest.auto(this, isLeft, side)
        Shows.NOTHING -> Unit
        Shows.APP_ICON -> Shown(rest.app?.icon)
        Shows.PICTURE -> Shown(rest.picture)
        Shows.ICON -> CapsuleIcon.byName[side.icon]?.let {
            Icon(it.vector, contentDescription = null, Modifier.size(picture), tint = chosen ?: ink.accent(rest.accent))
        }
        Shows.TEXT -> Words(rest.text)
        Shows.TITLE -> Words(rest.title)
        Shows.APP_NAME -> Words(rest.app?.label)
        Shows.TIME -> Words(clockText(rest.clock))
        Shows.PROGRESS -> if (rest.progress == null) rest.auto(this, isLeft, side)
            else Ring(rest.progress, chosen ?: ink.accent(rest.accent), height * 0.5f * side.iconSize / 100)
        Shows.HOUR -> Words(everyMinute { hour(context) })
        Shows.BATTERY -> Words(everyMinute { "${batteryPercent(context)}%" })
    }
}

@Composable
internal fun Ring(progress: Int, color: Color, size: Dp, thickness: Dp = 3.dp) = CircularProgressIndicator(
    progress = { progress / 100f }, modifier = Modifier.size(size), color = color, trackColor = LocalInk.current.tile, strokeWidth = thickness
)

/** One frame per minute, and only while it is on the capsule. */
@Composable
private fun everyMinute(read: () -> String): String {
    val text by produceState(read()) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            value = read()
        }
    }
    return text
}

private fun hour(context: Context): String =
    LocalTime.now().format(DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"))

internal fun batteryPercent(context: Context): Int =
    context.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)

internal val CapsuleIsland.sideScope: SideScope? get() =
    if (event == CapsuleEvent.ON || event == CapsuleEvent.OFF) SideScope.EVENT else tint?.let { SideScope.valueOf(it.name) }
