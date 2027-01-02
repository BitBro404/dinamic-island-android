package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.service.hotspot.HotspotIsland
import com.d4viddf.hyperbridge.util.openSource
import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import kotlinx.coroutines.delay

private const val MAX_ACTIONS = 3

/** The color the island brings, if any. */
private val IslandContent.ownColor: Color? get() = color?.let { safeParseColorFallback(it, Color.Black) }?.takeIf { it != Color.Black }

@Composable
internal fun CapsuleIsland.accent(style: CapsuleStyle): Color? {
    val own = style.notices.accent(app?.packageName, content.ownColor, app?.color)
    return if (app?.packageName in style.notices.appColors) own else style.accentOr(own)
}

internal fun CapsuleIsland.showsPhoto(notices: NoticeStyle): Boolean = !isShort && notices.closedShows == NoticeStyle.Shows.PHOTO && app?.icon != null

internal fun CapsuleIsland.showsEvent(style: CapsuleStyle): Boolean = event != null && (style.eventIcons || isShort)

/** The color of an app goes before the one of the kind of notice. */
internal fun CapsuleIsland.shownTint(notices: NoticeStyle): CapsuleTint? = tint.takeIf { app?.packageName !in notices.appColors }

/** Readable on the capsule. */
@Composable
private fun CapsuleIsland.readableAccent(): Color = LocalInk.current.accent(accent(LocalCapsuleStyle.current) ?: Color(0xFF0A84FF))

private fun titleStyle(notices: NoticeStyle) = TextStyle(fontSize = 16.sp * notices.openText / 100, fontWeight = FontWeight.SemiBold)
private fun detailStyle(notices: NoticeStyle) = TextStyle(fontSize = 14.sp * notices.openText / 100)
private val CLOCK = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
private val HEADER = TextStyle(fontSize = 12.sp)
private val CARD_GAP = 14.dp
private val CARD_SIDE = 20.dp
private val CARD_TOP = 26.dp
private val CARD_BOTTOM = 14.dp

internal fun IslandContent.cardTitle() = title ?: leftText ?: rightText

/** Measures the texts, so a long message gets its lines and a short one leaves no hole. */
@Composable
internal fun islandCardHeight(island: CapsuleIsland, notices: NoticeStyle, width: Dp): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val base = LocalTextStyle.current
    val content = island.content
    val body = remember(content, notices, width, density, base) {
        with(density) {
            fun height(text: String?, style: TextStyle, lines: Int, room: Int) = if (text == null) 0
                else measurer.measure(text, base.merge(style), TextOverflow.Ellipsis, maxLines = lines, constraints = Constraints(maxWidth = room)).size.height
            val picture = 52.dp * notices.openIcon / 100
            val clock = if (content.clock == null) 0.dp else measurer.measure("00:00:00", base.merge(CLOCK)).size.width.toDp() + CARD_GAP
            val room = (width - CARD_SIDE * 2 - picture - CARD_GAP - clock).roundToPx().coerceAtLeast(0)
            val title = content.cardTitle()
            val texts = height(title, titleStyle(notices), 1, room) +
                height(content.detail?.takeIf { it != title }, detailStyle(notices), notices.lines, room) +
                (if (notices.header && island.app != null) height(island.app.label, HEADER, 1, room) else 0)
            // One pixel short, from rounding, and the last line is not drawn.
            maxOf(picture, texts.toDp() + 2.dp)
        }
    }
    if (island.event == CapsuleEvent.HOTSPOT) return HOTSPOT_CARD_HEIGHT
    return cardHeight(body, content.progress != null && island.event != CapsuleEvent.CHARGING, island.actions.isNotEmpty())
}

internal fun cardHeight(body: Dp, hasProgress: Boolean, hasActions: Boolean): Dp =
    maxOf(112.dp, CARD_TOP + body + CARD_BOTTOM) + (if (hasProgress) 20.dp else 0.dp) + (if (hasActions) 56.dp else 0.dp)

