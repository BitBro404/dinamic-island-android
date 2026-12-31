package com.d4viddf.hyperbridge.service.capsule

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import kotlinx.coroutines.delay

private const val MAX_ACTIONS = 3
private val CAMERA = 30.dp

/** The color the island brings, if any. */
internal val IslandContent.ownColor: Color? get() = color?.let { safeParseColorFallback(it, Color.Black) }?.takeIf { it != Color.Black }

/** Readable on the capsule. */
@Composable
private fun IslandContent.accent(): Color = LocalInk.current.accent(ownColor ?: Color(0xFF0A84FF))

internal fun islandCardHeight(island: CapsuleIsland): Dp =
    112.dp + (if (island.content.progress != null) 20.dp else 0.dp) + (if (island.actions.isNotEmpty()) 56.dp else 0.dp)

/** Icon at the left of the camera, and at the right whatever says the most. */
@Composable
internal fun IslandRest(island: CapsuleIsland, height: Dp) {
    val content = island.content
    val size = with(LocalDensity.current) { (height * 0.38f).toSp() }
    val clock = clockText(content.clock)
    val right = clock ?: content.rightText ?: content.leftText
    Row(
        Modifier.fillMaxWidth().height(height).padding(horizontal = height * 0.22f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Picture(island, content.leftPic ?: content.smallPic, height * 0.62f, corner = 6.dp)
            content.leftText?.takeIf { it != right }?.let { RestText(it, size, TextAlign.Start) }
        }
        Box(Modifier.width(CAMERA))
        Row(
            Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            right?.let { RestText(it, size, TextAlign.End, Modifier.weight(1f, fill = false)) }
            if (content.progress != null && clock == null) Ring(content, height * 0.5f)
            else if (right == null) Picture(island, content.rightPic, height * 0.62f, corner = 6.dp)
        }
    }
}

@Composable
private fun RestText(text: String, size: TextUnit, align: TextAlign, modifier: Modifier = Modifier) = Text(
    text, modifier, color = LocalInk.current.main, fontSize = size, fontWeight = FontWeight.SemiBold,
    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = align
)

@Composable
internal fun IslandBubble(island: CapsuleIsland, height: Dp) {
    if (island.content.progress != null) Ring(island.content, height * 0.86f)
    Picture(island, island.content.smallPic, height * 0.56f, corner = height)
}

@Composable
private fun Ring(content: IslandContent, size: Dp) = CircularProgressIndicator(
    progress = { (content.progress ?: 0) / 100f },
    modifier = Modifier.size(size), color = content.accent(), trackColor = LocalInk.current.tile, strokeWidth = 3.dp
)

@Composable
internal fun IslandCard(island: CapsuleIsland, modifier: Modifier, onCollapse: () -> Unit, onOpened: () -> Unit) {
    val context = LocalContext.current
    val content = island.content
    val clock = clockText(content.clock)
    Column(
        modifier
            .fillMaxWidth()
            .height(islandCardHeight(island))
            .clickable(enabled = island.notification.contentIntent != null) {
                onCollapse()
                openIsland(context, island, onOpened)
            }
            .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Picture(island, content.cardPic ?: content.leftPic ?: content.smallPic, 52.dp, corner = 14.dp)
            Column(Modifier.weight(1f)) {
                val title = content.title ?: content.leftText ?: content.rightText
                title?.let { Text(it, color = LocalInk.current.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                content.detail?.takeIf { it != title }?.let { Text(it, color = LocalInk.current.soft, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            }
            clock?.let { Text(it, color = LocalInk.current.main, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
        }
        content.progress?.let { progress ->
            val shown by animateFloatAsState(progress / 100f, label = "progress")
            LinearProgressIndicator(
                progress = { shown }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp),
                color = content.accent(), trackColor = LocalInk.current.tile, gapSize = 0.dp, drawStopIndicator = {}
            )
        }
        if (island.actions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                island.actions.take(MAX_ACTIONS).forEachIndexed { index, action ->
                    val presses = remember { MutableInteractionSource() }
                    // The icons of a call bring their own colors.
                    val fill = if (index == 0 && action.icon == null) content.accent() else null
                    Box(
                        Modifier
                            .weight(1f)
                            .shrinkWhenPressed(presses)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(fill ?: LocalInk.current.tile)
                            .clickable(presses, LocalIndication.current, role = Role.Button) {
                                onCollapse()
                                send(context, action.action.actionIntent)
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (action.icon != null) {
                            Image(remember(action.icon) { action.icon.asImageBitmap() }, contentDescription = null, Modifier.size(40.dp))
                        } else {
                            Text(action.title, color = if (fill != null) Ink.on(fill).main else LocalInk.current.main, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Picture(island: CapsuleIsland, key: String?, size: Dp, corner: Dp) {
    val bitmap = island.pictures[key] ?: return
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Image(image, contentDescription = null, Modifier.size(size).clip(RoundedCornerShape(corner)), contentScale = ContentScale.Fit)
}

/** Wakes up once per second, only while there is a clock. */
@Composable
private fun clockText(clock: IslandClock?): String? {
    if (clock == null) return null
    val text by produceState(clock.text(System.currentTimeMillis()), clock) {
        while (true) {
            val now = System.currentTimeMillis()
            value = clock.text(now)
            delay(1000 - Math.floorMod(now - clock.at, 1000L))
        }
    }
    return text
}

/** [onClose] runs for the islands that end when they are opened: HyperOS removes those itself. */
internal fun openIsland(context: Context, island: CapsuleIsland, onClose: () -> Unit) {
    val closes = island.notification.flags and Notification.FLAG_AUTO_CANCEL != 0
    if (send(context, island.notification.contentIntent) && closes) onClose()
}

/** @return false when the app behind it is gone. */
internal fun send(context: Context, intent: PendingIntent?): Boolean = runCatching {
    // Android blocks activities opened from a window over other apps unless the sender allows it.
    val options = ActivityOptions.makeBasic()
        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
    checkNotNull(intent).send(context, 0, null, null, null, null, options.toBundle())
}.onFailure { Log.w("IslandCapsule", "Could not open: ${it.javaClass.simpleName}") }.isSuccess
