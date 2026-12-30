package com.d4viddf.hyperbridge.ui.panel

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.AlertDialog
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
import com.d4viddf.hyperbridge.service.bluetooth.BluetoothIslandController
import com.d4viddf.hyperbridge.service.bluetooth.ConnectedBluetooth
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Grey = Color(0xFF8E8E93)
private val Tile = Color(0xFF1C1C1E)

/** Quick panel below the island: weather, brightness, volume, torch, apps and free memory. */
class PanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { HyperBridgeTheme(darkTheme = true) { Panel(onClose = ::finish) } }
    }

    // A panel left open behind another app would cover it on return.
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }
}

@Composable
private fun Panel(onClose: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose)
            .statusBarsPadding()
            .padding(12.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(36.dp))
                .background(Color.Black)
                // Swallows taps so only the outside closes the panel.
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val weather by WeatherSource.latest.collectAsState()
            weather?.let { WeatherRow(it) }
            BluetoothRows()
            BrightnessRow()
            VolumeRow()
            AppsRow(onClose)
            MemoryText()
        }
    }
}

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
    val devices by produceState(emptyList<ConnectedBluetooth>()) {
        while (true) {
            value = withContext(Dispatchers.IO) { BluetoothIslandController.connectedDevices(context) }
            delay(5_000)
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
    val memory by produceState(readMemory(context)) {
        while (true) {
            delay(2_000)
            value = readMemory(context)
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
