package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.material.icons.outlined.ToggleOn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.ReminderPolicy
import com.d4viddf.hyperbridge.ui.components.ListOptionCard
import com.d4viddf.hyperbridge.ui.screens.theme.ShapeStyle
import com.d4viddf.hyperbridge.ui.screens.theme.getExpressiveShape
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import kotlinx.coroutines.launch

@Composable
fun GlobalSettingsScreen(
    onBack: () -> Unit,
    onNavSettingsClick: () -> Unit,
    onInlineReplyClick: () -> Unit,
    onIslandSettingsClick: () -> Unit,
    onEngineSettingsClick: () -> Unit,
    onDndSettingsClick: () -> Unit,
    onPermanentIslandClick: () -> Unit,
    onSmartActionsClick: () -> Unit,
    onDiscountKeywordsClick: () -> Unit = {},
    selectedItemKey: String? = null
) {

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.global_settings)) },
                navigationIcon = {
                    FilledTonalIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier
            .padding(padding)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
        ) {
            // Group 1: Engine, Island Behaviour, Do Not Disturb
            ListOptionCard(
                title = stringResource(R.string.engine),
                subtitle = stringResource(R.string.engine_desc),
                icon = Icons.Outlined.Memory,
                shape = getExpressiveShape(3, 0, ShapeStyle.Large),
                isSelected = selectedItemKey == "ENGINE_SETTINGS",
                onClick = onEngineSettingsClick
            )
            Spacer(Modifier.height(2.dp))
            ListOptionCard(
                title = stringResource(R.string.island_behavior_title),
                subtitle = stringResource(R.string.island_behavior_desc),
                icon = Icons.Outlined.DisplaySettings,
                shape = getExpressiveShape(3, 1, ShapeStyle.Large),
                isSelected = selectedItemKey == "ISLAND_SETTINGS",
                onClick = onIslandSettingsClick
            )
            Spacer(Modifier.height(2.dp))
            ListOptionCard(
                title = stringResource(R.string.dnd_mode_title),
                subtitle = stringResource(R.string.dnd_mode_desc),
                icon = Icons.Outlined.DoNotDisturbOn,
                shape = getExpressiveShape(3, 2, ShapeStyle.Large),
                isSelected = selectedItemKey == "DND_SETTINGS",
                onClick = onDndSettingsClick
            )
            Spacer(Modifier.height(16.dp))
            ReminderCard()
            Spacer(Modifier.height(16.dp))
            TransfersCard()
            Spacer(Modifier.height(16.dp))
            HotspotCard()
            Spacer(Modifier.height(16.dp))
            PanelTogglesCard()
            Spacer(Modifier.height(16.dp))

            // Group 2: Permanent Island, Smart Actions and discount keywords
            ListOptionCard(
                title = stringResource(R.string.permanent_island_title),
                subtitle = stringResource(R.string.permanent_island_desc),
                icon = Icons.Outlined.PushPin,
                shape = getExpressiveShape(3, 0, ShapeStyle.Large),
                isSelected = selectedItemKey == "PERMANENT_ISLAND",
                onClick = onPermanentIslandClick
            )
            Spacer(Modifier.height(2.dp))
            ListOptionCard(
                title = stringResource(R.string.smart_actions_title),
                subtitle = stringResource(R.string.smart_actions_desc),
                icon = Icons.Outlined.AutoAwesome,
                shape = getExpressiveShape(3, 1, ShapeStyle.Large),
                isSelected = selectedItemKey == "SMART_ACTIONS",
                onClick = onSmartActionsClick
            )
            Spacer(Modifier.height(2.dp))
            ListOptionCard(
                title = stringResource(R.string.discount_keywords_title),
                subtitle = stringResource(R.string.discount_keywords_desc),
                icon = Icons.Outlined.Sell,
                shape = getExpressiveShape(3, 2, ShapeStyle.Large),
                isSelected = selectedItemKey == "DISCOUNT_KEYWORDS",
                onClick = onDiscountKeywordsClick
            )
            Spacer(Modifier.height(16.dp))

            // Group 3: Navigation Design and Inline Reply
            ListOptionCard(
                title = stringResource(R.string.nav_layout_title),
                subtitle = stringResource(R.string.nav_layout_desc),
                icon = Icons.Outlined.Navigation,
                shape = getExpressiveShape(2, 0, ShapeStyle.Large),
                isSelected = selectedItemKey == "NAV_CUSTOMIZATION",
                onClick = onNavSettingsClick
            )
            Spacer(Modifier.height(2.dp))
            ListOptionCard(
                title = stringResource(R.string.inline_reply_title),
                subtitle = stringResource(R.string.customize_inline_reply),
                icon = Icons.Outlined.Edit,
                shape = getExpressiveShape(2, 1, ShapeStyle.Large),
                isSelected = selectedItemKey == "REPLY_CUSTOMIZATION",
                onClick = onInlineReplyClick
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TransfersCard() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val isOn by preferences.showTransfersFlow.collectAsState(initial = true)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        SettingsSwitchItem(
            icon = Icons.Outlined.Share,
            title = stringResource(R.string.notice_level_transfer),
            subtitle = stringResource(R.string.transfers_desc),
            checked = isOn,
            onCheckedChange = { scope.launch { preferences.setShowTransfers(it) } }
        )
    }
}

