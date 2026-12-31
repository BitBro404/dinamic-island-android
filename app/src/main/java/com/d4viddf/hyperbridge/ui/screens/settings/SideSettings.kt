package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.capsule.CapsuleIcon
import com.d4viddf.hyperbridge.service.capsule.CapsuleIsland
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.CapsuleSurface
import com.d4viddf.hyperbridge.service.capsule.CapsuleTint
import com.d4viddf.hyperbridge.service.capsule.IslandClock
import com.d4viddf.hyperbridge.service.capsule.IslandRest
import com.d4viddf.hyperbridge.service.capsule.LocalCapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.MusicRest
import com.d4viddf.hyperbridge.service.capsule.SideScope
import com.d4viddf.hyperbridge.service.capsule.SideStyle
import com.d4viddf.hyperbridge.service.capsule.SidesStyle
import com.d4viddf.hyperbridge.service.capsule.WeatherRest
import com.d4viddf.hyperbridge.service.capsule.capsuleColor
import com.d4viddf.hyperbridge.service.capsule.isWeatherWide
import com.d4viddf.hyperbridge.service.capsule.isWide
import com.d4viddf.hyperbridge.service.capsule.shownTint
import com.d4viddf.hyperbridge.service.capsule.sidesOf
import com.d4viddf.hyperbridge.service.capsule.vividColor
import com.d4viddf.hyperbridge.service.capsule.withSide
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherKind
import com.d4viddf.hyperbridge.ui.panel.AppPicker
import com.d4viddf.hyperbridge.ui.screens.theme.content.ColorPickerSetting
import kotlin.math.roundToInt

private fun scopeOf(key: String): SideScope? = SideScope.entries.firstOrNull { it.name == key }

/** What applies to [key] now, its own or from a more general one. An app is shown as if it sent a message. */
private fun CapsuleStyle.shownSides(key: String): SidesStyle = scopeOf(key)?.let { sidesOf(it, null) } ?: sidesOf(SideScope.MESSAGE, key)

/** [key] is what the sides are chosen for: the name of a [SideScope] or a package. */
@Composable
internal fun SideSettings(
    style: CapsuleStyle, key: String, isLeft: Boolean, onKey: (String) -> Unit, onSide: (Boolean) -> Unit,
    move: (CapsuleStyle) -> Unit, done: () -> Unit, save: (CapsuleStyle) -> Unit
) {
    val context = LocalContext.current
    var isPickingApp by remember { mutableStateOf(false) }
    var isPickingIcon by remember { mutableStateOf(false) }
    val own = style.sides[key]?.let { if (isLeft) it.left else it.right }
    val shown = style.shownSides(key).let { if (isLeft) it.left else it.right } ?: SideStyle()
    val change = { new: SideStyle -> style.withSide(key, isLeft, new) }

    Hint(R.string.sides_desc)
    Text(stringResource(R.string.sides_for), style = MaterialTheme.typography.titleSmall)
    val apps = (style.sides.keys + key).filter { scopeOf(it) == null }.distinct()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SideScope.entries.forEach { FilterChip(it.name == key, onClick = { onKey(it.name) }, label = { Text(stringResource(it.labelRes)) }) }
        apps.forEach { FilterChip(it == key, onClick = { onKey(it) }, label = { Text(remember(it) { CapsuleIslands.app(context, it).label }) }) }
        AssistChip(
            onClick = { isPickingApp = true }, label = { Text(stringResource(R.string.sides_app)) },
            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) }
        )
    }
    SecondaryTabRow(selectedTabIndex = if (isLeft) 0 else 1) {
        Tab(isLeft, onClick = { onSide(true) }, text = { Text(stringResource(R.string.sides_left)) })
        Tab(!isLeft, onClick = { onSide(false) }, text = { Text(stringResource(R.string.sides_right)) })
    }
    if (own == null) Hint(if (key == SideScope.ALL.name) R.string.sides_is_auto else R.string.sides_follows)
    Choice(R.string.sides_shows, SideStyle.Shows.entries, shown.shows, { it.labelRes }) { save(change(shown.copy(shows = it))) }
    if (shown.shows == SideStyle.Shows.ICON) OutlinedButton(onClick = { isPickingIcon = true }) {
        CapsuleIcon.byName[shown.icon]?.let { Icon(it.vector, contentDescription = null, Modifier.padding(end = 8.dp)) }
        Text(stringResource(R.string.sides_pick_icon))
    }
    if (shown.shows != SideStyle.Shows.NOTHING) {
        ColorPickerSetting(
            stringResource(R.string.sides_color), stringResource(if (shown.color == null) R.string.sides_color_auto else R.string.capsule_style_tint_own),
            shown.color, Color.White, onReset = { save(change(shown.copy(color = null))) }
        ) { save(change(shown.copy(color = it))) }
        SliderRow(R.string.sides_icon_size, "${shown.iconSize} %", shown.iconSize, SideStyle.SIZE, { move(change(shown.copy(iconSize = it))) }, done)
        SliderRow(R.string.notice_text, "${shown.textSize} %", shown.textSize, SideStyle.SIZE, { move(change(shown.copy(textSize = it))) }, done)
        SliderRow(R.string.sides_x, "${shown.x} dp", shown.x, SideStyle.X, { move(change(shown.copy(x = it))) }, done)
        SliderRow(R.string.sides_y, "${shown.y} dp", shown.y, SideStyle.Y, { move(change(shown.copy(y = it))) }, done)
    }
    TextButton(onClick = { save(style.withSide(key, isLeft, null)) }, enabled = own != null) {
        Text(stringResource(if (key == SideScope.ALL.name) R.string.sides_to_auto else R.string.sides_to_general))
    }
    if (isPickingApp) AppPicker(apps, onDismiss = { isPickingApp = false }) {
        isPickingApp = false
        onKey(it)
    }
    if (isPickingIcon) IconPicker(shown.icon, onDismiss = { isPickingIcon = false }) {
        isPickingIcon = false
        save(change(shown.copy(icon = it)))
    }
}

