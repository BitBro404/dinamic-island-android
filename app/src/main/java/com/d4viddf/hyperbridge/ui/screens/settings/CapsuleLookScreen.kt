package com.d4viddf.hyperbridge.ui.screens.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.CapsuleAction
import com.d4viddf.hyperbridge.service.capsule.CapsuleApp
import com.d4viddf.hyperbridge.service.capsule.CapsuleEvent
import com.d4viddf.hyperbridge.service.capsule.CapsuleIsland
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.CapsuleSurface
import com.d4viddf.hyperbridge.service.capsule.CapsuleTint
import com.d4viddf.hyperbridge.service.capsule.IslandCard
import com.d4viddf.hyperbridge.service.capsule.IslandClock
import com.d4viddf.hyperbridge.service.capsule.IslandContent
import com.d4viddf.hyperbridge.service.capsule.IslandRest
import com.d4viddf.hyperbridge.service.capsule.LocalCapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.MUSIC_CARD_HEIGHT
import com.d4viddf.hyperbridge.service.capsule.MusicCardContent
import com.d4viddf.hyperbridge.service.capsule.MusicRest
import com.d4viddf.hyperbridge.service.capsule.NoticeLevel
import com.d4viddf.hyperbridge.service.capsule.NoticeStyle
import com.d4viddf.hyperbridge.service.capsule.OwnCard
import com.d4viddf.hyperbridge.service.capsule.OwnCardView
import com.d4viddf.hyperbridge.service.capsule.SEEK_HEIGHT
import com.d4viddf.hyperbridge.service.capsule.SoundMeter
import com.d4viddf.hyperbridge.service.capsule.SeekLine
import com.d4viddf.hyperbridge.service.capsule.SideScope
import com.d4viddf.hyperbridge.service.capsule.accent
import com.d4viddf.hyperbridge.service.capsule.accentOr
import com.d4viddf.hyperbridge.service.capsule.capsuleColor
import com.d4viddf.hyperbridge.service.capsule.capsuleGlow
import com.d4viddf.hyperbridge.service.capsule.halo
import com.d4viddf.hyperbridge.service.capsule.isWide
import com.d4viddf.hyperbridge.service.capsule.islandCardHeight
import com.d4viddf.hyperbridge.service.capsule.shownTint
import com.d4viddf.hyperbridge.service.capsule.vividColor
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import com.d4viddf.hyperbridge.ui.panel.AppPicker
import com.d4viddf.hyperbridge.ui.screens.theme.content.ColorPickerSetting
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class LookSection(val labelRes: Int) {
    THEMES(R.string.look_themes),
    CAPSULE(R.string.look_capsule),
    SIDES(R.string.look_sides),
    NOTICES(R.string.notice_style_title),
    MUSIC(R.string.capsule_tint_music),
    EVENTS(R.string.look_events),
    CARDS(R.string.look_cards)
}