@Composable
private fun HotspotCard() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val isOn by preferences.hotspotIslandFlow.collectAsState(initial = true)
    val isMbps by preferences.hotspotMbpsFlow.collectAsState(initial = true)
    val isBlocks by preferences.hotspotBlocksFlow.collectAsState(initial = false)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        SettingsSwitchItem(
            icon = Icons.Outlined.WifiTethering,
            title = stringResource(R.string.system_toggle_hotspot),
            subtitle = stringResource(R.string.hotspot_desc),
            checked = isOn,
            onCheckedChange = { scope.launch { preferences.setHotspotIsland(it) } }
        )
        if (isOn) Row(Modifier.padding(start = 76.dp, end = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("kbps" to false, "Mbps" to true).forEach { (unit, option) ->
                FilterChip(
                    selected = option == isMbps,
                    onClick = { scope.launch { preferences.setHotspotMbps(option) } },
                    label = { Text(unit) }
                )
            }
        }
        if (isOn) Row(Modifier.padding(start = 76.dp, end = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.hotspot_look_graph to false, R.string.hotspot_look_blocks to true).forEach { (look, option) ->
                FilterChip(
                    selected = option == isBlocks,
                    onClick = { scope.launch { preferences.setHotspotBlocks(option) } },
                    label = { Text(stringResource(look)) }
                )
            }
        }
    }
}

@Composable
private fun PanelTogglesCard() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val isGrouped by preferences.panelTogglesGroupedFlow.collectAsState(initial = false)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        SettingsSwitchItem(
            icon = Icons.Outlined.ToggleOn,
            title = stringResource(R.string.panel_grouped_title),
            subtitle = stringResource(R.string.panel_grouped_desc),
            checked = isGrouped,
            onCheckedChange = { scope.launch { preferences.setPanelTogglesGrouped(it) } }
        )
    }
}

@Composable
private fun ReminderCard() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val minutes by preferences.reminderMinutesFlow.collectAsState(initial = 0)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp)
    ) {
        SettingsSwitchItem(
            icon = Icons.Outlined.NotificationsActive,
            title = stringResource(R.string.reminder_title),
            subtitle = stringResource(R.string.reminder_desc),
            checked = minutes > 0,
            onCheckedChange = { scope.launch { preferences.setReminderMinutes(if (it) ReminderPolicy.INTERVALS.first() else 0) } }
        )
        if (minutes > 0) Row(Modifier.padding(start = 76.dp, end = 20.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReminderPolicy.INTERVALS.forEach { option ->
                FilterChip(
                    selected = option == minutes,
                    onClick = { scope.launch { preferences.setReminderMinutes(option) } },
                    label = { Text(stringResource(R.string.reminder_minutes, option)) }
                )
            }
        }
    }
}

@Composable
fun SettingsSwitchItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GlobalSettingsScreenPreview() {
    HyperBridgeTheme {
        GlobalSettingsScreen(
            onBack = {},
            onNavSettingsClick = {},
            onInlineReplyClick = {},
            onIslandSettingsClick = {},
            onEngineSettingsClick = {},
            onDndSettingsClick = {},
            onPermanentIslandClick = {},
            onSmartActionsClick = {}
        )
    }
}
