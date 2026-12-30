package com.d4viddf.hyperbridge.ui.panel

import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.Settings
import android.text.format.DateFormat
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.NotificationReaderService
import com.d4viddf.hyperbridge.service.bluetooth.BluetoothIslandController
import com.d4viddf.hyperbridge.service.bluetooth.ConnectedBluetooth
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Grey = Color(0xFF8E8E93)
private val Tile = Color(0xFF1C1C1E)
private val Orange = Color(0xFFFF9500)

/** The camera hole, just above the panel. */
private val ISLAND_ORIGIN = TransformOrigin(0.5f, 0f)
private const val FLING = 1_200f

/** Quick panel below the island: weather, music, sliders, timers, apps and free memory. */
class PanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { HyperBridgeTheme(darkTheme = true) { Panel(onClosed = ::finish) } }
    }

    // A panel left open behind another app would cover it on return.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }
}

@Composable
private fun Panel(onClosed: () -> Unit) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    val close = { visible.targetState = false }
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val closeDistance = with(LocalDensity.current) { 80.dp.toPx() }
    LaunchedEffect(visible.isIdle, visible.currentState) {
        if (visible.isIdle && !visible.currentState) onClosed()
    }
    BackHandler(onBack = close)
    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = close)
            .statusBarsPadding()
            .padding(12.dp)
    ) {
        AnimatedVisibility(
            visibleState = visible,
            enter = scaleIn(spring(dampingRatio = 0.75f, stiffness = 380f), 0.25f, ISLAND_ORIGIN) + fadeIn(tween(120)),
            exit = scaleOut(tween(180), 0.25f, ISLAND_ORIGIN) + fadeOut(tween(180))
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, drag.value.roundToInt()) }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch { drag.snapTo((drag.value + delta).coerceAtMost(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (drag.value < -closeDistance || velocity < -FLING) close() else drag.animateTo(0f)
                        }
                    )
                    .clip(RoundedCornerShape(36.dp))
                    .background(Color.Black)
                    // Swallows taps so only the outside closes the panel.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val weather by WeatherSource.latest.collectAsState()
                weather?.let {
                    WeatherRow(it)
                    HoursRow(it)
                }
                MusicRow()
                BluetoothRows()
                BrightnessRow()
                VolumeRow()
                TimersRow(close)
                AppsRow(close)
                MemoryText()
            }
        }
    }
}

@Composable
private fun HoursRow(weather: Weather) {
    val context = LocalContext.current
    val hours = weather.nextHours(LocalDateTime.now(), 6)
    if (hours.isEmpty()) return
    val format = DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h a")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        hours.forEach { hour ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(hour.time.format(format), color = Grey, fontSize = 11.sp, maxLines = 1)
                Text(hour.emoji, fontSize = 18.sp)
                Text("${hour.temperature}°", color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

private class Playing(val controller: MediaController, val title: String, val artist: String?, val isPlaying: Boolean)

/** Uses the notification access the app already has; without it there is no row. */
private fun readPlaying(context: Context): Playing? = runCatching {
    context.getSystemService(MediaSessionManager::class.java)
        .getActiveSessions(ComponentName(context, NotificationReaderService::class.java))
        .firstNotNullOfOrNull { controller ->
            val title = controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                ?: return@firstNotNullOfOrNull null
            Playing(
                controller, title,
                controller.metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST),
                controller.playbackState?.state == PlaybackState.STATE_PLAYING
            )
        }
}.getOrNull()

@Composable
private fun MusicRow() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val current by produceState<Playing?>(null) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = withContext(Dispatchers.IO) { readPlaying(context) }
                delay(700)
            }
        }
    }
    val playing = current ?: return
    val controls = playing.controller.transportControls
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(playing.title, color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            playing.artist?.let { Text(it, color = Grey, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        MusicButton(Icons.Rounded.SkipPrevious, R.string.panel_music_previous) { controls.skipToPrevious() }
        if (playing.isPlaying) {
            MusicButton(Icons.Rounded.Pause, R.string.panel_music_pause) { controls.pause() }
        } else {
            MusicButton(Icons.Rounded.PlayArrow, R.string.panel_music_play) { controls.play() }
        }
        MusicButton(Icons.Rounded.SkipNext, R.string.panel_music_next) { controls.skipToNext() }
    }
}

@Composable
private fun MusicButton(icon: ImageVector, label: Int, onClick: () -> Unit) {
    IconButton(onClick, colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)) {
        Icon(icon, stringResource(label))
    }
}

@Composable
private fun TimersRow(onClose: () -> Unit) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5, 10, 30).forEach { minutes ->
            val label = stringResource(R.string.panel_timer_start, minutes)
            TextButton(
                onClick = { if (startTimer(context, minutes)) onClose() },
                modifier = Modifier.weight(1f).semantics { contentDescription = label },
                colors = ButtonDefaults.textButtonColors(containerColor = Tile, contentColor = Orange)
            ) { Text(stringResource(R.string.panel_timer_minutes, minutes), maxLines = 1) }
        }
    }
}

private fun startTimer(context: Context, minutes: Int): Boolean = runCatching {
    context.startActivity(
        Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
    )
}.onFailure { Toast.makeText(context, R.string.panel_timer_failed, Toast.LENGTH_LONG).show() }.isSuccess