/** Everything about how the capsule looks. The preview stays in sight while the settings scroll. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapsuleLookScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val saved by preferences.capsuleStyleFlow.collectAsState(initial = null)
    /** What a slider shows before the finger lets go; every step would be a write to the database. */
    var moving by remember(saved) { mutableStateOf<CapsuleStyle?>(null) }
    var section by rememberSaveable { mutableStateOf(LookSection.THEMES) }
    val cards by preferences.ownCardsFlow.collectAsState(initial = emptyList())
    var chosenCard by rememberSaveable { mutableIntStateOf(0) }
    val cardIndex = chosenCard.coerceIn(0, cards.lastIndex.coerceAtLeast(0))
    var isOpenNotice by rememberSaveable { mutableStateOf(false) }
    var sideKey by rememberSaveable { mutableStateOf(SideScope.ALL.name) }
    var isLeftSide by rememberSaveable { mutableStateOf(true) }
    val save = { new: CapsuleStyle -> scope.launch { preferences.setCapsuleStyle(new) }; Unit }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.capsule_style_title)) },
                navigationIcon = {
                    FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                }
            )
        }
    ) { padding ->
        val style = moving ?: saved ?: return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = section.ordinal, edgePadding = 16.dp) {
                LookSection.entries.forEach {
                    Tab(section == it, onClick = { section = it }, text = { Text(stringResource(it.labelRes)) })
                }
            }
            CompositionLocalProvider(LocalCapsuleStyle provides style) {
                if (section != LookSection.SIDES) Preview(section, isOpenNotice, cards, cardIndex)
                else SidePreview(sideKey, isLeftSide, onSide = { isLeftSide = it }, onMove = { moving = it }, onDone = { moving?.let(save) })
            }
            key(section) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    val move = { new: CapsuleStyle -> moving = new }
                    val done = { moving?.let(save); Unit }
                    when (section) {
                        LookSection.SIDES -> SideSettings(
                            style, sideKey, isLeftSide, onKey = { sideKey = it }, onSide = { isLeftSide = it }, move = move, done = done, save = save
                        )
                        LookSection.THEMES -> ThemeSettings(style)
                        LookSection.CARDS -> CardSettings(cards, cardIndex, onChosen = { chosenCard = it })
                        LookSection.CAPSULE -> CapsuleSettings(style, move, done, save)
                        LookSection.NOTICES -> NoticeSettings(
                            style.notices, isOpenNotice, onTab = { isOpenNotice = it },
                            move = { move(style.copy(notices = it)) }, done = done, save = { save(style.copy(notices = it)) }
                        )
                        LookSection.MUSIC -> MusicSettings(style, save)
                        LookSection.EVENTS ->
                            SwitchRow(R.string.look_event_icons, R.string.look_event_icons_desc, style.eventIcons) { save(style.copy(eventIcons = it)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsuleSettings(style: CapsuleStyle, move: (CapsuleStyle) -> Unit, done: () -> Unit, save: (CapsuleStyle) -> Unit) {
    @Composable
    fun Setting(title: Int, value: Int, range: IntRange, unit: String, change: (Int) -> CapsuleStyle) =
        SliderRow(title, "$value$unit", value, range, onMove = { move(change(it)) }, onDone = done)

    Hint(R.string.capsule_style_desc)
    Setting(R.string.capsule_style_width, style.width, CapsuleStyle.WIDTH, " %") { style.copy(width = it) }
    SwitchRow(R.string.look_wide, R.string.look_wide_desc, style.wideWidth != null) {
        save(style.copy(wideWidth = if (it) (style.restWidth(isWide = true) * 100).roundToInt() else null))
    }
    style.wideWidth?.let { wide -> Setting(R.string.look_wide_width, wide, CapsuleStyle.WIDTH, " %") { style.copy(wideWidth = it) } }
    SwitchRow(R.string.look_contracts, R.string.look_contracts_desc, style.contracts) { save(style.copy(contracts = it)) }
    Setting(R.string.capsule_style_height, style.height, CapsuleStyle.HEIGHT, " %") { style.copy(height = it) }
    Setting(R.string.capsule_style_x, style.offsetX, CapsuleStyle.OFFSET_X, " dp") { style.copy(offsetX = it) }
    Setting(R.string.capsule_style_y, style.offsetY, CapsuleStyle.OFFSET_Y, " dp") { style.copy(offsetY = it) }
    Text(stringResource(R.string.look_open_card), style = MaterialTheme.typography.titleMedium)
    Setting(R.string.capsule_style_width, style.openWidth, CapsuleStyle.OPEN_WIDTH, " %") { style.copy(openWidth = it) }
    if (style.openWidth < 100) Setting(R.string.capsule_style_x, style.openX, CapsuleStyle.OFFSET_X, " dp") { style.copy(openX = it) }
    Setting(R.string.capsule_style_y, style.openY, CapsuleStyle.OPEN_Y, " dp") { style.copy(openY = it) }
    Text(stringResource(R.string.look_shape), style = MaterialTheme.typography.titleMedium)
    Setting(R.string.capsule_style_corners, style.corners, CapsuleStyle.CORNERS, " %") { style.copy(corners = it) }
    Setting(R.string.capsule_style_border, style.border, CapsuleStyle.BORDER, " dp") { style.copy(border = it) }
    if (style.border > 0) {
        ColorPickerSetting(stringResource(R.string.capsule_style_border_color), style.borderColor, style.borderColor, Color.White) {
            save(style.copy(borderColor = it))
        }
    }
    Setting(R.string.capsule_style_opacity, style.opacity, CapsuleStyle.OPACITY, " %") { style.copy(opacity = it) }
    Setting(R.string.capsule_style_speed, style.speed, CapsuleStyle.SPEED, " %") { style.copy(speed = it) }
    Choice(R.string.look_halo, CapsuleStyle.Halo.entries, style.halo, { it.labelRes }) { save(style.copy(halo = it)) }
    if (style.halo != CapsuleStyle.Halo.OFF) {
        Setting(R.string.look_halo_strength, style.haloStrength, CapsuleStyle.HALO, " %") { style.copy(haloStrength = it) }
    }
    Choice(R.string.capsule_style_color, CapsuleStyle.Background.entries, style.background, { it.labelRes }) { save(style.copy(background = it)) }
    if (style.background == CapsuleStyle.Background.CUSTOM) {
        ColorPickerSetting(stringResource(R.string.capsule_color_custom), style.customColor, style.customColor, Color.Black) {
            save(style.copy(customColor = it))
        }
    }
    Choice(R.string.look_accent, CapsuleStyle.AccentFrom.entries, style.accentFrom, { it.labelRes }) { save(style.copy(accentFrom = it)) }
    if (style.accentFrom == CapsuleStyle.AccentFrom.CUSTOM) {
        ColorPickerSetting(stringResource(R.string.capsule_color_custom), style.accentColor, style.accentColor, Color.White) {
            save(style.copy(accentColor = it))
        }
    }
    SwitchRow(R.string.look_wavy, R.string.look_wavy_desc, style.wavy) { save(style.copy(wavy = it)) }
    Text(stringResource(R.string.capsule_style_tints), style = MaterialTheme.typography.titleSmall)
    Column {
        CapsuleTint.entries.forEach { tint ->
            val own = style.tints[tint.name]
            ColorPickerSetting(
                title = stringResource(tint.labelRes),
                subtitle = stringResource(if (own == null) R.string.capsule_style_tint_none else R.string.capsule_style_tint_own),
                colorHex = own,
                defaultColor = capsuleColor(style, null, null).copy(alpha = 1f),
                onReset = { save(style.copy(tints = style.tints - tint.name)) }
            ) { save(style.copy(tints = style.tints + (tint.name to it))) }
        }
    }
    // Music and events too: they have nothing worth a button of their own.
    val normal = CapsuleStyle(notices = style.notices, sides = style.sides)
    TextButton(onClick = { save(normal) }, enabled = style != normal) { Text(stringResource(R.string.look_reset)) }
}

@Composable
private fun NoticeSettings(
    style: NoticeStyle, isOpen: Boolean, onTab: (Boolean) -> Unit, move: (NoticeStyle) -> Unit, done: () -> Unit, save: (NoticeStyle) -> Unit
) {
    @Composable
    fun Setting(title: Int, value: Int, range: IntRange, shown: String, change: (Int) -> NoticeStyle) =
        SliderRow(title, shown, value, range, onMove = { move(change(it)) }, onDone = done)

    SecondaryTabRow(selectedTabIndex = if (isOpen) 1 else 0) {
        Tab(!isOpen, onClick = { onTab(false) }, text = { Text(stringResource(R.string.notice_tab_closed)) })
        Tab(isOpen, onClick = { onTab(true) }, text = { Text(stringResource(R.string.notice_tab_open)) })
    }
    Hint(R.string.notice_style_desc)
    if (isOpen) {
        Setting(R.string.notice_text, style.openText, NoticeStyle.OPEN_TEXT, "${style.openText} %") { style.copy(openText = it) }
        Setting(R.string.notice_lines, style.lines, NoticeStyle.LINES, "${style.lines}") { style.copy(lines = it) }
        Setting(R.string.notice_icon, style.openIcon, NoticeStyle.OPEN_ICON, "${style.openIcon} %") { style.copy(openIcon = it) }
        SwitchRow(R.string.notice_badge, R.string.notice_badge_desc, style.badge) { save(style.copy(badge = it)) }
        SwitchRow(R.string.notice_header, R.string.notice_header_desc, style.header) { save(style.copy(header = it)) }
        Setting(R.string.notice_glow, style.glow, NoticeStyle.GLOW, "${style.glow} %") { style.copy(glow = it) }
        Choice(R.string.notice_buttons, NoticeStyle.Buttons.entries, style.buttons, { it.labelRes }) { save(style.copy(buttons = it)) }
        SwitchRow(R.string.notice_compact, R.string.notice_compact_desc, style.compactButtons) { save(style.copy(compactButtons = it)) }
        SwitchRow(R.string.notice_color_title, R.string.notice_color_title_desc, style.colorTitle) { save(style.copy(colorTitle = it)) }
        val seconds = if (style.seconds == 0) stringResource(R.string.notice_seconds_auto) else "${style.seconds} s"
        Setting(R.string.notice_seconds, style.seconds, NoticeStyle.SECONDS, seconds) { style.copy(seconds = it) }
    } else {
        Choice(R.string.notice_shows, NoticeStyle.Shows.entries, style.closedShows, { it.labelRes }) { save(style.copy(closedShows = it)) }
        Setting(R.string.notice_text, style.closedText, NoticeStyle.CLOSED_TEXT, "${style.closedText} %") { style.copy(closedText = it) }
        Setting(R.string.notice_icon, style.closedIcon, NoticeStyle.CLOSED_ICON, "${style.closedIcon} %") { style.copy(closedIcon = it) }
        SwitchRow(R.string.notice_scrolls, R.string.notice_scrolls_desc, style.scrolls) { save(style.copy(scrolls = it)) }
    }
    Text(stringResource(R.string.notice_both), style = MaterialTheme.typography.titleMedium)
    Choice(R.string.notice_icon_shape, CapsuleStyle.CoverShape.entries, style.icon, { it.labelRes }) { save(style.copy(icon = it)) }
    Choice(R.string.notice_color, NoticeStyle.ColorFrom.entries, style.color, { it.labelRes }) { save(style.copy(color = it)) }
    AppColors(style, save)
    val normal = NoticeStyle()
    TextButton(onClick = { save(normal) }, enabled = style != normal) { Text(stringResource(R.string.notice_reset)) }
}

@Composable
private fun MusicSettings(style: CapsuleStyle, save: (CapsuleStyle) -> Unit) {
    val context = LocalContext.current
    var hasSound by remember { mutableStateOf(SoundMeter.hasPermission(context)) }
    val askForSound = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasSound = it }
    // Android has its own place to take the permission away.
    if (!hasSound) SwitchRow(R.string.wave_sound, R.string.wave_sound_desc, checked = false) { askForSound.launch(Manifest.permission.RECORD_AUDIO) }
    Choice(R.string.capsule_style_cover, CapsuleStyle.CoverShape.entries, style.cover, { it.labelRes }) { save(style.copy(cover = it)) }
    SwitchRow(R.string.capsule_style_spin, R.string.capsule_style_spin_desc, style.spins, enabled = style.cover.canSpin) { save(style.copy(spins = it)) }
    Choice(R.string.look_play_shape, CapsuleStyle.CoverShape.entries, style.playShape, { it.labelRes }) { save(style.copy(playShape = it)) }
}

@Composable
internal fun Hint(text: Int) =
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun AppColors(style: NoticeStyle, save: (NoticeStyle) -> Unit) {
    val context = LocalContext.current
    var isPicking by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(R.string.notice_app_colors), style = MaterialTheme.typography.titleSmall)
        style.appColors.forEach { (packageName, color) ->
            val label = remember(packageName) {
                val packages = context.packageManager
                runCatching { packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString() }.getOrDefault(packageName)
            }
            ColorPickerSetting(
                title = label, subtitle = stringResource(R.string.capsule_style_tint_own), colorHex = color, defaultColor = Color.White,
                onReset = { save(style.copy(appColors = style.appColors - packageName)) }
            ) { save(style.copy(appColors = style.appColors + (packageName to it))) }
        }
        TextButton(onClick = { isPicking = true }) { Text(stringResource(R.string.notice_app_add)) }
    }
    if (isPicking) AppPicker(style.appColors.keys.toList(), onDismiss = { isPicking = false }) { packageName ->
        isPicking = false
        // Starts with the color of its icon, so there is something to change.
        val icon = runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(ICON_PX, ICON_PX) }.getOrNull()
        val color = icon?.let(::vividColor) ?: DEFAULT_COLOR
        save(style.copy(appColors = style.appColors + (packageName to "#%08X".format(color.toArgb()))))
    }
}