/** By itself: the icon at the left of the camera, and at the right whatever says the most. */
@Composable
internal fun IslandRest(island: CapsuleIsland, height: Dp) {
    val content = island.content
    val style = LocalCapsuleStyle.current
    val accent = island.readableAccent()
    val rest = RestContent(
        island.sideScope, island.app?.packageName, island.app, island.pictures[content.cardPic ?: content.leftPic ?: content.smallPic],
        text = content.detail ?: content.rightText ?: content.leftText, title = content.cardTitle(), clock = content.clock, progress = content.progress, accent = accent
    ) { isLeft, side ->
        if (island.event == CapsuleEvent.CHARGING) ChargingSide(island, isLeft, side, height)
        else if (island.event == CapsuleEvent.HOTSPOT) HotspotSide(island, isLeft, side, height)
        else if (island.showsEvent(style)) EventSide(island, isLeft, side, height) else NoticeSide(island, isLeft, side, height)
    }
    Sides(rest, height)
}

@Composable
private fun RowScope.NoticeSide(island: CapsuleIsland, isLeft: Boolean, side: SideStyle, height: Dp) {
    val content = island.content
    val notices = LocalCapsuleStyle.current.notices
    val size = with(LocalDensity.current) { (height * 0.38f * notices.closedText / 100 * side.textSize / 100).toSp() }
    val picture = height * 0.62f * notices.closedIcon / 100 * side.iconSize / 100
    val shape = notices.icon.toShape(6.dp)
    val color = side.color?.let { LocalInk.current.accent(safeParseColorFallback(it, Color.White)) } ?: LocalInk.current.main
    val isPhoto = island.showsPhoto(notices)
    val clock = clockText(content.clock)
    val hasText = island.isShort || notices.closedShows != NoticeStyle.Shows.ICON && !isPhoto
    val right = clock ?: content.rightText ?: content.leftText
    if (isLeft) {
        if (isPhoto) Picture(island.app?.icon, picture, shape)
        else if (notices.closedShows != NoticeStyle.Shows.TEXT || island.isShort) Picture(island.pictures[content.leftPic ?: content.smallPic], picture, shape)
        content.leftText?.takeIf { hasText && it != right }?.let { RestText(it, size, TextAlign.Start, scrolls = notices.scrolls, color = color) }
        return
    }
    // The clock and the progress are the point of their notices, so they always stay.
    right?.takeIf { hasText || clock != null }?.let { RestText(it, size, TextAlign.End, Modifier.weight(1f, fill = false), notices.scrolls && clock == null, color) }
    // Apart from the name, so a long one is cut and this is not.
    content.count?.takeIf { hasText }?.let { RestText(it, size, TextAlign.End, color = color) }
    content.mark?.let(CapsuleIcon.byName::get)?.let {
        Icon(it.vector, it.label(LocalConfiguration.current.locales[0].language), Modifier.size(height * 0.4f), tint = color)
    }
    // The short text already is the percentage, and both do not fit.
    if (island.isShort && content.progress != null) return
    if (content.progress != null && clock == null) Ring(content.progress, island.readableAccent(), height * 0.5f * side.iconSize / 100)
    else if (isPhoto && clock == null) Picture(island.pictures[content.cardPic ?: content.leftPic ?: content.smallPic], picture, shape)
    else if (right == null) Picture(island.pictures[content.rightPic], picture, shape)
}

@Composable
internal fun RestText(
    text: String, size: TextUnit, align: TextAlign, modifier: Modifier = Modifier, scrolls: Boolean = false, color: Color = LocalInk.current.main
) = Text(
    // Once: a text that never stops would keep the screen redrawing.
    text, if (scrolls) modifier.basicMarquee(iterations = 1) else modifier, color = color, fontSize = size, fontWeight = FontWeight.SemiBold,
    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = align
)

