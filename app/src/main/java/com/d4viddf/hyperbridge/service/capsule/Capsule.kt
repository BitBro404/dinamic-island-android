package com.d4viddf.hyperbridge.service.capsule

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.awaitClose
import android.content.IntentFilter
import android.content.Intent
import android.content.Context
import android.content.BroadcastReceiver
import android.animation.ValueAnimator
import android.os.PowerManager
import android.graphics.Bitmap
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.gesture.IslandGesture
import com.d4viddf.hyperbridge.service.gesture.IslandGestureClassifier
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

internal val BUBBLE_GAP = 6.dp
/** Room for the bounce of the opening animation. */
private val CARD_MARGIN = 14.dp
internal val MUSIC_CARD_HEIGHT = 220.dp
internal val SEEK_HEIGHT = 48.dp
private val CARD_CORNER = 36.dp
private val OWN_CARD_HEIGHT = 200.dp
private const val SPIN_MS = 8_000
private const val COLLAPSE_MS = 450L
private val HALO_RADIUS = 10.dp
private const val HALO_IN_MS = 300
private const val HALO_STAYS_MS = 1_200
private const val HALO_OUT_MS = 900
/** An island older than this was there before the capsule, so its card does not open. */
private const val NEW_ISLAND_MS = 1_500L

internal fun CapsuleIsland.isWide(style: CapsuleStyle): Boolean {
    val auto = !isShort && (event == CapsuleEvent.CHARGING || event == CapsuleEvent.HOTSPOT || content.clock == null && !showsEvent(style) && style.notices.closedShows != NoticeStyle.Shows.ICON && !showsPhoto(style.notices) &&
        listOfNotNull(content.leftText, content.rightText).any { it.length > SidesStyle.SHORT_TEXT || content.progress != null })
    return style.sidesOf(sideScope, app?.packageName).isWide(auto) {
        when (it) {
            SideStyle.Shows.TEXT -> content.detail ?: content.rightText ?: content.leftText
            SideStyle.Shows.TITLE -> content.cardTitle()
            SideStyle.Shows.APP_NAME -> app?.label
            else -> null
        }
    }
}

/** As the closed capsule shows it at [now]. */
internal fun CapsuleIsland.atRest(style: CapsuleStyle, all: List<CapsuleIsland>, now: Long = SystemClock.elapsedRealtime()): CapsuleIsland =
    if (style.contracts && CapsulePolicy.isShort(level, changedAt, now)) short(all) else this

/** Wakes up once, when its moment ends. */
@Composable
private fun CapsuleIsland.resting(style: CapsuleStyle, all: List<CapsuleIsland>): CapsuleIsland {
    var now by remember(id, changedAt) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(id, changedAt) {
        delay(changedAt + CapsulePolicy.ARRIVAL_MS - SystemClock.elapsedRealtime())
        now = SystemClock.elapsedRealtime()
    }
    return remember(this, style.contracts, all, now) { atRest(style, all, now) }
}

internal fun NowPlaying.isWide(style: CapsuleStyle): Boolean = style.sidesOf(SideScope.MUSIC, controller.packageName).isWide(auto = false) {
    when (it) {
        SideStyle.Shows.TEXT -> artist
        SideStyle.Shows.TITLE -> title
        // Not its label, but long enough for the same.
        SideStyle.Shows.APP_NAME -> controller.packageName
        else -> null
    }
}

/** What the weather is called takes room; the degrees do not. */
internal fun isWeatherWide(style: CapsuleStyle): Boolean =
    style.sidesOf(SideScope.WEATHER, null).isWide(auto = false) { if (it == SideStyle.Shows.TITLE) "condition" else null }