/** The buttons move it one by one, which a finger on the slider cannot do. */
@Composable
internal fun SliderRow(title: Int, shown: String, value: Int, range: IntRange, onMove: (Int) -> Unit, onDone: () -> Unit) {
    val label = stringResource(title)
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(shown, style = MaterialTheme.typography.bodyMedium)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onMove(value - 1); onDone() }, enabled = value > range.first) {
                Icon(Icons.Filled.Remove, stringResource(R.string.look_less, label))
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { onMove(Math.round(it)) },
                onValueChangeFinished = onDone,
                valueRange = range.first.toFloat()..range.last.toFloat(),
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = label
                    stateDescription = shown
                }
            )
            IconButton(onClick = { onMove(value + 1); onDone() }, enabled = value < range.last) {
                Icon(Icons.Filled.Add, stringResource(R.string.look_more, label))
            }
        }
    }
}

@Composable
internal fun <T> Choice(title: Int, options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(stringResource(label(option))) })
            }
        }
    }
}

/** Drawn by the same code as the real capsule, with made-up content. */
@Composable
private fun Preview(section: LookSection, isOpenNotice: Boolean, cards: List<OwnCard>, cardIndex: Int) {
    if (section == LookSection.CARDS && cards.isEmpty()) return
    val context = LocalContext.current
    val style = LocalCapsuleStyle.current
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        val width = maxWidth
        val screen = LocalConfiguration.current.screenWidthDp
        val cover = remember { sampleCover() }
        val coverAccent = remember { vividColor(cover) }
        val song = stringResource(R.string.capsule_preview_song)
        val artist = stringResource(R.string.capsule_preview_artist)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when (section) {
                LookSection.CARDS -> {
                    val card = cards[cardIndex]
                    CapsuleSurface(
                        capsuleColor(style, null, null), Modifier.fillMaxWidth(), CARD_CORNER * (style.corners / 100f),
                        capsuleGlow(style, null, safeParseColorFallback(card.color, Color.White))
                    ) { OwnCardView(card, cardIndex, cards.size, Modifier, onClosed = {}) }
                }
                LookSection.THEMES, LookSection.CAPSULE -> {
                    val rest = style.restHeight(PREVIEW_BAR).dp
                    val corner = rest / 2 * (style.corners / 100f)
                    val light = style.accentOr(coverAccent) ?: Color.White
                    val halo = if (style.halo == CapsuleStyle.Halo.OFF) Modifier else Modifier.halo(corner, light, style.haloStrength / 100f)
                    Box(Modifier.offset(style.restShift(screen.toFloat(), isWide = false).dp * (width.value / screen), style.offsetY.coerceAtLeast(0).dp).size(width * style.restWidth(isWide = false), rest).then(halo)) {
                        CapsuleSurface(capsuleColor(style, CapsuleTint.MUSIC, cover), Modifier.fillMaxSize(), corner) {
                            MusicRest(cover, isPlaying = false, rest, coverAccent)
                        }
                    }
                    Card(remember { download(context) }, width * style.openWidth / 100, Modifier.offset(style.openShift(width.value + 24).dp, style.openY.coerceAtLeast(0).dp))
                }
                LookSection.NOTICES -> {
                    val name = stringResource(R.string.notice_preview_name)
                    val text = stringResource(R.string.notice_preview_text)
                    val buttons = listOf(stringResource(R.string.notice_preview_reply), stringResource(R.string.notice_preview_read))
                    val island = remember(name, text) { message(context, name, text, buttons, cover) }
                    if (isOpenNotice) Card(island, width) else Rest(island, width)
                }
                LookSection.MUSIC -> {
                    val accent = style.accentOr(coverAccent)
                    val position = remember { SliderState(72_000f, trackRange = 0f..PREVIEW_SONG_MS.toFloat()) }
                    val appIcon = remember { context.packageManager.getApplicationIcon(context.packageName).toBitmap(ICON_PX, ICON_PX) }
                    CapsuleSurface(
                        capsuleColor(style, CapsuleTint.MUSIC, cover), Modifier.fillMaxWidth().height(MUSIC_CARD_HEIGHT + SEEK_HEIGHT),
                        CARD_CORNER * (style.corners / 100f), capsuleGlow(style, CapsuleTint.MUSIC, accent)
                    ) {
                        MusicCardContent(song, artist, cover, appIcon, accent, isPlaying = true, {}, {}, {}, Modifier.fillMaxSize()) {
                            SeekLine(position, PREVIEW_SONG_MS, accent, canSeek = true, isPlaying = true) {}
                        }
                    }
                }
                LookSection.SIDES -> Unit
                LookSection.EVENTS -> {
                    Rest(remember { wifi(context) }, width)
                    Rest(remember { charging(context) }, width)
                }
            }
        }
    }
}

