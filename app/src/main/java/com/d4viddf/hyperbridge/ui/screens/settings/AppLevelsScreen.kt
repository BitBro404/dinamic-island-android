package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.NoticeLevel
import com.d4viddf.hyperbridge.util.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Who goes first on the capsule: the order of the levels, and the level of each app that is on. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLevelsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AppPreferences(context) }
    val enabled by preferences.allowedPackagesFlow.collectAsState(initial = null)
    val hidesAds by preferences.hideSocialAdsFlow.collectAsState(initial = true)
    val chosen by preferences.noticeLevelsFlow.collectAsState(initial = emptyMap())
    val order by preferences.noticeOrderFlow.collectAsState(initial = NoticeLevel.entries)
    /** Null while the names are read. */
    val apps by produceState<List<Pair<String, String>>?>(null, enabled) {
        val packageNames = enabled ?: return@produceState
        value = withContext(Dispatchers.IO) {
            val packages = context.packageManager
            packageNames.mapNotNull { name ->
                // One that was uninstalled has nothing to show.
                runCatching { name to packages.getApplicationLabel(packages.getApplicationInfo(name, 0)).toString() }.getOrNull()
            }.sortedBy { it.second.lowercase() }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_levels)) },
                navigationIcon = {
                    FilledTonalIconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                }
            )
        }
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item { Help(R.string.priorities_help) }
            items(order, key = { it.name }) { level ->
                PriorityRow(level, order, Modifier.animateItem()) { step -> scope.launch { preferences.moveNoticeLevel(level, step) } }
            }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.island_action_weather)) }, supportingContent = { Text(stringResource(R.string.priority_last)) })
                TextButton(onClick = { scope.launch { preferences.resetNoticeOrder() } }, Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.priorities_reset))
                }
                HorizontalDivider()
            }
            item { Help(R.string.app_levels_help) }
            item {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.hide_social_ads)) },
                    supportingContent = { Text(stringResource(R.string.hide_social_ads_desc)) },
                    trailingContent = { Switch(checked = hidesAds, onCheckedChange = null) },
                    modifier = Modifier.toggleable(hidesAds, role = Role.Switch) { scope.launch { preferences.setHideSocialAds(it) } }
                )
            }
            val shown = apps
            if (shown.isNullOrEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    if (shown == null) CircularProgressIndicator()
                    else Text(stringResource(R.string.no_active_bridges), color = MaterialTheme.colorScheme.error)
                }
            }
            items(shown.orEmpty(), key = { it.first }) { (packageName, label) ->
                AppLevelRow(packageName, label, chosen[packageName]) { scope.launch { preferences.setNoticeLevel(packageName, it) } }
            }
        }
    }
}

@Composable
private fun Help(text: Int) = Text(
    stringResource(text), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
)

/** [onMove] gets -1 to go up and 1 to go down. */
@Composable
private fun PriorityRow(level: NoticeLevel, order: List<NoticeLevel>, modifier: Modifier, onMove: (Int) -> Unit) {
    val name = levelName(level)
    val at = order.indexOf(level)
    ListItem(
        headlineContent = { Text(name) },
        supportingContent = if (level == NoticeLevel.CALL) ({ Text(stringResource(R.string.priority_first)) }) else null,
        trailingContent = if (level == NoticeLevel.CALL) null else ({
            Row {
                IconButton(onClick = { onMove(-1) }, enabled = at > 1) { Icon(Icons.Rounded.ArrowUpward, stringResource(R.string.priority_up, name)) }
                IconButton(onClick = { onMove(1) }, enabled = at < order.lastIndex) { Icon(Icons.Rounded.ArrowDownward, stringResource(R.string.priority_down, name)) }
            }
        }),
        modifier = modifier
    )
}

/** [chosen] is null while the app keeps its usual level. */
@Composable
private fun AppLevelRow(packageName: String, label: String, chosen: NoticeLevel?, onChoose: (NoticeLevel?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val usual = stringResource(R.string.app_level_usual, levelName(NoticeLevel.of(null, packageName)))
    Box {
        ListItem(
            headlineContent = { Text(label) },
            supportingContent = { Text(if (chosen == null) usual else levelName(chosen)) },
            leadingContent = { AppIconLoader(packageName, contentDescription = null) },
            modifier = Modifier.clickable { isOpen = true }
        )
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            (listOf(null) + NoticeLevel.choosable).forEach { level ->
                DropdownMenuItem(
                    text = { Text(if (level == null) usual else levelName(level)) },
                    onClick = {
                        isOpen = false
                        onChoose(level)
                    },
                    trailingIcon = { if (level == chosen) Icon(Icons.Filled.Check, stringResource(R.string.app_level_selected)) }
                )
            }
        }
    }
}

@Composable
private fun levelName(level: NoticeLevel): String = stringResource(level.labelRes)

@Composable
fun AppIconLoader(packageName: String, contentDescription: String?) {
    val context = LocalContext.current
    // Remember bitmap so it doesn't reload on every recomposition
    var iconBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(packageName) {
        withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                iconBitmap = drawable.toBitmap()
            } catch (_: Exception) { /* Ignore */ }
        }
    }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier.size(36.dp)
        )
    } else {
        Icon(
            imageVector = Icons.Default.Android,
            contentDescription = contentDescription,
            modifier = Modifier.size(36.dp),
            tint = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