@Composable
internal fun Capsule(
    nowPlaying: NowPlayingSource,
    style: CapsuleStyle,
    /** The ones of the user, and the one that is open. */
    cards: List<OwnCard>,
    ownCard: Int?,
    onOwnCard: (Int) -> Unit,
    barHeightPx: Int,
    slotsOf: (NowPlaying?, List<CapsuleIsland>, Boolean) -> List<CapsulePolicy.Slot>,
    /** 1 or -1 when the user just swiped to that one, 0 when it got to the front by itself. */
    swipeOf: (CapsulePolicy.Slot?) -> Int,
    isExpanded: Boolean,
    onCollapse: () -> Unit,
    /** The height the window needs, in pixels. Only a card takes touches. */
    onResize: (height: Int, touchable: Boolean) -> Unit,
    onAnnounce: () -> Boolean,
    onAnnounceEnd: () -> Unit,
    onDismiss: (id: Int, delete: Boolean) -> Unit,
    /** What arrived last has had its moment in front. */
    onSettled: () -> Unit
) {
    val music by nowPlaying.current.collectAsState()
    val weather by WeatherSource.latest.collectAsState()
    val state by CapsuleIslands.state.collectAsState()

    val newest = state.islands.filter { it.level != NoticeLevel.BACKGROUND }.maxOfOrNull { it.since }
    LaunchedEffect(newest, isExpanded) {
        if (newest == null || isExpanded) return@LaunchedEffect
        delay(newest + CapsulePolicy.ARRIVAL_MS - SystemClock.elapsedRealtime())
        onSettled()
    }

    val slots = slotsOf(music, state.islands, weather != null)
    val front = slots.firstOrNull()
    val bubble = CapsulePolicy.bubble(slots)
    fun island(slot: CapsulePolicy.Slot?) = slot?.takeIf { it.kind == CapsulePolicy.Kind.ISLAND }
        ?.let { state.islands.firstOrNull { island -> island.id == it.id } }
    val frontIsland = island(front)

    var lastFront by remember { mutableStateOf(front) }
    LaunchedEffect(front, frontIsland?.since) {
        val isNew = frontIsland != null && SystemClock.elapsedRealtime() - frontIsland.since < NEW_ISLAND_MS
        if (front != lastFront) {
            lastFront = front
            // A card of the user has nothing to do with what is behind it, so only a new notice takes its place.
            if (ownCard == null || isNew) onCollapse()
        }
        val seconds = style.notices.openSeconds(frontIsland?.content?.opensFor ?: 0, isCall = frontIsland?.tint == CapsuleTint.CALL)
        if (isNew && seconds > 0 && onAnnounce()) {
            delay(seconds * 1000L)
            onAnnounceEnd()
        }
    }

    val density = LocalDensity.current
    val barHeight = with(density) { barHeightPx.toDp() }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val restHeight = style.restHeight(barHeight.value).dp
    val restTop = style.top(barHeight.value).dp
    val openTop = style.openTop(barHeight.value).dp
    val cardWidth = style.openWidth(screenWidth.value).dp
    val own = ownCard?.let(cards::getOrNull)
    /** Known once its pieces are drawn. */
    var ownHeight by remember { mutableStateOf(OWN_CARD_HEIGHT) }
    val open = isExpanded && (own != null || front?.kind == CapsulePolicy.Kind.MUSIC || frontIsland != null)
    val cardHeight = if (own != null) ownHeight else frontIsland?.let { islandCardHeight(it, style.notices, cardWidth) } ?: musicCardHeight(music)
    val haloRoom = if (style.halo == CapsuleStyle.Halo.OFF) 1.dp else HALO_RADIUS
    LaunchedEffect(open, cardHeight, openTop, restTop, restHeight, haloRoom) {
        if (open) {
            onResize(with(density) { (openTop + cardHeight + CARD_MARGIN).roundToPx() }, true)
        } else {
            // The window shrinks only after the card is gone, or the animation would be cut.
            delay(COLLAPSE_MS * 100 / style.speed)
            onResize(with(density) { maxOf(barHeight, restTop + restHeight + haloRoom).roundToPx() }, false)
        }
    }

    val shape = spring<Dp>(dampingRatio = 0.78f, stiffness = 420f * style.speed * style.speed / 10_000)
    val fade = 100f / style.speed
    val isWide = when (front?.kind) {
        CapsulePolicy.Kind.MUSIC -> music?.isWide(style) == true
        CapsulePolicy.Kind.WEATHER -> isWeatherWide(style)
        else -> frontIsland?.resting(style, state.islands)?.isWide(style) == true
    }
    val restWidth = screenWidth * style.restWidth(isWide)
    val width by animateDpAsState(if (open) cardWidth else restWidth, shape, label = "width")
    val height by animateDpAsState(if (open) cardHeight else restHeight, shape, label = "height")
    val corner by animateDpAsState((if (open) CARD_CORNER else restHeight / 2) * (style.corners / 100f), shape, label = "corner")
    val offsetX by animateDpAsState((if (open) style.openShift(screenWidth.value) else style.restShift(screenWidth.value, isWide)).dp, shape, label = "offset")
    val offsetY by animateDpAsState(if (open) openTop else restTop, shape, label = "top")
    val isMusic = own == null && front?.kind == CapsulePolicy.Kind.MUSIC
    val tint = when {
        own != null -> null
        isMusic -> CapsuleTint.MUSIC
        front?.kind == CapsulePolicy.Kind.WEATHER -> CapsuleTint.WEATHER
        else -> frontIsland?.shownTint(style.notices)
    }
    val color by animateColorAsState(capsuleColor(style, tint, music?.cover?.takeIf { isMusic }), label = "color")
    val accent = if (own != null) safeParseColorFallback(own.color, Color.White) else if (isMusic) style.accentOr(music?.accent) else frontIsland?.accent(style)
    val glow by animateColorAsState(if (open) capsuleGlow(style, tint, accent, if (isMusic) NoticeStyle().glow else style.notices.glow) else Color.Transparent, label = "glow")
    val bubbleOut by animateFloatAsState(
        if (bubble != null && !open) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 300f * style.speed * style.speed / 10_000), label = "bubble"
    )
    val halo = remember { Animatable(0f) }
    LaunchedEffect(frontIsland?.id, frontIsland?.since, style.halo, style.haloStrength, open) {
        val strength = style.haloStrength / 100f
        when {
            style.halo == CapsuleStyle.Halo.OFF || frontIsland == null || open -> halo.snapTo(0f)
            style.halo == CapsuleStyle.Halo.STEADY -> halo.animateTo(strength, tween(HALO_IN_MS))
            SystemClock.elapsedRealtime() - frontIsland.since < NEW_ISLAND_MS -> {
                halo.animateTo(strength, tween(HALO_IN_MS))
                halo.animateTo(0f, tween(HALO_OUT_MS, delayMillis = HALO_STAYS_MS))
            }
            else -> halo.animateTo(0f)
        }
    }
    val bubbleSide = if (style.isBubbleLeft(screenWidth.value, isWide, (restHeight + BUBBLE_GAP).value)) -1 else 1
    /** Still drawn while it goes back into the capsule. */
    var lastBubble by remember { mutableStateOf(bubble) }
    if (bubble != null) lastBubble = bubble

    CompositionLocalProvider(LocalCapsuleStyle provides style) {
        Box(Modifier.fillMaxSize().offset(y = offsetY), contentAlignment = Alignment.TopCenter) {
            if (halo.value > 0f) {
                val light = LocalInk.current.accent(accent)
                Box(Modifier.offset(x = offsetX).size(width, height).halo(corner, light, halo.value))
            }
            // Before the capsule, so it comes out from behind it.
            lastBubble?.takeIf { bubbleOut > 0.01f }?.let { bubble ->
                val bubbleMusic = music?.takeIf { bubble.kind == CapsulePolicy.Kind.MUSIC }
                val bubbleTint = if (bubbleMusic != null) CapsuleTint.MUSIC else island(bubble)?.shownTint(style.notices)
                CapsuleSurface(
                    capsuleColor(style, bubbleTint, bubbleMusic?.cover),
                    Modifier
                        .offset(x = offsetX + lerp((width - restHeight) / 2, (width + restHeight) / 2 + BUBBLE_GAP, bubbleOut) * bubbleSide)
                        .size(restHeight),
                    // The same corners as the capsule: a circle next to a square would look like a mistake.
                    corner = restHeight / 2 * (style.corners / 100f)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        island(bubble)?.let { IslandBubble(it, restHeight) }
                            ?: bubbleMusic?.let { Cover(it.cover, restHeight * 0.66f, corner = restHeight / 2) }
                    }
                }
            }
            CapsuleSurface(color, Modifier.offset(x = offsetX).size(width, height), corner, glow) {
                AnimatedContent(
                    targetState = Shown(front.takeIf { own == null }, open, ownCard.takeIf { own != null }),
                    transitionSpec = {
                        val enter = tween<Float>((180 * fade).toInt(), delayMillis = (60 * fade).toInt())
                        val exit = tween<Float>((90 * fade).toInt())
                        val side = if (initialState.isCard || targetState.isCard) 0 else swipeOf(targetState.slot)
                        if (side != 0) {
                            val move = tween<IntOffset>((180 * fade).toInt())
                            slideInHorizontally(move) { it / 2 * side } + fadeIn(enter) togetherWith slideOutHorizontally(move) { -it / 2 * side } + fadeOut(exit)
                        } else fadeIn(enter) + scaleIn(enter, initialScale = 0.85f) togetherWith fadeOut(exit) + scaleOut(exit, targetScale = 0.9f)
                    },
                    label = "content"
                ) { (slot, isCard, ownIndex) ->
                    ownIndex?.let(cards::getOrNull)?.let { card ->
                        val swipes = Modifier.cardSwipes(onUp = onCollapse, onSide = { onOwnCard((ownIndex + it).mod(cards.size)) })
                        // At its final width from the start, or the text would jump while the card grows.
                        Box(swipes.fillMaxSize().wrapContentSize(Alignment.TopCenter, unbounded = true)) {
                            OwnCardView(
                                card, ownIndex, cards.size,
                                Modifier.requiredWidth(cardWidth).onSizeChanged { if (ownIndex == ownCard) ownHeight = with(density) { it.height.toDp() } }, onCollapse
                            )
                        }
                        return@AnimatedContent
                    }
                    when (slot?.kind) {
                        // Nothing going on: by itself it stays empty, but the user may want the hour there.
                        null -> Sides(RestContent(null, null, null, null, null, null, accent = null) { _, _ -> }, restHeight)
                        CapsulePolicy.Kind.WEATHER -> weather?.let { WeatherRest(it, restHeight) }
                        CapsulePolicy.Kind.MUSIC -> music?.let {
                            if (isCard) MusicCard(it, Modifier.cardSwipes(onUp = onCollapse, onSide = { onCollapse() })) else {
                                val context = LocalContext.current
                                val app = remember(it.controller.packageName) { CapsuleIslands.app(context, it.controller.packageName) }
                                MusicRest(it.cover, it.isPlaying, restHeight, it.accent, it.title, it.artist, app)
                            }
                        }
                        CapsulePolicy.Kind.ISLAND -> island(slot)?.let {
                            if (isCard) {
                                val swipes = Modifier.cardSwipes(onUp = onCollapse, onSide = { _ -> if (it.stays) onCollapse() else onDismiss(slot.id, true) })
                                IslandCard(it, swipes, onCollapse, onOpened = { onDismiss(slot.id, false) })
                            } else IslandRest(it.resting(style, state.islands), restHeight)
                        }
                    }
                }
            }
        }
    }
}

