package com.d4viddf.hyperbridge.ui.panel

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.platform.LocalView
import com.d4viddf.hyperbridge.data.AppPreferences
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

private val Blue = Color(0xFF0A84FF)
private val Green = Color(0xFF34C759)
private val Yellow = Color(0xFFFFD60A)
private val Orange = Color(0xFFFF9F0A)
private val Purple = Color(0xFFA78BFA)
/** A switch that is off, on a tile. */
private val Off = Color(0xFF3A3A3C)
private const val READ_MS = 1_000L
/** What Do Not Disturb takes to tell that it is off. */
private const val SETTLE_MS = 400L

/** Black stands out on all of them. */
private fun accent(toggle: SystemToggle): Color = when (toggle) {
    SystemToggle.WIFI, SystemToggle.BLUETOOTH, SystemToggle.NFC, SystemToggle.LOCATION -> Blue
    SystemToggle.MOBILE_DATA, SystemToggle.HOTSPOT -> Green
    SystemToggle.BATTERY_SAVER, SystemToggle.AUTO_BRIGHTNESS -> Yellow
    SystemToggle.AIRPLANE_MODE, SystemToggle.RINGER -> Orange
    SystemToggle.DO_NOT_DISTURB -> Purple
}

/** The switches of the system: four wide ones and the rest round, as in the control center of Xiaomi, or all round in two groups. */
@Composable
internal fun TogglesGrid() {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val reader = remember { SystemToggleReader(context) }
    val isGrouped by remember { AppPreferences(context).panelTogglesGroupedFlow }.collectAsState(initial = false)
    var values by remember { mutableStateOf(emptyMap<SystemToggle, ToggleValue?>()) }
    var locked by remember { mutableStateOf(emptySet<SystemToggle>()) }
    suspend fun read() {
        val now = withContext(Dispatchers.IO) { SystemToggle.entries.associateWith(reader::value) }
        values = now
        locked = now.filter { (toggle, value) -> !context.allows(PanelToggles.needs(toggle, value)) }.keys
    }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                read()
                delay(READ_MS)
            }
        }
    }

    @Composable
    fun Modifier.toggle(toggle: SystemToggle, shape: Shape, color: Color): Modifier {
        val value = values[toggle]
        val name = stringResource(if (value == null) SystemToggleTranslator.nameRes(toggle) else SystemToggleTranslator.textRes(SystemToggleEvent(toggle, value)))
        val needsAccess = if (toggle in locked) ". " + stringResource(R.string.panel_toggle_locked) else ""
        return clip(shape)
            .background(color)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.panel_toggle_settings),
                onLongClick = { context.open(PanelToggles.settings(toggle)) },
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    // Shown at once; what the system says comes after.
                    if (PanelToggles.opens(toggle, value) == null && toggle !in locked) values = values + (toggle to PanelToggles.next(toggle, value))
                    scope.launch {
                        context.tap(toggle, value, reader)
                        read()
                    }
                }
            )
            .semantics { contentDescription = name + needsAccess }
    }

    fun color(toggle: SystemToggle, off: Color) = if (PanelToggles.isLit(values[toggle])) accent(toggle) else off

    @Composable
    fun ToggleIcon(toggle: SystemToggle) = Icon(
        painterResource(SystemToggleTranslator.iconRes(SystemToggleEvent(toggle, values[toggle] ?: ToggleValue.OFF))),
        contentDescription = null, Modifier.size(24.dp), tint = if (PanelToggles.isLit(values[toggle])) Color.Black else Color.White
    )

    // The name and the state are already in the description of the button.
    @Composable
    fun RoundLabel(text: Int, detail: String?) = Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(text), color = Color.White, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        detail?.let { Text(it, color = Soft, fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }

    /** Null is the torch, which is not a setting. */
    @Composable
    fun RowScope.Round(toggle: SystemToggle?, off: Color) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (toggle == null) {
                if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) return@Column
                TorchButton(off = off)
                RoundLabel(R.string.panel_torch, null)
                return@Column
            }
            Box(Modifier.size(48.dp).toggle(toggle, CircleShape, color(toggle, off)), contentAlignment = Alignment.Center) { ToggleIcon(toggle) }
            val name = if (toggle == SystemToggle.RINGER) SystemToggleTranslator.textRes(SystemToggleEvent(toggle, values[toggle] ?: ToggleValue.RING)) else shortName(toggle)
            val state = if (toggle in PanelToggles.BIG) stateText(toggle, values[toggle]) else null
            RoundLabel(name, if (toggle in locked) stringResource(R.string.panel_toggle_locked) else state)
        }
    }

    if (isGrouped) {
        listOf(PanelToggles.BIG, PanelToggles.ROUND + null).forEach { group ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Tile).padding(horizontal = 8.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                group.chunked(4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { Round(it, Off) } } }
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PanelToggles.BIG.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { toggle ->
                    Row(
                        Modifier.weight(1f).heightIn(min = 60.dp).toggle(toggle, RoundedCornerShape(24.dp), Tile).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(color(toggle, Off)), contentAlignment = Alignment.Center) { ToggleIcon(toggle) }
                        Column(Modifier.clearAndSetSemantics {}) {
                            Text(stringResource(shortName(toggle)), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            stateText(toggle, values[toggle])?.let { Text(it, color = Soft, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        (PanelToggles.ROUND + null).chunked(4).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { Round(it, Tile) } } }
    }
}

private val Soft = Color(0xFFAEAEB2)

private fun shortName(toggle: SystemToggle): Int = if (toggle == SystemToggle.HOTSPOT) R.string.panel_hotspot else SystemToggleTranslator.nameRes(toggle)

private fun Context.allows(access: PanelToggles.Access?): Boolean = when (access) {
    PanelToggles.Access.WRITE -> Settings.System.canWrite(this)
    PanelToggles.Access.POLICY -> getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
    null -> true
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
    val access = PanelToggles.needs(toggle, value)
    if (!allows(access)) return if (access == PanelToggles.Access.WRITE) ask(Settings.ACTION_MANAGE_WRITE_SETTINGS, R.string.panel_needs_write) else askForPolicy()
    if (toggle == SystemToggle.AUTO_BRIGHTNESS) {
        val mode = if (value == ToggleValue.ON) Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL else Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
        return
    }
    val notifications = getSystemService(NotificationManager::class.java)
    if (toggle == SystemToggle.RINGER) {
        val next = PanelToggles.nextRinger(value)
        val mode = when (next) {
            ToggleValue.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            ToggleValue.SILENT -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { getSystemService(AudioManager::class.java).ringerMode = mode }.onFailure { askForPolicy() }
        return
    }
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
