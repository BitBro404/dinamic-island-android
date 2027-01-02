package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle.AccentFrom
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle.Background
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle.CoverShape
import com.d4viddf.hyperbridge.service.capsule.CapsuleStyle.Halo
import com.d4viddf.hyperbridge.service.capsule.NoticeStyle.Buttons
import com.d4viddf.hyperbridge.service.capsule.NoticeStyle.Shows
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** Looks that come with the app. */
enum class CapsuleTheme(val labelRes: Int, val style: CapsuleStyle) {
    IPHONE(R.string.theme_iphone, CapsuleStyle(notices = NoticeStyle(badge = true, glow = 0))),
    EXPRESSIVE(
        R.string.theme_expressive, CapsuleStyle(
            background = Background.DYNAMIC, accentFrom = AccentFrom.DYNAMIC, wavy = true, cover = CoverShape.COOKIE, spins = true,
            playShape = CoverShape.FLOWER, halo = Halo.BRIEF, eventIcons = true,
            notices = NoticeStyle(icon = CoverShape.CLOVER, badge = true, buttons = Buttons.ALL, compactButtons = true, colorTitle = true)
        )
    ),
    NEON(
        R.string.theme_neon, CapsuleStyle(
            border = 1, borderColor = "#FF00E5FF", accentFrom = AccentFrom.CUSTOM, accentColor = "#FF00E5FF", halo = Halo.STEADY, haloStrength = 100,
            cover = CoverShape.CIRCLE, spins = true, eventIcons = true, speed = 130,
            notices = NoticeStyle(icon = CoverShape.CIRCLE, buttons = Buttons.OUTLINE, colorTitle = true, glow = 25)
        )
    ),
    GLASS(
        R.string.theme_glass, CapsuleStyle(
            background = Background.CUSTOM, customColor = "#FF2B3440", opacity = 75, border = 1, borderColor = "#66FFFFFF",
            accentFrom = AccentFrom.CUSTOM, accentColor = "#FFFFFFFF", speed = 80,
            notices = NoticeStyle(header = true, buttons = Buttons.SOFT)
        )
    ),
    RETRO(
        R.string.theme_retro, CapsuleStyle(
            corners = 25, background = Background.CUSTOM, customColor = "#FF241A10", border = 2, borderColor = "#FFFFB000",
            accentFrom = AccentFrom.CUSTOM, accentColor = "#FFFFB000", cover = CoverShape.SQUARE, playShape = CoverShape.SQUARE, speed = 200,
            notices = NoticeStyle(icon = CoverShape.SQUARE, buttons = Buttons.OUTLINE, colorTitle = true, header = true)
        )
    ),
    PASTEL(
        R.string.theme_pastel, CapsuleStyle(
            background = Background.CUSTOM, customColor = "#FFF6DDE8", accentFrom = AccentFrom.CUSTOM, accentColor = "#FF8B4F9F", wavy = true,
            cover = CoverShape.FLOWER, playShape = CoverShape.COOKIE, halo = Halo.BRIEF,
            notices = NoticeStyle(closedShows = Shows.PHOTO, icon = CoverShape.COOKIE, buttons = Buttons.ALL, compactButtons = true)
        )
    );

    /** The size and the place stay: they fit the camera of this phone, not a look. */
    fun on(current: CapsuleStyle): CapsuleStyle =
        style.copy(
            width = current.width, height = current.height, offsetX = current.offsetX, offsetY = current.offsetY,
            wideWidth = current.wideWidth, contracts = current.contracts, openWidth = current.openWidth, openX = current.openX, openY = current.openY
        ).withAppsOf(current)
}

/** The colors the user gave to each app, and what each one shows, belong to the app, not to a look. */
fun CapsuleStyle.withAppsOf(current: CapsuleStyle): CapsuleStyle = copy(sides = current.sides, notices = notices.copy(appColors = current.notices.appColors))

@Serializable
data class SavedTheme(val name: String, val style: CapsuleStyle)

/** The looks the user saved. Kept as one setting. */
@Serializable
data class SavedThemes(
    val themes: List<SavedTheme> = emptyList(),
    /** What there was before the last theme. */
    val previous: CapsuleStyle? = null
) {
    fun encode(): String = CapsuleStyle.json.encodeToString(this)

    companion object {
        const val MAX_NAME = 24

        fun decode(saved: String?): SavedThemes = saved?.let { runCatching { CapsuleStyle.json.decodeFromString<SavedThemes>(it) }.getOrNull() }
            ?.let { all -> SavedThemes(all.themes.map { it.copy(style = it.style.inRange()) }, all.previous?.inRange()) } ?: SavedThemes()
    }
}