internal fun Modifier.halo(corner: Dp, color: Color, alpha: Float): Modifier =
    dropShadow(RoundedCornerShape(corner), Shadow(HALO_RADIUS, color, spread = 2.dp, alpha = alpha))

/** The background of the capsule, the card and the bubble. */
@Composable
internal fun CapsuleSurface(color: Color, modifier: Modifier, corner: Dp, glow: Color = Color.Transparent, content: @Composable () -> Unit) {
    val style = LocalCapsuleStyle.current
    val shape = RoundedCornerShape(corner)
    val border = if (style.border == 0) Modifier
        else Modifier.border(style.border.dp, safeParseColorFallback(style.borderColor, Color.White), shape)
    // Dark at the top, where the camera is.
    val light = if (glow == Color.Transparent) Modifier else Modifier.background(Brush.verticalGradient(listOf(Color.Transparent, glow)))
    val brightest = if (glow == Color.Transparent) color else glow.compositeOver(color.copy(alpha = 1f))
    Box(modifier.clip(shape).background(color).then(light).then(border)) {
        CompositionLocalProvider(LocalInk provides Ink.on(brightest), content = content)
    }
}

/** What the capsule draws. [own] is a card of the user, in front of everything. */
private data class Shown(val slot: CapsulePolicy.Slot?, val isCard: Boolean, val own: Int?)

