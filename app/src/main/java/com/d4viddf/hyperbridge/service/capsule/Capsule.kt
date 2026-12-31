package com.d4viddf.hyperbridge.service.capsule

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.delay

private val BUBBLE_GAP = 6.dp
/** Room for the bounce of the opening animation. */
private val CARD_MARGIN = 14.dp
private val MUSIC_CARD_HEIGHT = 172.dp
private val SEEK_HEIGHT = 48.dp
private val CARD_CORNER = 36.dp
private const val SPIN_MS = 8_000
private const val COLLAPSE_MS = 450L
/** An island older than this was there before the capsule, so its card does not open. */
private const val NEW_ISLAND_MS = 1_500L

internal val CapsuleIsland.isWide: Boolean
    get() = content.clock == null && listOfNotNull(content.leftText, content.rightText).any { it.length > 4 || content.progress != null }

@Composable
internal fun Capsule(
    nowPlaying: NowPlayingSource,
    style: CapsuleStyle,
    barHeightPx: Int,
    slotsOf: (NowPlaying?, List<CapsuleIsland>, Boolean) -> List<CapsulePolicy.Slot>,
    isExpanded: Boolean,
    onCollapse: () -> Unit,
    /** The height the window needs, in pixels. Only a card takes touches. */
    onResize: (height: Int, touchable: Boolean) -> Unit,
    onAnnounce: () -> Boolean,
    onAnnounceEnd: () -> Unit,
    onDismiss: (id: Int, delete: Boolean) -> Unit
) {
    val music by nowPlaying.current.collectAsState()
    val weather by WeatherSource.latest.collectAsState()
    val state by CapsuleIslands.state.collectAsState()

    val slots = slotsOf(music, state.islands, weather != null)
    val front = slots.firstOrNull()
    val bubble = CapsulePolicy.bubble(slots)
    fun island(slot: CapsulePolicy.Slot?) = slot?.takeIf { it.kind == CapsulePolicy.Kind.ISLAND }
        ?.let { state.islands.firstOrNull { island -> island.id == it.id } }
    val frontIsland = island(front)

    var lastFront by remember { mutableStateOf(front) }
    LaunchedEffect(front, frontIsland?.since) {
        if (front != lastFront) {
            lastFront = front
            onCollapse()
        }
        val isNew = frontIsland != null && SystemClock.elapsedRealtime() - frontIsland.since < NEW_ISLAND_MS
        if (isNew && frontIsland.content.opensFor > 0 && onAnnounce()) {
            delay(frontIsland.content.opensFor * 1000L)
            onAnnounceEnd()
        }
    }

    val density = LocalDensity.current
    val barHeight = with(density) { barHeightPx.toDp() }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val restHeight = style.restHeight(barHeight.value).dp
    val top = style.restTop(barHeight.value).dp + style.offsetY.dp
    val open = isExpanded && (front?.kind == CapsulePolicy.Kind.MUSIC || frontIsland != null)
    val cardHeight = frontIsland?.let(::islandCardHeight) ?: musicCardHeight(music)
    LaunchedEffect(open, cardHeight, top, restHeight) {
        if (open) {
            onResize(with(density) { (top + cardHeight + CARD_MARGIN).roundToPx() }, true)
        } else {
            // The window shrinks only after the card is gone, or the animation would be cut.
            delay(COLLAPSE_MS * 100 / style.speed)
            onResize(with(density) { maxOf(barHeight, top + restHeight + 1.dp).roundToPx() }, false)
        }
    }

    val shape = spring<Dp>(dampingRatio = 0.78f, stiffness = 420f * style.speed * style.speed / 10_000)
    val fade = 100f / style.speed
    val restWidth = screenWidth * style.restWidth(frontIsland?.isWide == true)
    val width by animateDpAsState(if (open) screenWidth - 24.dp else restWidth, shape, label = "width")
    val height by animateDpAsState(if (open) cardHeight else restHeight, shape, label = "height")
    val corner by animateDpAsState((if (open) CARD_CORNER else restHeight / 2) * (style.corners / 100f), shape, label = "corner")
    val offsetX by animateDpAsState(if (open) 0.dp else style.offsetX.dp, shape, label = "offset")
    val isMusic = front?.kind == CapsulePolicy.Kind.MUSIC
    val tint = when (front?.kind) {
        CapsulePolicy.Kind.MUSIC -> CapsuleTint.MUSIC
        CapsulePolicy.Kind.WEATHER -> CapsuleTint.WEATHER
        else -> frontIsland?.tint
    }
    val color by animateColorAsState(capsuleColor(style, tint, music?.cover?.takeIf { isMusic }), label = "color")
    val accent = if (isMusic) music?.accent else frontIsland?.content?.ownColor
    val glow by animateColorAsState(if (open) capsuleGlow(style, tint, accent) else Color.Transparent, label = "glow")
    val bubbleOut by animateFloatAsState(
        if (bubble != null && !open) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 300f * style.speed * style.speed / 10_000), label = "bubble"
    )
    /** Still drawn while it goes back into the capsule. */
    var lastBubble by remember { mutableStateOf(bubble) }
    if (bubble != null) lastBubble = bubble

    CompositionLocalProvider(LocalCapsuleStyle provides style) {
        Box(Modifier.fillMaxSize().padding(top = top), contentAlignment = Alignment.TopCenter) {
            // First, so it comes out from behind the capsule.
            lastBubble?.takeIf { bubbleOut > 0.01f }?.let { bubble ->
                val bubbleMusic = music?.takeIf { bubble.kind == CapsulePolicy.Kind.MUSIC }
                val bubbleTint = if (bubbleMusic != null) CapsuleTint.MUSIC else island(bubble)?.tint
                CapsuleSurface(
                    capsuleColor(style, bubbleTint, bubbleMusic?.cover),
                    Modifier
                        .offset(x = offsetX + lerp((width - restHeight) / 2, (width + restHeight) / 2 + BUBBLE_GAP, bubbleOut))
                        .size(restHeight),
                    // The same corners as the capsule: a circle next to a square would look like a mistake.
                    corner = restHeight / 2 * (style.corners / 100f)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        island(bubble)?.let { IslandBubble(it, restHeight) }
                            ?: bubbleMusic?.let { Cover(it.cover, restHeight * 0.66f, corner = restHeight) }
                    }
                }
            }
            CapsuleSurface(color, Modifier.offset(x = offsetX).size(width, height), corner, glow) {
                AnimatedContent(
                    targetState = front to open,
                    transitionSpec = {
                        val enter = tween<Float>((180 * fade).toInt(), delayMillis = (60 * fade).toInt())
                        val exit = tween<Float>((90 * fade).toInt())
                        fadeIn(enter) + scaleIn(enter, initialScale = 0.85f) togetherWith fadeOut(exit) + scaleOut(exit, targetScale = 0.9f)
                    },
                    label = "content"
                ) { (slot, isCard) ->
                    when (slot?.kind) {
                        null -> Unit
                        CapsulePolicy.Kind.WEATHER -> weather?.let { WeatherRest(it, restHeight) }
                        CapsulePolicy.Kind.MUSIC -> music?.let {
                            if (isCard) MusicCard(it, Modifier.cardSwipes(onUp = onCollapse, onSide = onCollapse)) else MusicRest(it.cover, it.isPlaying, restHeight, it.accent)
                        }
                        CapsulePolicy.Kind.ISLAND -> island(slot)?.let {
                            if (isCard) {
                                val swipes = Modifier.cardSwipes(onUp = onCollapse, onSide = { onDismiss(slot.id, true) })
                                IslandCard(it, swipes, onCollapse, onOpened = { onDismiss(slot.id, false) })
                            } else IslandRest(it, restHeight)
                        }
                    }
                }
            }
        }
    }
}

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