@Composable
internal fun IslandBubble(island: CapsuleIsland, height: Dp) {
    island.content.progress?.let { Ring(it, island.readableAccent(), height * 0.86f) }
    Picture(island.pictures[island.content.smallPic], height * 0.56f, CircleShape)
}

/** What changed at the left of the camera, and how it is now at the right. */
@Composable
private fun EventSide(island: CapsuleIsland, isLeft: Boolean, side: SideStyle, height: Dp) {
    val content = island.content
    val big = height * side.iconSize / 100
    if (isLeft) return Picture(island.pictures[content.leftPic ?: content.smallPic], big * 0.56f, RectangleShape)
    val accent = side.color?.let { LocalInk.current.accent(safeParseColorFallback(it, Color.White)) } ?: island.readableAccent()
    when {
        content.progress != null -> Ring(content.progress, accent, big * 0.5f)
        else -> Icon(
            if (island.event == CapsuleEvent.ON) Icons.Filled.CheckCircle else Icons.Filled.Cancel,
            contentDescription = null, Modifier.size(big * 0.56f), tint = accent
        )
    }
}

/** What it is at the left of the camera, and how far it is at the right. */
@Composable
private fun RowScope.ChargingSide(island: CapsuleIsland, isLeft: Boolean, side: SideStyle, height: Dp) {
    val color = side.color?.let { LocalInk.current.accent(safeParseColorFallback(it, Color.White)) }
    if (!isLeft) return Ring(island.content.progress ?: 0, color ?: island.readableAccent(), height * 0.5f * side.iconSize / 100)
    val size = with(LocalDensity.current) { (height * 0.38f * side.textSize / 100).toSp() }
    Picture(island.pictures[island.content.smallPic], height * 0.42f * side.iconSize / 100, RectangleShape)
    if (island.isShort) return
    // Next to the camera there is little room, and a smaller word is better than half of it.
    BasicText(
        island.content.cardTitle().orEmpty(), Modifier.weight(1f), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        style = LocalTextStyle.current.merge(TextStyle(color = color ?: LocalInk.current.main, fontWeight = FontWeight.SemiBold)),
        autoSize = TextAutoSize.StepBased(minFontSize = size * 0.6f, maxFontSize = size)
    )
}

