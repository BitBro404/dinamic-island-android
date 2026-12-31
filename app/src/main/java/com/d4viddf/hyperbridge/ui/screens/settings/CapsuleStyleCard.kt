package com.d4viddf.hyperbridge.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.Bars
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.CapsuleSurface
import com.d4viddf.hyperbridge.service.capsule.CapsuleTint
import com.d4viddf.hyperbridge.service.capsule.Cover
import com.d4viddf.hyperbridge.service.capsule.LocalCapsuleStyle
import com.d4viddf.hyperbridge.service.capsule.LocalInk
import com.d4viddf.hyperbridge.service.capsule.MusicRest
import com.d4viddf.hyperbridge.service.capsule.capsuleColor
import com.d4viddf.hyperbridge.ui.screens.theme.content.ColorPickerSetting
import kotlinx.coroutines.launch

/** Only shown while the capsule of the app is on. */
@Composable
fun CapsuleStyleCard() {
    val context = LocalContext.current
    val preferences = remember { AppPreferences(context) }
    val scope = rememberCoroutineScope()
    val ownCapsule by preferences.ownCapsuleFlow.collectAsState(initial = false)
    val saved by preferences.capsuleStyleFlow.collectAsState(initial = null)
    /** What a slider shows before the finger lets go; every step would be a write to the database. */
    var moving by remember(saved) { mutableStateOf<CapsuleStyle?>(null) }
    val current = saved
    if (!ownCapsule || current == null) return
    val style = moving ?: current
    val save = { new: CapsuleStyle -> scope.launch { preferences.setCapsuleStyle(new) }; Unit }

    @Composable
    fun Setting(title: Int, value: Int, range: IntRange, unit: String, change: (Int) -> CapsuleStyle) {
        val label = stringResource(title)
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Text("$value$unit", style = MaterialTheme.typography.bodyMedium)
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { moving = change(Math.round(it)) },
                onValueChangeFinished = { moving?.let(save) },
                valueRange = range.first.toFloat()..range.last.toFloat(),
                modifier = Modifier.semantics { contentDescription = label }
            )
        }
    }

    Spacer(Modifier.height(24.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.capsule_style_title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.capsule_style_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Preview(style)
            Setting(R.string.capsule_style_width, style.width, CapsuleStyle.WIDTH, " %") { style.copy(width = it) }
            Setting(R.string.capsule_style_height, style.height, CapsuleStyle.HEIGHT, " %") { style.copy(height = it) }
            Setting(R.string.capsule_style_x, style.offsetX, CapsuleStyle.OFFSET_X, " dp") { style.copy(offsetX = it) }
            Setting(R.string.capsule_style_y, style.offsetY, CapsuleStyle.OFFSET_Y, " dp") { style.copy(offsetY = it) }
            Setting(R.string.capsule_style_corners, style.corners, CapsuleStyle.CORNERS, " %") { style.copy(corners = it) }
            Setting(R.string.capsule_style_border, style.border, CapsuleStyle.BORDER, " dp") { style.copy(border = it) }
            if (style.border > 0) {
                ColorPickerSetting(stringResource(R.string.capsule_style_border_color), style.borderColor, style.borderColor, Color.White) {
                    save(style.copy(borderColor = it))
                }
            }
            Setting(R.string.capsule_style_opacity, style.opacity, CapsuleStyle.OPACITY, " %") { style.copy(opacity = it) }
            Setting(R.string.capsule_style_speed, style.speed, CapsuleStyle.SPEED, " %") { style.copy(speed = it) }

            Choice(R.string.capsule_style_color, CapsuleStyle.Background.entries, style.background, { it.labelRes }) { save(style.copy(background = it)) }
            if (style.background == CapsuleStyle.Background.CUSTOM) {
                ColorPickerSetting(stringResource(R.string.capsule_color_custom), style.customColor, style.customColor, Color.Black) {
                    save(style.copy(customColor = it))
                }
            }
            Text(stringResource(R.string.capsule_style_tints), style = MaterialTheme.typography.titleSmall)
            Column {
                CapsuleTint.entries.forEach { tint ->
                    val own = style.tints[tint.name]
                    ColorPickerSetting(
                        title = stringResource(tint.labelRes),
                        subtitle = stringResource(if (own == null) R.string.capsule_style_tint_none else R.string.capsule_style_tint_own),
                        colorHex = own,
                        defaultColor = capsuleColor(style, null, null).copy(alpha = 1f),
                        onReset = { save(style.copy(tints = style.tints - tint.name)) }
                    ) { save(style.copy(tints = style.tints + (tint.name to it))) }
                }
            }
            Choice(R.string.capsule_style_cover, CapsuleStyle.CoverShape.entries, style.cover, { it.labelRes }) { save(style.copy(cover = it)) }
            SwitchRow(
                R.string.capsule_style_spin, R.string.capsule_style_spin_desc, style.spins,
                enabled = style.cover == CapsuleStyle.CoverShape.CIRCLE
            ) { save(style.copy(spins = it)) }
            TextButton(onClick = { save(CapsuleStyle()) }, enabled = style != CapsuleStyle()) {
                Text(stringResource(R.string.capsule_style_reset))
            }
        }
    }
}

@Composable
private fun <T> Choice(title: Int, options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(stringResource(label(option))) })
            }
        }
    }
}

/** A capsule at rest and a card, drawn by the same code as the real ones. */
@Composable
private fun Preview(style: CapsuleStyle) = CompositionLocalProvider(LocalCapsuleStyle provides style) {
    val color = capsuleColor(style, CapsuleTint.MUSIC, null)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(196.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val rest = style.restHeight(PREVIEW_BAR.value).dp
        CapsuleSurface(
            color,
            Modifier
                .align(Alignment.TopCenter)
                .offset(x = style.offsetX.dp, y = style.restTop(PREVIEW_BAR.value).dp + style.offsetY.dp)
                .size(maxWidth * style.restWidth(isWide = false), rest),
            corner = rest / 2 * (style.corners / 100f)
        ) { MusicRest(null, isPlaying = false, rest) }
        CapsuleSurface(
            color, Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().height(100.dp), corner = 36.dp * (style.corners / 100f)
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                Cover(null, 64.dp, corner = 14.dp, isSpinning = true)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.capsule_preview_song), color = LocalInk.current.main, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.capsule_preview_artist), color = LocalInk.current.soft, fontSize = 14.sp)
                }
                Box { Bars(isPlaying = true, Modifier.width(22.dp).height(20.dp)) }
            }
        }
    }
}

private val PREVIEW_BAR = 40.dp
