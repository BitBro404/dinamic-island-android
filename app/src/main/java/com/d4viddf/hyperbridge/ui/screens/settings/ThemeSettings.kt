package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.CapsuleSurface
import com.d4viddf.hyperbridge.service.capsule.CapsuleTheme
import com.d4viddf.hyperbridge.service.capsule.CapsuleTint
import com.d4viddf.hyperbridge.service.capsule.LocalCapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.MusicRest
import com.d4viddf.hyperbridge.service.capsule.SavedTheme
import com.d4viddf.hyperbridge.service.capsule.SavedThemes
import com.d4viddf.hyperbridge.service.capsule.accentOr
import com.d4viddf.hyperbridge.service.capsule.capsuleColor
import com.d4viddf.hyperbridge.service.capsule.halo
import com.d4viddf.hyperbridge.service.capsule.vividColor
import com.d4viddf.hyperbridge.service.capsule.withAppColorsOf
import kotlinx.coroutines.launch

/** Changes the whole look with one tap. */
@Composable
internal fun ThemeSettings(current: CapsuleStyle) {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val loaded by preferences.capsuleThemesFlow.collectAsState(initial = null)
    val saved = loaded ?: return
    var isSaving by remember { mutableStateOf(false) }
    var renamed by remember { mutableStateOf<SavedTheme?>(null) }
    var deleted by remember { mutableStateOf<SavedTheme?>(null) }
    val store = { new: SavedThemes -> scope.launch { preferences.setCapsuleThemes(new) }; Unit }
    val apply = { new: CapsuleStyle, previous: CapsuleStyle? ->
        scope.launch {
            preferences.setCapsuleThemes(saved.copy(previous = previous))
            preferences.setCapsuleStyle(new)
        }
        Unit
    }

    Hint(R.string.themes_desc)
    saved.previous?.let { previous ->
        OutlinedButton(onClick = { apply(previous, null) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.themes_undo)) }
    }
    CapsuleTheme.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { theme ->
                val style = theme.on(current)
                ThemeTile(stringResource(theme.labelRes), style, style == current, Modifier.weight(1f)) { apply(style, current) }
            }
        }
    }
    Text(stringResource(R.string.themes_own), style = MaterialTheme.typography.titleMedium)
    saved.themes.forEach { theme ->
        val style = theme.style.withAppColorsOf(current)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeTile(theme.name, style, style == current, Modifier.weight(1f)) { apply(style, current) }
            IconButton(onClick = { renamed = theme }) { Icon(Icons.Filled.Edit, stringResource(R.string.themes_rename)) }
            IconButton(onClick = { deleted = theme }) { Icon(Icons.Filled.Delete, stringResource(R.string.themes_delete)) }
        }
    }
    Button(onClick = { isSaving = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.themes_save)) }

    val names = saved.themes.map { it.name }
    if (isSaving) NameDialog(R.string.themes_save, "", names, onDismiss = { isSaving = false }) { name ->
        isSaving = false
        store(saved.copy(themes = saved.themes + SavedTheme(name, current)))
    }
    renamed?.let { theme ->
        NameDialog(R.string.themes_rename, theme.name, names - theme.name, onDismiss = { renamed = null }) { name ->
            renamed = null
            store(saved.copy(themes = saved.themes.map { if (it.name == theme.name) it.copy(name = name) else it }))
        }
    }
    deleted?.let { theme ->
        DeleteDialog(theme.name, onDismiss = { deleted = null }) {
            deleted = null
            store(saved.copy(themes = saved.themes.filter { it.name != theme.name }))
        }
    }
}

/** A capsule with that look, over its name. */
@Composable
private fun ThemeTile(name: String, style: CapsuleStyle, isChosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val cover = remember { sampleCover() }
    val coverAccent = remember { vividColor(cover) }
    val shape = RoundedCornerShape(20.dp)
    val edge = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier.clip(shape).border(if (isChosen) 2.dp else 1.dp, edge, shape).clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isChosen }.padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CompositionLocalProvider(LocalCapsuleStyle provides style) {
            val corner = TILE_HEIGHT / 2 * (style.corners / 100f)
            val light = style.accentOr(coverAccent) ?: Color.White
            val halo = if (style.halo == CapsuleStyle.Halo.OFF) Modifier else Modifier.halo(corner, light, style.haloStrength / 100f)
            CapsuleSurface(capsuleColor(style, CapsuleTint.MUSIC, cover), Modifier.size(132.dp, TILE_HEIGHT).then(halo), corner) {
                MusicRest(cover, isPlaying = false, TILE_HEIGHT, coverAccent)
            }
        }
        Spacer(Modifier.size(12.dp))
        Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** [taken] are the names that cannot be used again. */
@Composable
private fun NameDialog(title: Int, initial: String, taken: List<String>, onDismiss: () -> Unit, onName: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    val isTaken = name.trim() in taken
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            OutlinedTextField(
                name, onValueChange = { name = it.take(SavedThemes.MAX_NAME) }, singleLine = true, label = { Text(stringResource(R.string.look_name)) },
                isError = isTaken, supportingText = if (isTaken) ({ Text(stringResource(R.string.themes_taken)) }) else null
            )
        },
        confirmButton = {
            TextButton(onClick = { onName(name.trim()) }, enabled = name.isNotBlank() && !isTaken) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
internal fun DeleteDialog(name: String, onDismiss: () -> Unit, onDelete: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.look_delete_title, name)) },
    text = { Text(stringResource(R.string.look_delete_text)) },
    confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.remove)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
)

private val TILE_HEIGHT = 36.dp