/** Up closes the card. To a side, the same as on the capsule. */
@Composable
private fun Modifier.cardSwipes(onUp: () -> Unit, onSide: () -> Unit): Modifier {
    val currentUp by rememberUpdatedState(onUp)
    val currentSide by rememberUpdatedState(onSide)
    return pointerInput(Unit) {
        var moved = Offset.Zero
        detectDragGestures(
            onDragStart = { moved = Offset.Zero },
            onDragEnd = {
                when (IslandGestureClassifier.classify(moved.x, moved.y, viewConfiguration.touchSlop)) {
                    IslandGesture.SWIPE_UP -> currentUp()
                    IslandGesture.SWIPE_LEFT, IslandGesture.SWIPE_RIGHT -> currentSide()
                    IslandGesture.TAP, IslandGesture.SWIPE_DOWN -> Unit
                }
            }
        ) { _, amount -> moved += amount }
    }
}

/** The camera is in the middle, so the content stays at both ends. */
@Composable
internal fun Rest(height: Dp, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(height).padding(horizontal = height * 0.22f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}

@Composable
internal fun WeatherRest(weather: Weather, height: Dp) = Rest(height) {
    val size = with(LocalDensity.current) { (height * 0.46f).toSp() }
    Text(weather.emoji, fontSize = size)
    Text("${weather.temperature}°", color = LocalInk.current.main, fontSize = size, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun MusicRest(cover: Bitmap?, isPlaying: Boolean, height: Dp, accent: Color? = null) = Rest(height) {
    Cover(cover, height * 0.66f, corner = 7.dp)
    Bars(isPlaying, Modifier.width(height * 0.5f).height(height * 0.42f), accent)
}

@Composable
internal fun Cover(cover: Bitmap?, size: Dp, corner: Dp, isSpinning: Boolean = false) {
    val style = LocalCapsuleStyle.current
    val shape = when (style.cover) {
        CapsuleStyle.CoverShape.ROUNDED -> RoundedCornerShape(corner)
        CapsuleStyle.CoverShape.SQUARE -> RectangleShape
        CapsuleStyle.CoverShape.CIRCLE -> CircleShape
    }
    val angle = remember { Animatable(0f) }
    val spins = isSpinning && style.spins && style.cover == CapsuleStyle.CoverShape.CIRCLE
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

/** Redrawn a few times per second: a smooth wave would keep the screen at 120 Hz while music plays. */
@Composable
internal fun Bars(isPlaying: Boolean, modifier: Modifier, accent: Color? = null) {
    val color = LocalInk.current.accent(accent)
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(BAR_STEP_MS)
            step++
        }
    }
    Box(modifier.drawBehind {
        val barWidth = size.width / (BAR_LEVELS.size * 2 - 1)
        BAR_LEVELS.forEachIndexed { index, levels ->
            val level = if (isPlaying) levels[step % levels.size] else 0.2f
            val barHeight = size.height * level
            drawRoundRect(
                color,
                topLeft = Offset(index * 2 * barWidth, (size.height - barHeight) / 2),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2)
            )
        }
    })
}

private const val BAR_STEP_MS = 300L
private val BAR_LEVELS = listOf(
    floatArrayOf(0.4f, 0.8f, 0.5f, 0.9f, 0.6f),
    floatArrayOf(0.9f, 0.5f, 1.0f, 0.6f),
    floatArrayOf(0.6f, 1.0f, 0.7f, 0.4f, 0.8f, 0.5f),
    floatArrayOf(0.5f, 0.7f, 0.3f)
)

private fun musicCardHeight(music: NowPlaying?): Dp = MUSIC_CARD_HEIGHT + if (music != null && music.duration > 0) SEEK_HEIGHT else 0.dp

@Composable
private fun MusicCard(music: NowPlaying, modifier: Modifier) {
    val context = LocalContext.current
    val packageName = music.controller.packageName
    val appIcon = remember(packageName) {
        runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(APP_ICON_PX, APP_ICON_PX).asImageBitmap() }.getOrNull()
    }
    Column(
        modifier
            .fillMaxWidth()
            .height(musicCardHeight(music))
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box {
                // Only here: at rest it would keep the screen redrawing for as long as the music plays.
                Cover(music.cover, 64.dp, corner = 14.dp, isSpinning = music.isPlaying)
                appIcon?.let {
                    Image(it, contentDescription = null, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp).size(24.dp).clip(CircleShape))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(music.title, color = LocalInk.current.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                music.artist?.let { Text(it, color = LocalInk.current.soft, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Bars(music.isPlaying, Modifier.width(22.dp).height(20.dp), music.accent)
        }
        if (music.duration > 0) SeekBar(music)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            val controls = music.controller.transportControls
            val accent = LocalInk.current.accent(music.accent)
            CardButton(Icons.Filled.SkipPrevious, R.string.panel_music_previous) { controls.skipToPrevious() }
            if (music.isPlaying) {
                CardButton(Icons.Filled.Pause, R.string.panel_music_pause, accent) { controls.pause() }
            } else {
                CardButton(Icons.Filled.PlayArrow, R.string.panel_music_play, accent) { controls.play() }
            }
            CardButton(Icons.Filled.SkipNext, R.string.panel_music_next) { controls.skipToNext() }
        }
    }
}

/** Moves once per second, and only while the card is open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekBar(music: NowPlaying) {
    val ink = LocalInk.current
    val accent = ink.accent(music.accent)
    val label = stringResource(R.string.capsule_seek)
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
    val shown = slider.value.toLong()
    val colors = SliderDefaults.colors(
        thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = ink.tile,
        disabledThumbColor = accent, disabledActiveTrackColor = accent, disabledInactiveTrackColor = ink.tile
    )
    Row(Modifier.height(SEEK_HEIGHT), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(clockTime(shown / 1000), color = ink.soft, fontSize = 12.sp, maxLines = 1)
        Slider(
            state = slider,
            onValueChange = { slider.value = it },
            onValueChangeFinished = {
                music.controller.transportControls.seekTo(slider.value.toLong())
                seeks++
            },
            enabled = canSeek,
            colors = colors,
            thumb = { Box(Modifier.size(14.dp).background(accent, CircleShape)) },
            track = {
                SliderDefaults.Track(
                    it, Modifier.height(6.dp), enabled = canSeek, colors = colors,
                    drawStopIndicator = {}, drawTick = { _, _ -> }, thumbTrackGapSize = 0.dp
                )
            },
            modifier = Modifier.weight(1f).semantics { contentDescription = label }
        )
        Text("-" + clockTime(music.duration / 1000 - shown / 1000), color = ink.soft, fontSize = 12.sp, maxLines = 1)
    }
}

/** [fill] makes it the main one of the card. */
@Composable
private fun CardButton(icon: ImageVector, label: Int, fill: Color? = null, onClick: () -> Unit) {
    val presses = remember { MutableInteractionSource() }
    val background = if (fill != null) Modifier.background(fill, CircleShape) else Modifier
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