/** Up closes the card. [onSide] gets 1 for the next one, at the right, and -1 for the one before. */
@Composable
private fun Modifier.cardSwipes(onUp: () -> Unit, onSide: (Int) -> Unit): Modifier {
    val currentUp by rememberUpdatedState(onUp)
    val currentSide by rememberUpdatedState(onSide)
    return pointerInput(Unit) {
        var moved = Offset.Zero
        detectDragGestures(
            onDragStart = { moved = Offset.Zero },
            onDragEnd = {
                when (IslandGestureClassifier.classify(moved.x, moved.y, viewConfiguration.touchSlop)) {
                    IslandGesture.SWIPE_UP -> currentUp()
                    IslandGesture.SWIPE_LEFT -> currentSide(1)
                    IslandGesture.SWIPE_RIGHT -> currentSide(-1)
                    IslandGesture.TAP, IslandGesture.SWIPE_DOWN -> Unit
                }
            }
        ) { _, amount -> moved += amount }
    }
}

@Composable
internal fun WeatherRest(weather: Weather, height: Dp) {
    val temperature = "${weather.temperature}°"
    Sides(
        RestContent(SideScope.WEATHER, null, null, null, text = temperature, title = stringResource(weather.kind.labelRes), accent = null) { isLeft, side ->
            val size = with(LocalDensity.current) { (height * 0.46f * (if (isLeft) side.iconSize else side.textSize) / 100).toSp() }
            val color = side.color?.let { LocalInk.current.accent(safeParseColorFallback(it, Color.White)) } ?: LocalInk.current.main
            Text(if (isLeft) weather.emoji else temperature, color = color, fontSize = size, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }, height
    )
}

@Composable
internal fun MusicRest(
    cover: Bitmap?, isPlaying: Boolean, height: Dp, accent: Color? = null, title: String? = null, artist: String? = null, app: CapsuleApp? = null
) {
    val own = LocalCapsuleStyle.current.accentOr(accent)
    Sides(
        RestContent(SideScope.MUSIC, app?.packageName, app, cover, text = artist, title = title, accent = own) { isLeft, side ->
            val scale = side.iconSize / 100f
            if (isLeft) Cover(cover, height * 0.66f * scale, corner = 7.dp)
            else Wave(isPlaying, Modifier.width(height * 1.2f * scale).height(height * 0.6f * scale), side.color?.let { safeParseColorFallback(it, Color.White) } ?: own, waves = 1.6f, stroke = 2.dp, stepMs = SMALL_WAVE_STEP_MS)
        }, height
    )
}

@Composable
internal fun Cover(cover: Bitmap?, size: Dp, corner: Dp, isSpinning: Boolean = false) {
    val style = LocalCapsuleStyle.current
    val shape = style.cover.toShape(corner)
    val angle = remember { Animatable(0f) }
    val spins = isSpinning && style.spins && style.cover.canSpin
    LaunchedEffect(spins) {
        while (spins) angle.animateTo(angle.value + 360f, tween(SPIN_MS, easing = LinearEasing))
    }
    val modifier = Modifier.size(size).graphicsLayer { rotationZ = angle.value }.clip(shape)
    val image = remember(cover) { cover?.asImageBitmap() }
    if (image != null) {
        Image(image, contentDescription = null, modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(LocalInk.current.tile), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = LocalInk.current.soft, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/** As high as the music is loud, and flat when it stops. Every redraw costs the same whatever is drawn, so [stepMs] is what sets the battery it takes. */
@Composable
internal fun Wave(isPlaying: Boolean, modifier: Modifier, accent: Color? = null, waves: Float, stroke: Dp, stepMs: Long = WAVE_STEP_MS) {
    val color = LocalInk.current.accent(accent)
    val context = LocalContext.current
    /** Height and phase together: two states would draw every step twice. */
    var shape by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(isPlaying) {
        // For those who turned animations off in the phone.
        if (!ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        // Off the main thread: both the start and each read wait for the audio service.
        if (isPlaying) withContext(Dispatchers.Default) {
            // With the screen off nothing is measured and nothing wakes up until it is on again.
            drawsWaves(context).collectLatest { draws ->
                if (draws) SoundMeter(context).use { meter ->
                    while (true) {
                        val level = meter.read()
                        // Changed inside a frame, it is drawn in that one. Outside, each step takes two.
                        withFrameNanos { shape = Offset(shape.x + stepMs / 200f, shape.y + (level - shape.y) * (stepMs / 130f).coerceAtMost(0.8f)) }
                        delay(stepMs)
                    }
                }
            }
        }
        while (shape.y > 0.01f) {
            shape = shape.copy(y = shape.y * 0.6f)
            delay(WAVE_STEP_MS)
        }
        shape = shape.copy(y = 0f)
    }
    val path = remember { Path() }
    Box(modifier.drawBehind {
        val (phase, height) = shape
        val line = Stroke(stroke.toPx(), cap = StrokeCap.Round)
        val points = (waves * WAVE_POINTS).toInt()
        val room = size.width - line.width
        WAVE_ALPHAS.forEachIndexed { index, alpha ->
            val tall = height * (size.height - line.width) / 2 * (1f - index * 0.22f)
            path.rewind()
            for (step in 0..points) {
                val at = step / points.toFloat()
                // Still at both ends.
                val y = size.height / 2 + sin(at * waves * 2 * PI.toFloat() + phase * (1f + index * 0.3f) + index) * sin(PI.toFloat() * at) * tall
                if (step == 0) path.moveTo(line.width / 2, y) else path.lineTo(line.width / 2 + at * room, y)
            }
            drawPath(path, color, alpha, line)
        }
    })
}

/** Whether the screen is on and the phone is not saving battery. */
private fun drawsWaves(context: Context): Flow<Boolean> = callbackFlow {
    val power = context.getSystemService(PowerManager::class.java)
    fun tell() = trySend(power.isInteractive && !power.isPowerSaveMode)
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { tell() }
    }
    val changes = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
    }
    context.registerReceiver(receiver, changes, Context.RECEIVER_NOT_EXPORTED)
    tell()
    awaitClose { context.unregisterReceiver(receiver) }
}.distinctUntilChanged()

private const val WAVE_STEP_MS = 66L
/** The one of the capsule is there for the whole song. */
private const val SMALL_WAVE_STEP_MS = 250L
/** For each wave. */
private const val WAVE_POINTS = 14
private val WAVE_ALPHAS = floatArrayOf(1f, 0.5f, 0.25f)
private val WAVE_HEIGHT = 44.dp

private fun musicCardHeight(music: NowPlaying?): Dp = MUSIC_CARD_HEIGHT + if (music != null && music.duration > 0) SEEK_HEIGHT else 0.dp

@Composable
private fun MusicCard(music: NowPlaying, modifier: Modifier) {
    val context = LocalContext.current
    val packageName = music.controller.packageName
    val appIcon = remember(packageName) {
        runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(APP_ICON_PX, APP_ICON_PX) }.getOrNull()
    }
    val controls = music.controller.transportControls
    MusicCardContent(
        music.title, music.artist, music.cover, appIcon, LocalCapsuleStyle.current.accentOr(music.accent), music.isPlaying,
        onPrevious = controls::skipToPrevious, onPlay = { if (music.isPlaying) controls.pause() else controls.play() }, onNext = controls::skipToNext,
        modifier.height(musicCardHeight(music))
    ) { if (music.duration > 0) SeekBar(music) }
}

@Composable
internal fun MusicCardContent(
    title: String, artist: String?, cover: Bitmap?, appIcon: Bitmap?, accent: Color?, isPlaying: Boolean,
    onPrevious: () -> Unit, onPlay: () -> Unit, onNext: () -> Unit, modifier: Modifier, seekBar: @Composable () -> Unit
) {
    Column(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box {
                // Only here: at rest it would keep the screen redrawing for as long as the music plays.
                Cover(cover, 64.dp, corner = 14.dp, isSpinning = isPlaying)
                appIcon?.let {
                    val image = remember(it) { it.asImageBitmap() }
                    Image(image, contentDescription = null, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp).size(24.dp).clip(CircleShape))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = LocalInk.current.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                artist?.let { Text(it, color = LocalInk.current.soft, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Wave(isPlaying, Modifier.fillMaxWidth().height(WAVE_HEIGHT), accent, waves = 3.2f, stroke = 2.5.dp)
        seekBar()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            CardButton(Icons.Filled.SkipPrevious, R.string.panel_music_previous, onClick = onPrevious)
            CardButton(
                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (isPlaying) R.string.panel_music_pause else R.string.panel_music_play,
                LocalInk.current.accent(accent), onPlay
            )
            CardButton(Icons.Filled.SkipNext, R.string.panel_music_next, onClick = onNext)
        }
    }
}

/** Moves once per second, and only while the card is open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(music: NowPlaying) {
    val slider = remember(music.title, music.artist, music.duration) { SliderState(0f, trackRange = 0f..music.duration.toFloat()) }
    var seeks by remember(slider) { mutableIntStateOf(0) }
    var canSeek by remember { mutableStateOf(false) }
    LaunchedEffect(slider, music.isPlaying, seeks) {
        // The player needs a moment to say where it is after a jump.
        if (seeks > 0) delay(SEEK_SETTLES_MS)
        do {
            music.controller.playbackState?.let {
                val position = songPosition(it.position, it.lastPositionUpdateTime, it.playbackSpeed, music.isPlaying, SystemClock.elapsedRealtime(), music.duration)
                if (!slider.isDragging) slider.value = position.toFloat()
                canSeek = it.actions and PlaybackState.ACTION_SEEK_TO != 0L
            }
            delay(1000)
        } while (music.isPlaying)
    }
    SeekLine(slider, music.duration, LocalCapsuleStyle.current.accentOr(music.accent), canSeek, music.isPlaying) {
        music.controller.transportControls.seekTo(slider.value.toLong())
        seeks++
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeekLine(slider: SliderState, duration: Long, wanted: Color?, canSeek: Boolean, isPlaying: Boolean, onSeek: () -> Unit) {
    val ink = LocalInk.current
    val accent = ink.accent(wanted)
    val label = stringResource(R.string.capsule_seek)
    val shown = slider.value.toLong()
    Row(Modifier.height(SEEK_HEIGHT), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(clockTime(shown / 1000), color = ink.soft, fontSize = 12.sp, maxLines = 1)
        Slider(
            state = slider,
            onValueChange = { slider.value = it },
            onValueChangeFinished = onSeek,
            enabled = canSeek,
            thumb = { Box(Modifier.size(14.dp).background(accent, CircleShape)) },
            track = { ProgressLine(it.coercedValueAsFraction, accent, isMoving = isPlaying, Modifier.fillMaxWidth(), thickness = 6.dp) },
            modifier = Modifier.weight(1f).semantics { contentDescription = label }
        )
        Text("-" + clockTime(duration / 1000 - shown / 1000), color = ink.soft, fontSize = 12.sp, maxLines = 1)
    }
}

/** Straight or wavy, as the user chose. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ProgressLine(progress: Float, accent: Color, isMoving: Boolean, modifier: Modifier, thickness: Dp) {
    val track = LocalInk.current.tile
    if (LocalCapsuleStyle.current.wavy) {
        val stroke = with(LocalDensity.current) { Stroke(4.dp.toPx(), cap = StrokeCap.Round) }
        LinearWavyProgressIndicator(
            progress = { progress }, modifier = modifier, color = accent, trackColor = track, stroke = stroke, trackStroke = stroke,
            gapSize = 0.dp, stopSize = 0.dp, amplitude = { if (isMoving) 1f else 0f }, wavelength = 24.dp, waveSpeed = if (isMoving) 12.dp else 0.dp
        )
    } else {
        LinearProgressIndicator(
            progress = { progress }, modifier = modifier.height(thickness), color = accent, trackColor = track, gapSize = 0.dp, drawStopIndicator = {}
        )
    }
}

/** [fill] makes it the main one of the card. */
@Composable
private fun CardButton(icon: ImageVector, label: Int, fill: Color? = null, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val background = if (fill != null) Modifier.background(fill, LocalCapsuleStyle.current.playShape.toShape(16.dp)) else Modifier
    IconButton(onClick, Modifier.shrinkWhenPressed(presses).size(52.dp).then(background), interactionSource = presses) {
        Icon(
            icon, stringResource(label), Modifier.size(if (fill != null) 32.dp else 34.dp),
            tint = if (fill != null) Ink.on(fill).main else LocalInk.current.main
        )
    }
}

@Composable
internal fun Modifier.shrinkWhenPressed(presses: InteractionSource): Modifier {
    val isPressed by presses.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.88f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

private const val APP_ICON_PX = 96
private const val SEEK_SETTLES_MS = 600L
