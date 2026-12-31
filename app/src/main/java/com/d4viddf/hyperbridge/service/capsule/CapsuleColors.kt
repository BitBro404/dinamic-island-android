package com.d4viddf.hyperbridge.service.capsule

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.palette.graphics.Palette
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import com.d4viddf.hyperbridge.ui.panel.Grey
import com.d4viddf.hyperbridge.ui.panel.Tile

/** The colors of what goes on the capsule, so it can be read on any background. */
internal class Ink(val main: Color, val soft: Color, val tile: Color, private val background: Color) {
    /** [color] moved towards [main] until it stands out from the background. Without one, as with a grey cover, [main]. */
    fun accent(color: Color?): Color {
        if (color == null) return main
        return (0..10).asSequence().map { lerp(color.copy(alpha = 1f), main, it / 10f) }
            .firstOrNull { contrast(it, background) >= MIN_CONTRAST } ?: main
    }

    companion object {
        /** Black and white have the same contrast on a background with this luminance. */
        private const val SAME_CONTRAST = 0.18f
        /** What WCAG asks for shapes that carry meaning. */
        private const val MIN_CONTRAST = 3f

        fun contrast(one: Color, other: Color): Float {
            val (dark, light) = listOf(one.luminance(), other.luminance()).sorted()
            return (light + 0.05f) / (dark + 0.05f)
        }

        fun on(background: Color): Ink {
            val opaque = background.copy(alpha = 1f)
            if (opaque == Color.Black) return Ink(Color.White, Grey, Tile, opaque)
            val main = if (opaque.luminance() > SAME_CONTRAST) Color.Black else Color.White
            return Ink(main, main.copy(alpha = 0.75f), main.copy(alpha = 0.16f), opaque)
        }
    }
}

internal val LocalInk = staticCompositionLocalOf { Ink.on(Color.Black) }
internal val LocalCapsuleStyle = staticCompositionLocalOf { CapsuleStyle() }

/** [cover] is only given for music. */
@Composable
internal fun capsuleColor(style: CapsuleStyle, tint: CapsuleTint?, cover: Bitmap?): Color {
    val context = LocalContext.current
    val fromCover = remember(cover, style.background) {
        cover?.takeIf { style.background == CapsuleStyle.Background.COVER }?.let(::darkAverage)
    }
    val own = style.tints[tint?.name]
    val color = when {
        own != null -> safeParseColorFallback(own, Color.Black)
        style.background == CapsuleStyle.Background.DYNAMIC -> Color(context.getColor(android.R.color.system_accent1_800))
        style.background == CapsuleStyle.Background.COVER -> fromCover ?: Color.Black
        style.background == CapsuleStyle.Background.CUSTOM -> safeParseColorFallback(style.customColor, Color.Black)
        else -> Color.Black
    }
    return color.copy(alpha = style.opacity / 100f)
}

/** The light at the bottom of an open card. Only on the black background: a color the user chose stays as it is. */
internal fun capsuleGlow(style: CapsuleStyle, tint: CapsuleTint?, accent: Color?): Color =
    if (accent == null || style.background != CapsuleStyle.Background.BLACK || style.tints[tint?.name] != null) Color.Transparent
    else accent.copy(alpha = GLOW * style.opacity / 100f)

/** The liveliest color of the cover. Null when it has none. */
internal fun vividColor(cover: Bitmap): Color? = runCatching {
    val palette = Palette.from(cover).generate()
    (palette.vibrantSwatch ?: palette.lightVibrantSwatch ?: palette.darkVibrantSwatch)?.let { Color(it.rgb) }
}.getOrNull()

/** The average color of the cover, dark enough for white text. */
private fun darkAverage(cover: Bitmap): Color? = runCatching {
    val small = cover.copy(Bitmap.Config.ARGB_8888, false).scale(SAMPLE_PX, SAMPLE_PX)
    val pixels = (0 until SAMPLE_PX * SAMPLE_PX).map { small[it % SAMPLE_PX, it / SAMPLE_PX] }
    fun average(shift: Int) = pixels.sumOf { it shr shift and 0xFF } / pixels.size
    val hsl = FloatArray(3)
    ColorUtils.RGBToHSL(average(16), average(8), average(0), hsl)
    hsl[2] = hsl[2].coerceAtMost(MAX_LIGHTNESS)
    Color(ColorUtils.HSLToColor(hsl))
}.getOrNull()

private const val GLOW = 0.35f
private const val SAMPLE_PX = 12
private const val MAX_LIGHTNESS = 0.24f
