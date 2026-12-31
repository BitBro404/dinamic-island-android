package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.OwnCard
import com.d4viddf.hyperbridge.ui.panel.AppPicker
import com.d4viddf.hyperbridge.ui.screens.theme.content.ColorPickerSetting
import kotlinx.coroutines.launch

/** Puts together the cards of the user. What is chosen shows in the preview, with working pieces. */
@Composable
internal fun CardSettings(cards: List<OwnCard>, index: Int, onChosen: (Int) -> Unit) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    var isDeleting by remember { mutableStateOf(false) }
    val newName = stringResource(R.string.cards_new_name, cards.size + 1)
    val change = { new: (OwnCard) -> OwnCard ->
        scope.launch { preferences.changeOwnCards { all -> all.mapIndexed { i, card -> if (i == index) new(card) else card } } }
        Unit
    }

    Hint(R.string.cards_desc)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cards.forEachIndexed { i, card -> FilterChip(i == index, onClick = { onChosen(i) }, label = { Text(card.name.ifBlank { "${i + 1}" }) }) }
        if (cards.size < OwnCard.MAX_CARDS) AssistChip(
            onClick = {
                val color = COLORS[cards.size % COLORS.size]
                scope.launch { preferences.changeOwnCards { it + OwnCard(newName, color) } }
                onChosen(cards.size)
            },
            label = { Text(stringResource(R.string.cards_add)) }, leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) }
        )
    }
    val card = cards.getOrNull(index) ?: return
    // Its own state: the stored one comes back late and would move the cursor.
    var name by remember(index, cards.size) { mutableStateOf(card.name) }
    OutlinedTextField(
        name, onValueChange = { new -> name = new.take(OwnCard.MAX_NAME); val text = name; change { it.copy(name = text) } },
        Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.look_name)) }
    )
    ColorPickerSetting(stringResource(R.string.cards_color), card.color, card.color, Color.White) { color -> change { it.copy(color = color) } }

    Text(stringResource(R.string.cards_pieces, card.pieces.size, OwnCard.MAX_PIECES), style = MaterialTheme.typography.titleSmall)
    Column {
        card.pieces.forEachIndexed { i, piece ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(piece.labelRes), Modifier.weight(1f))
                Tool(Icons.Filled.KeyboardArrowUp, R.string.cards_up, i > 0) { change { it.copy(pieces = it.pieces.moved(piece, -1)) } }
                Tool(Icons.Filled.KeyboardArrowDown, R.string.cards_down, i < card.pieces.lastIndex) { change { it.copy(pieces = it.pieces.moved(piece, 1)) } }
                Tool(Icons.Filled.Close, R.string.remove, card.pieces.size > 1) { change { it.copy(pieces = it.pieces - piece) } }
            }
        }
    }
    if (card.pieces.size < OwnCard.MAX_PIECES) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (OwnCard.Piece.entries - card.pieces.toSet()).forEach { piece ->
            AssistChip(
                onClick = { change { it.copy(pieces = it.pieces + piece) } }, label = { Text(stringResource(piece.labelRes)) },
                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) }
            )
        }
    }
    if (OwnCard.Piece.APPS in card.pieces) CardApps(card.apps) { apps -> change { it.copy(apps = apps) } }
    TextButton(onClick = { isDeleting = true }) { Text(stringResource(R.string.cards_delete)) }
    if (isDeleting) DeleteDialog(card.name, onDismiss = { isDeleting = false }) {
        isDeleting = false
        scope.launch { preferences.changeOwnCards { all -> all.filterIndexed { i, _ -> i != index } } }
    }
}

@Composable
private fun CardApps(apps: List<String>, onChange: (List<String>) -> Unit) {
    val context = LocalContext.current
    var isPicking by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(R.string.piece_apps), style = MaterialTheme.typography.titleSmall)
        apps.forEach { packageName ->
            val label = remember(packageName) {
                val packages = context.packageManager
                runCatching { packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString() }.getOrDefault(packageName)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Tool(Icons.Filled.Close, R.string.remove, true) { onChange(apps - packageName) }
            }
        }
        if (apps.size < OwnCard.MAX_APPS) TextButton(onClick = { isPicking = true }) { Text(stringResource(R.string.panel_add_app)) }
    }
    if (isPicking) AppPicker(apps, onDismiss = { isPicking = false }) {
        isPicking = false
        onChange(apps + it)
    }
}

@Composable
private fun Tool(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) =
    IconButton(onClick, enabled = enabled) { Icon(icon, stringResource(label)) }

/** The same list with [item] [by] places further, or as it was at the ends. */
internal fun <T> List<T>.moved(item: T, by: Int): List<T> {
    val from = indexOf(item)
    if (from < 0 || from + by !in indices) return this
    return toMutableList().apply { add(from + by, removeAt(from)) }
}

private val COLORS = listOf("#FF0A84FF", "#FFFF9500", "#FF34C759", "#FFFF375F", "#FFBF5AF2")
