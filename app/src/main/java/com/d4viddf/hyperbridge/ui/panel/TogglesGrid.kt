package com.d4viddf.hyperbridge.ui.panel

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.hotspot.HotspotIsland
import com.d4viddf.hyperbridge.service.systemtoggles.PanelToggles
import com.d4viddf.hyperbridge.service.systemtoggles.SystemToggle
import com.d4viddf.hyperbridge.service.systemtoggles.SystemToggleEvent
import com.d4viddf.hyperbridge.service.systemtoggles.SystemToggleReader
import com.d4viddf.hyperbridge.service.systemtoggles.ToggleValue
import com.d4viddf.hyperbridge.service.translators.SystemToggleTranslator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** White on it has a contrast of 5. */
private val Lit = Color(0xFF0067D6)
private const val READ_MS = 1_000L
/** What Do Not Disturb takes to tell that it is off. */
private const val SETTLE_MS = 400L

/** The switches of the system, as in the control center of Xiaomi: four big ones and the rest round. */
@Composable
internal fun TogglesGrid() {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val reader = remember { SystemToggleReader(context) }
    var values by remember { mutableStateOf(emptyMap<SystemToggle, ToggleValue?>()) }
    suspend fun read() { values = withContext(Dispatchers.IO) { SystemToggle.entries.associateWith(reader::value) } }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                read()
                delay(READ_MS)
            }
        }
    }

    @Composable
    fun Modifier.toggle(toggle: SystemToggle, shape: Shape): Modifier {
        val value = values[toggle]
        val name = stringResource(if (value == null) SystemToggleTranslator.nameRes(toggle) else SystemToggleTranslator.textRes(SystemToggleEvent(toggle, value)))
        return clip(shape)
            .background(if (PanelToggles.isLit(value)) Lit else Tile)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.panel_toggle_settings),
                onLongClick = { context.open(PanelToggles.settings(toggle)) },
                onClick = {
                    scope.launch {
                        context.tap(toggle, value, reader)
                        read()
                    }
                }
            )
            .semantics { contentDescription = name }
    }

    @Composable
    fun ToggleIcon(toggle: SystemToggle) = Icon(
        painterResource(SystemToggleTranslator.iconRes(SystemToggleEvent(toggle, values[toggle] ?: ToggleValue.OFF))),
        contentDescription = null, Modifier.size(24.dp), tint = Color.White
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PanelToggles.BIG.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { toggle ->
                    Row(
                        Modifier.weight(1f).heightIn(min = 60.dp).toggle(toggle, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleIcon(toggle)
                        // The name and the state are already in the description of the button.
                        Column(Modifier.clearAndSetSemantics {}) {
                            val name = if (toggle == SystemToggle.HOTSPOT) R.string.panel_hotspot else SystemToggleTranslator.nameRes(toggle)
                            Text(stringResource(name), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            stateText(toggle, values[toggle])?.let { Text(it, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Null is the torch, which is not a setting.
        (PanelToggles.ROUND + null).chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { toggle ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (toggle != null) Box(Modifier.size(48.dp).toggle(toggle, CircleShape), contentAlignment = Alignment.Center) { ToggleIcon(toggle) }
                        else if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) return@Column
                        else TorchButton(Lit)
                        val name = when (toggle) {
                            null -> R.string.panel_torch
                            SystemToggle.RINGER -> SystemToggleTranslator.textRes(SystemToggleEvent(toggle, values[toggle] ?: ToggleValue.RING))
                            else -> SystemToggleTranslator.nameRes(toggle)
                        }
                        Text(
                            stringResource(name), Modifier.clearAndSetSemantics {}, color = Color.White, fontSize = 11.sp, lineHeight = 13.sp,
                            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun stateText(toggle: SystemToggle, value: ToggleValue?): String? {
    val islands by CapsuleIslands.state.collectAsState()
    if (value == null) return null
    val devices = if (toggle == SystemToggle.HOTSPOT && value == ToggleValue.ON) islands.islands.firstOrNull { it.id == HotspotIsland.NOTIFICATION_ID }?.content?.detail else null
    return devices ?: stringResource(if (value == ToggleValue.ON) R.string.panel_toggle_on else R.string.panel_toggle_off)
}

/** Changes [toggle], or opens what does it. Asks for a permission only when it is needed. */
private suspend fun Context.tap(toggle: SystemToggle, value: ToggleValue?, reader: SystemToggleReader) {
    PanelToggles.opens(toggle, value)?.let { return open(it, fallback = PanelToggles.settings(toggle)) }
    if (toggle == SystemToggle.AUTO_BRIGHTNESS) {
        if (!Settings.System.canWrite(this)) return ask(Settings.ACTION_MANAGE_WRITE_SETTINGS, R.string.panel_needs_write)
        val mode = if (value == ToggleValue.ON) Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL else Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
        return
    }
    val notifications = getSystemService(NotificationManager::class.java)
    if (toggle == SystemToggle.RINGER) {
        val next = PanelToggles.nextRinger(value)
        // Silence goes in and out through Do Not Disturb.
        if (ToggleValue.SILENT in listOf(value, next) && !notifications.isNotificationPolicyAccessGranted) return askForPolicy()
        val mode = when (next) {
            ToggleValue.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            ToggleValue.SILENT -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { getSystemService(AudioManager::class.java).ringerMode = mode }.onFailure { askForPolicy() }
        return
    }
    if (!notifications.isNotificationPolicyAccessGranted) return askForPolicy()
    val wanted = if (value == ToggleValue.ON) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
    notifications.setInterruptionFilter(wanted)
    delay(SETTLE_MS)
    // Android only lets an app turn off what it turned on itself.
    if (reader.value(toggle) == value) open(PanelToggles.settings(toggle))
}

private fun Context.askForPolicy() = ask(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, R.string.panel_needs_policy)

private fun Context.ask(action: String, reason: Int) {
    Toast.makeText(this, reason, Toast.LENGTH_LONG).show()
    val intent = screen(action)
    if (action == Settings.ACTION_MANAGE_WRITE_SETTINGS) intent.data = "package:$packageName".toUri()
    runCatching { startActivity(intent) }
}

/** With the settings already open, Android would only bring back the page that was there. The small windows go over what is there. */
private fun screen(action: String) = Intent(action).apply {
    if (action.endsWith("_SETTINGS")) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
}

private fun Context.open(action: String, fallback: String = Settings.ACTION_SETTINGS) {
    runCatching { startActivity(screen(action)) }.recoverCatching { startActivity(screen(fallback)) }
}