@Composable
private fun IconPicker(chosen: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    val language = LocalConfiguration.current.locales[0].language
    val groups = remember(search) { CapsuleIcon.all.filter { it.matches(search) }.groupBy { it.group } }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(R.string.sides_pick_icon)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    search, onValueChange = { search = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.icons_search)) }
                )
                LazyVerticalGrid(GridCells.Adaptive(48.dp), Modifier.height(380.dp)) {
                    groups.forEach { (group, icons) ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(stringResource(group.labelRes), Modifier.padding(top = 12.dp, bottom = 4.dp), style = MaterialTheme.typography.titleSmall)
                        }
                        items(icons, key = { it.name }) { icon ->
                            IconToggleButton(icon.name == chosen, onCheckedChange = { onPick(icon.name) }) { Icon(icon.vector, icon.label(language)) }
                        }
                    }
                }
            }
        }
    )
}

/** The closed capsule, bigger, with the camera where it is on this phone. A finger drags the side it starts on. */
@Composable
internal fun SidePreview(key: String, isLeft: Boolean, onSide: (Boolean) -> Unit, onMove: (CapsuleStyle) -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val style = LocalCapsuleStyle.current
    val alone = style.copy(sides = mapOf(SideScope.ALL.name to style.shownSides(key)))
    val cover = remember { sampleCover() }
    val name = stringResource(R.string.notice_preview_name)
    val text = stringResource(R.string.notice_preview_text)
    val song = stringResource(R.string.capsule_preview_song)
    val artist = stringResource(R.string.capsule_preview_artist)
    val scope = scopeOf(key)
    val island: CapsuleIsland? = remember(key) {
        when (scope) {
            SideScope.MUSIC, SideScope.WEATHER -> null
            SideScope.CALL -> message(context, name, text, emptyList(), cover, tint = CapsuleTint.CALL, clock = IslandClock(System.currentTimeMillis(), isCountdown = false))
            SideScope.TIMER -> timer(context)
            SideScope.CHARGING -> charging(context)
            SideScope.PROGRESS -> download(context)
            SideScope.EVENT -> wifi(context)
            SideScope.ALL, SideScope.MESSAGE -> message(context, name, text, emptyList(), cover)
            null -> message(context, name, text, emptyList(), cover, packageName = key)
        }
    }
    val isWide = when (scope) {
        SideScope.WEATHER -> isWeatherWide(alone)
        SideScope.MUSIC -> alone.sidesOf(scope, null).isWide(auto = false) {
            when (it) {
                SideStyle.Shows.TEXT -> artist
                SideStyle.Shows.TITLE -> song
                SideStyle.Shows.APP_NAME -> context.packageName
                else -> null
            }
        }
        else -> island?.isWide(alone) == true
    }
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp).clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        val screen = LocalConfiguration.current.screenWidthDp.toFloat()
        val width = screen * style.restWidth(isWide)
        val height = style.restHeight(PREVIEW_BAR)
        val scale = (maxWidth.value / width).coerceAtMost(MAX_SCALE)
        val current by rememberUpdatedState(style)
        val currentOnSide by rememberUpdatedState(onSide)
        val currentOnMove by rememberUpdatedState(onMove)
        val currentOnDone by rememberUpdatedState(onDone)
        val drags = Modifier
            .pointerInput(key) { detectTapGestures { currentOnSide(it.x < size.width / 2) } }
            .pointerInput(key, scale) {
                var draggedLeft = true
                var from = SideStyle()
                var x = 0f
                var y = 0f
                detectDragGestures(
                    onDragStart = {
                        draggedLeft = it.x < size.width / 2
                        currentOnSide(draggedLeft)
                        from = current.shownSides(key).let { sides -> if (draggedLeft) sides.left else sides.right } ?: SideStyle()
                        x = 0f
                        y = 0f
                    },
                    onDragEnd = { currentOnDone() },
                    onDragCancel = { currentOnDone() }
                ) { change, amount ->
                    change.consume()
                    x += amount.x.toDp().value / scale
                    y += amount.y.toDp().value / scale
                    val moved = from.copy(
                        x = (from.x + x.roundToInt()).coerceIn(SideStyle.X), y = (from.y + y.roundToInt()).coerceIn(SideStyle.Y)
                    )
                    currentOnMove(current.withSide(key, draggedLeft, moved))
                }
            }
        Box(Modifier.size((width * scale).dp, (height * scale).dp).then(drags), contentAlignment = Alignment.Center) {
            val tint = if (scope == SideScope.MUSIC) CapsuleTint.MUSIC else if (scope == SideScope.WEATHER) CapsuleTint.WEATHER else island?.shownTint(style.notices)
            CompositionLocalProvider(LocalCapsuleStyle provides alone) {
                CapsuleSurface(
                    capsuleColor(style, tint, cover.takeIf { scope == SideScope.MUSIC }),
                    Modifier.requiredSize(width.dp, height.dp).graphicsLayer(scaleX = scale, scaleY = scale), (height / 2 * style.corners / 100).dp
                ) {
                    when (scope) {
                        SideScope.MUSIC -> MusicRest(cover, isPlaying = false, height.dp, remember { vividColor(cover) }, song, artist, remember { CapsuleIslands.app(context, context.packageName) })
                        SideScope.WEATHER -> WeatherRest(SAMPLE_WEATHER, height.dp)
                        else -> island?.let { IslandRest(it, height.dp) }
                    }
                }
            }
            // Of what is chosen below.
            val half = Modifier.size((width * scale / 2).dp, (height * scale).dp).align(if (isLeft) Alignment.CenterStart else Alignment.CenterEnd)
            Box(half.border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)))
            val cameraY = PREVIEW_BAR * CAMERA_CENTER - style.top(PREVIEW_BAR) - height / 2
            Box(
                Modifier.offset((-style.restShift(screen, isWide) * scale).dp, (cameraY * scale).dp).size(CAMERA_SIZE * scale)
                    .background(Color(0xFF101014), CircleShape).border(2.dp, Color(0xFF3A3A44), CircleShape)
            )
        }
    }
}

private const val MAX_SCALE = 2.2f
private const val CAMERA_CENTER = 0.477f
private val CAMERA_SIZE: Dp = 20.dp
private val SAMPLE_WEATHER = Weather(24, WeatherKind.entries.first(), isDay = true, max = 28, min = 17, rainPercent = null, city = null)