@Composable
internal fun IslandCard(island: CapsuleIsland, modifier: Modifier, onCollapse: () -> Unit, onOpened: () -> Unit) {
    val context = LocalContext.current
    val content = island.content
    val clock = clockText(content.clock)
    val style = LocalCapsuleStyle.current
    val notices = style.notices
    val accent = island.readableAccent()
    val frame = modifier
        .fillMaxWidth()
        .fillMaxHeight()
        .clickable(enabled = island.notification.contentIntent != null) {
            onCollapse()
            openIsland(context, island, onOpened)
        }
        .padding(start = CARD_SIDE, end = CARD_SIDE, top = CARD_TOP, bottom = CARD_BOTTOM)
    if (island.event == CapsuleEvent.HOTSPOT) return HotspotCard(
        island, frame,
        onHide = {
            onCollapse()
            HotspotIsland.dismiss()
        },
        onTurnOff = {
            onCollapse()
            openIsland(context, island, onOpened)
            HotspotIsland.dismiss()
        }
    )
    Column(frame, verticalArrangement = Arrangement.SpaceBetween) {
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(CARD_GAP), verticalAlignment = Alignment.CenterVertically
        ) {
            val picture = 52.dp * notices.openIcon / 100
            if (island.event == CapsuleEvent.CHARGING) Box(contentAlignment = Alignment.Center) {
                Ring(content.progress ?: 0, accent, picture, thickness = 5.dp)
                Text("${content.progress ?: 0}%", color = LocalInk.current.main, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            } else Box {
                Picture(island.pictures[content.cardPic ?: content.leftPic ?: content.smallPic], picture, notices.icon.toShape(14.dp))
                island.app?.icon?.takeIf { notices.badge }?.let {
                    val image = remember(it) { it.asImageBitmap() }
                    Image(image, contentDescription = null, Modifier.align(Alignment.BottomEnd).offset(5.dp, 5.dp).size(22.dp).clip(CircleShape))
                }
            }
            Column(Modifier.weight(1f)) {
                val title = content.cardTitle()
                island.app?.takeIf { notices.header }?.let {
                    val time = remember(island.since) { DateFormat.getTimeFormat(context).format(island.notification.`when`) }
                    Text("${it.label} · $time", color = LocalInk.current.soft, style = LocalTextStyle.current.merge(HEADER), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                title?.let { Text(it, color = if (notices.colorTitle) accent else LocalInk.current.main, style = LocalTextStyle.current.merge(titleStyle(notices)), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                content.detail?.takeIf { it != title }?.let {
                    Text(it, color = LocalInk.current.soft, style = LocalTextStyle.current.merge(detailStyle(notices)), maxLines = notices.lines, overflow = TextOverflow.Ellipsis)
                }
            }
            clock?.let { Text(it, color = LocalInk.current.main, style = LocalTextStyle.current.merge(CLOCK), maxLines = 1) }
        }
        content.progress?.takeIf { island.event != CapsuleEvent.CHARGING }?.let { progress ->
            val shown by animateFloatAsState(progress / 100f, label = "progress")
            ProgressLine(shown, accent, isMoving = true, Modifier.fillMaxWidth().padding(top = 8.dp), thickness = 8.dp)
        }
        if (island.actions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                island.actions.take(MAX_ACTIONS).forEachIndexed { index, action ->
                    val presses = remember { MutableInteractionSource() }
                    // The icons of a call bring their own colors.
                    val isMain = index == 0 && action.icon == null
                    val fill = accent.takeIf { action.icon == null && (notices.buttons == NoticeStyle.Buttons.ALL || isMain && notices.buttons == NoticeStyle.Buttons.FILLED) }
                    val isOutline = notices.buttons == NoticeStyle.Buttons.OUTLINE && action.icon == null
                    val look = if (isOutline) Modifier.border(1.5.dp, if (isMain) accent else LocalInk.current.soft, CircleShape)
                        else Modifier.background(fill ?: LocalInk.current.tile)
                    val isCompact = notices.compactButtons
                    Box(
                        // A small button still takes touches on its whole height.
                        (if (isCompact) Modifier else Modifier.weight(1f))
                            .clickable(presses, indication = null, role = Role.Button) {
                                onCollapse()
                                send(context, action.action.actionIntent)
                            }
                            .padding(vertical = if (isCompact) 5.dp else 0.dp)
                            .shrinkWhenPressed(presses)
                            .height(if (isCompact) 38.dp else 48.dp)
                            .then(if (isCompact) Modifier else Modifier.fillMaxWidth())
                            .clip(CircleShape)
                            .then(look)
                            .indication(presses, LocalIndication.current)
                            .padding(horizontal = if (isCompact) 14.dp else 10.dp),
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
internal fun Picture(bitmap: Bitmap?, size: Dp, shape: Shape) {
    if (bitmap == null) return
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Image(image, contentDescription = null, Modifier.size(size).clip(shape), contentScale = ContentScale.Fit)
}

/** Wakes up once per second, only while there is a clock. */
@Composable
internal fun clockText(clock: IslandClock?): String? {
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
    val isOpen = send(context, island.notification.contentIntent) ||
        context.openSource(island.notification.extras.getString(CapsuleIslands.EXTRA_SOURCE_KEY))
    if (isOpen && closes) onClose()
}

/** @return false when the app behind it is gone. */
internal fun send(context: Context, intent: PendingIntent?): Boolean = runCatching {
    // Android blocks activities opened from a window over other apps unless the sender allows it.
    val options = ActivityOptions.makeBasic()
        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
    checkNotNull(intent).send(context, 0, null, null, null, null, options.toBundle())
}.onFailure { Log.w("IslandCapsule", "Could not open: ${it.javaClass.simpleName}") }.isSuccess
