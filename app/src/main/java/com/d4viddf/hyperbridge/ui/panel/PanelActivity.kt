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
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.NotificationReaderService
import com.d4viddf.hyperbridge.service.bluetooth.BluetoothIslandController
import com.d4viddf.hyperbridge.service.bluetooth.ConnectedBluetooth
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Orange = Color(0xFFFF9500)

/** Quick panel below the island: music, sliders, timers, apps and free memory. */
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
private fun Panel(onClosed: () -> Unit) = IslandSheet(onClosed) { close ->
    MusicRow()
    BluetoothRows()
    BrightnessRow()
    VolumeRow()
    TimersRow(close)
    AppsRow(close)
    MemoryText()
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
internal fun AppPicker(exclude: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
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