@Composable
private fun WeatherRow(weather: Weather) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(weather.emoji, fontSize = 36.sp)
        Column(Modifier.weight(1f)) {
            Text(weather.city ?: stringResource(weather.kind.labelRes), color = Color.White, fontSize = 17.sp)
            Text(
                listOfNotNull(
                    stringResource(weather.kind.labelRes),
                    weather.rainPercent?.let { stringResource(R.string.weather_island_rain, it) }
                ).joinToString(" · "),
                color = Grey, fontSize = 13.sp
            )
            Text(stringResource(R.string.weather_island_range, weather.max, weather.min), color = Grey, fontSize = 13.sp)
        }
        Text("${weather.temperature}°", color = Color.White, fontSize = 36.sp)
    }
}

@Composable
private fun BluetoothRows() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val devices by produceState(emptyList<ConnectedBluetooth>()) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = withContext(Dispatchers.IO) { BluetoothIslandController.connectedDevices(context) }
                delay(5_000)
            }
        }
    }
    devices.forEach { device ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(device.kind.emoji, fontSize = 20.sp)
            Text(
                device.name, Modifier.weight(1f), color = Color.White, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                device.battery?.let { stringResource(R.string.bluetooth_island_battery, it) }
                    ?: stringResource(R.string.bluetooth_island_connected),
                color = Grey, fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun BrightnessRow() {
    val context = LocalContext.current
    if (!Settings.System.canWrite(context)) {
        TextButton(onClick = {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:${context.packageName}".toUri())
            )
        }) { Text(stringResource(R.string.panel_allow_brightness)) }
        return
    }
    var value by remember {
        mutableFloatStateOf(
            BrightnessScale.toSlider(Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128))
        )
    }
    SliderRow(Icons.Rounded.BrightnessMedium, stringResource(R.string.panel_brightness), value) {
        value = it
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, BrightnessScale.toSetting(it))
    }
}

@Composable
private fun VolumeRow() {
    val audio = LocalContext.current.getSystemService(AudioManager::class.java)
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var value by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()) }
    SliderRow(Icons.AutoMirrored.Rounded.VolumeUp, stringResource(R.string.panel_volume), value) {
        value = it
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(it * max), 0)
    }
}

@Composable
private fun SliderRow(icon: ImageVector, label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = Color.White)
        Slider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Tile
            )
        )
    }
}

@Composable
private fun AppsRow(onClose: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val apps by preferences.panelAppsFlow.collectAsState(initial = emptyList())
    var picking by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TorchButton()
        apps.forEach { pkg ->
            val app = remember(pkg) { loadApp(context, pkg) }
            if (app != null) {
                Image(
                    app.icon,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onLongClickLabel = stringResource(R.string.panel_remove_app),
                            onLongClick = { scope.launch { preferences.setPanelApps(apps - pkg) } },
                            onClick = {
                                context.packageManager.getLaunchIntentForPackage(pkg)?.let(context::startActivity)
                                onClose()
                            }
                        )
                )
            }
        }
        if (apps.size < MAX_APPS) {
            IconButton(
                onClick = { picking = true },
                modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = Tile, contentColor = Color.White)
            ) { Icon(Icons.Rounded.Add, stringResource(R.string.panel_add_app)) }
        }
    }
    if (picking) {
        AppPicker(exclude = apps, onDismiss = { picking = false }) { pkg ->
            picking = false
            scope.launch { preferences.setPanelApps(apps + pkg) }
        }
    }
}

@Composable
private fun TorchButton() {
    val context = LocalContext.current
    val camera = remember { context.getSystemService(CameraManager::class.java) }
    val torchId = remember {
        runCatching {
            camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    } ?: return
    var on by remember { mutableStateOf(false) }
    DisposableEffect(torchId) {
        val callback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == torchId) on = enabled
            }
        }
        camera.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { camera.unregisterTorchCallback(callback) }
    }
    IconButton(
        // Fails while the camera app holds the flash; the callback keeps the real state.
        onClick = { runCatching { camera.setTorchMode(torchId, !on) } },
        modifier = Modifier.size(48.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (on) Color.White else Tile,
            contentColor = if (on) Color.Black else Color.White
        )
    ) { Icon(Icons.Rounded.FlashlightOn, stringResource(R.string.panel_torch)) }
}

@Composable
private fun AppPicker(exclude: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val apps by produceState(emptyList<Pair<String, String>>()) {
        value = withContext(Dispatchers.IO) {
            val packages = context.packageManager
            packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .map { it.activityInfo.packageName to it.loadLabel(packages).toString() }
                .distinctBy { it.first }
                .filter { it.first !in exclude }
                .sortedBy { it.second.lowercase() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        title = { Text(stringResource(R.string.panel_add_app)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(apps, key = { it.first }) { (pkg, label) ->
                    Text(label, Modifier.fillMaxWidth().clickable { onPick(pkg) }.padding(vertical = 14.dp))
                }
            }
        }
    )
}

@Composable
private fun MemoryText() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val memory by produceState(readMemory(context)) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = readMemory(context)
                delay(2_000)
            }
        }
    }
    Text(
        stringResource(
            R.string.panel_memory,
            Formatter.formatShortFileSize(context, memory.availMem),
            Formatter.formatShortFileSize(context, memory.totalMem)
        ),
        color = Grey, fontSize = 13.sp
    )
}

private fun readMemory(context: Context) = ActivityManager.MemoryInfo().also {
    context.getSystemService(ActivityManager::class.java).getMemoryInfo(it)
}

private class PanelApp(val label: String, val icon: androidx.compose.ui.graphics.ImageBitmap)

private fun loadApp(context: Context, pkg: String): PanelApp? = runCatching {
    val packages = context.packageManager
    val info = packages.getApplicationInfo(pkg, 0)
    PanelApp(packages.getApplicationLabel(info).toString(), packages.getApplicationIcon(info).toBitmap(144, 144).asImageBitmap())
}.getOrNull()

private const val MAX_APPS = 4