@Composable
private fun Rest(island: CapsuleIsland, width: Dp) {
    val style = LocalCapsuleStyle.current
    val height = style.restHeight(PREVIEW_BAR).dp
    CapsuleSurface(
        capsuleColor(style, island.shownTint(style.notices), null), Modifier.size(width * style.restWidth(island.isWide(style)), height),
        height / 2 * (style.corners / 100f)
    ) { IslandRest(island, height) }
}

@Composable
private fun Card(island: CapsuleIsland, width: Dp, modifier: Modifier = Modifier) {
    val style = LocalCapsuleStyle.current
    val tint = island.shownTint(style.notices)
    CapsuleSurface(
        capsuleColor(style, tint, null), modifier.width(width).height(islandCardHeight(island, style.notices, width)),
        CARD_CORNER * (style.corners / 100f), capsuleGlow(style, tint, island.accent(style), style.notices.glow)
    ) { IslandCard(island, Modifier, onCollapse = {}, onOpened = {}) }
}

private fun island(
    picture: Bitmap, left: String?, right: String?, title: String, detail: String?, progress: Int?, color: String,
    tint: CapsuleTint?, event: CapsuleEvent? = null, app: CapsuleApp? = null, buttons: List<String> = emptyList(), clock: IslandClock? = null
) = CapsuleIsland(
    id = 0,
    content = IslandContent(
        leftPic = PICTURE, leftText = left, rightPic = null, rightText = right, clock = clock, progress = progress, smallPic = PICTURE,
        title = title, detail = detail, cardPic = PICTURE, actions = emptyList(), color = color, opensFor = 0
    ).let { if (tint == CapsuleTint.MESSAGE && app?.icon != null) it.named(CapsuleIslands.APP_ICON) else it },
    pictures = listOfNotNull(PICTURE to picture, app?.icon?.let { CapsuleIslands.APP_ICON to it }).toMap(),
    actions = buttons.map { CapsuleAction(it, null, Notification.Action.Builder(null, it, null).build()) },
    since = SystemClock.elapsedRealtime(), tint = tint, app = app, event = event, level = NoticeLevel.SYSTEM,
    notification = Notification().apply { `when` = System.currentTimeMillis() }
)

