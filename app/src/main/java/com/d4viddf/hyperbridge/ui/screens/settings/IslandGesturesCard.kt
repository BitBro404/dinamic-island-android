package com.d4viddf.hyperbridge.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.gesture.IslandAction
import com.d4viddf.hyperbridge.service.gesture.IslandGestureService
import com.d4viddf.hyperbridge.service.gesture.IslandTrigger
import com.d4viddf.hyperbridge.ui.panel.AppPicker
import kotlinx.coroutines.launch

@Composable
fun IslandGesturesCard(onOpenLook: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val taps by preferences.islandTapsFlow.collectAsState(initial = true)
    val ownCapsule by preferences.ownCapsuleFlow.collectAsState(initial = false)
    var isEnabled by remember { mutableStateOf(IslandGestureService.isEnabled(context)) }
    // The permission is changed in the system settings, so look again on return.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isEnabled = IslandGestureService.isEnabled(context) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.island_gestures_service), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.island_gestures_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!isEnabled) {
                Text(stringResource(R.string.island_gestures_permission), style = MaterialTheme.typography.bodySmall)
                Button(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                    Text(stringResource(R.string.island_gestures_enable))
                }
            }
            SwitchRow(R.string.capsule_title, R.string.capsule_desc, ownCapsule, isEnabled) { scope.launch { preferences.setOwnCapsule(it) } }
            if (ownCapsule) Button(onClick = onOpenLook, Modifier.fillMaxWidth()) { Text(stringResource(R.string.look_open)) }
            SwitchRow(R.string.island_taps_title, R.string.island_taps_desc, taps) { scope.launch { preferences.setIslandTaps(it) } }
            IslandTrigger.entries.filter { (taps || !it.isTap) && (ownCapsule || !it.needsCapsule) }.forEach { trigger ->
                key(trigger) {
                    val action by remember { preferences.gestureFlow(trigger) }.collectAsState(initial = null)
                    GestureRow(trigger.labelRes, action, withCapsule = ownCapsule) { scope.launch { preferences.setGesture(trigger, it) } }
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(title: Int, description: Int, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(
                stringResource(description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun GestureRow(title: Int, action: IslandAction?, withCapsule: Boolean, onChange: (IslandAction) -> Unit) {
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    var pickingApp by remember { mutableStateOf(false) }
    val appName = remember(action) {
        action?.app?.let { app ->
            runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(app, 0)).toString() } }.getOrDefault(app)
        }
    }

    Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { choosing = true }.padding(vertical = 8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        Text(
            appName ?: action?.let { stringResource(it.kind.labelRes) }.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text(stringResource(android.R.string.cancel)) } },
            title = { Text(stringResource(title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    IslandAction.Kind.entries.filter { withCapsule || !it.needsCapsule }.forEach { kind ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = kind == action?.kind, role = Role.RadioButton) {
                                    choosing = false
                                    if (kind == IslandAction.Kind.APP) pickingApp = true else onChange(IslandAction(kind))
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(selected = kind == action?.kind, onClick = null)
                            Text(stringResource(kind.labelRes))
                        }
                    }
                }
            }
        )
    }
    if (pickingApp) {
        AppPicker(exclude = emptyList(), onDismiss = { pickingApp = false }) { app ->
            pickingApp = false
            onChange(IslandAction(IslandAction.Kind.APP, app))
        }
    }
}