/** [tint] and [clock] make it a call. */
internal fun message(
    context: Context, name: String, text: String, buttons: List<String>, photo: Bitmap, packageName: String = context.packageName,
    tint: CapsuleTint = CapsuleTint.MESSAGE, clock: IslandClock? = null
): CapsuleIsland {
    val app = CapsuleIslands.app(context, packageName)
    return island(photo, null, name, name, text, null, "#FF34C759", tint, app = app, buttons = buttons, clock = clock)
}

internal fun timer(context: Context) = island(
    picture(context, R.drawable.ic_charging_bolt, "#FFFF9500"), null, null, context.getString(R.string.capsule_tint_timer), null, null, "#FFFF9500", CapsuleTint.TIMER,
    clock = IslandClock(System.currentTimeMillis() + PREVIEW_SONG_MS, isCountdown = true)
)

internal fun download(context: Context) = island(
    picture(context, R.drawable.ic_launcher_foreground, "#FFFFFFFF"), null, "60%", context.getString(R.string.capsule_tint_progress), "60%", 60, "#FF0A84FF", CapsuleTint.PROGRESS
)

internal fun wifi(context: Context) = island(
    picture(context, R.drawable.ic_toggle_wifi, "#FF34C759"), context.getString(R.string.system_toggle_wifi_on), null,
    context.getString(R.string.system_toggle_wifi), null, null, "#FF34C759", tint = null, event = CapsuleEvent.ON
)

internal fun charging(context: Context) = island(
    picture(context, R.drawable.ic_charging_bolt, "#FFFFFFFF"), null, "72%", context.getString(R.string.charging_island_charging), null, 72, "#FF34C759",
    CapsuleTint.CHARGING, CapsuleEvent.CHARGING
)

private fun picture(context: Context, drawable: Int, color: String): Bitmap =
    checkNotNull(ContextCompat.getDrawable(context, drawable)).mutate().apply { setTint(android.graphics.Color.parseColor(color)) }.toBitmap(ICON_PX, ICON_PX)

internal fun sampleCover(): Bitmap = createBitmap(ICON_PX, ICON_PX).also {
    val size = ICON_PX.toFloat()
    val paint = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(0f, 0f, size, size, 0xFFFF7043.toInt(), 0xFF5E35B1.toInt(), android.graphics.Shader.TileMode.CLAMP)
    }
    android.graphics.Canvas(it).drawRect(0f, 0f, size, size, paint)
}

private const val PICTURE = "picture"
internal const val PREVIEW_BAR = 40f
private const val PREVIEW_SONG_MS = 200_000L
private const val ICON_PX = 192
private val CARD_CORNER = 36.dp
private val DEFAULT_COLOR = Color(0xFF0A84FF)
