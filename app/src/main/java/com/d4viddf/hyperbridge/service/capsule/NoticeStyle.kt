package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.ui.graphics.Color
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.safeParseColorFallback
import kotlinx.serialization.Serializable

/** How the notices look on the capsule, closed and open. The defaults are how they looked before this could be chosen. */
@Serializable
data class NoticeStyle(
    /** Sizes are a percent of the normal one. */
    val closedText: Int = 100,
    val closedIcon: Int = 100,
    val closedShows: Shows = Shows.BOTH,
    /** A text that does not fit moves once instead of being cut. */
    val scrolls: Boolean = false,
    val icon: CapsuleStyle.CoverShape = CapsuleStyle.CoverShape.ROUNDED,
    val openText: Int = 100,
    val openIcon: Int = 100,
    /** The most lines a message takes. */
    val lines: Int = 2,
    /** The icon of the app over the picture. */
    val badge: Boolean = false,
    /** The name of the app and the time. */
    val header: Boolean = false,
    /** Percent of color at the bottom of the card. */
    val glow: Int = 35,
    val buttons: Buttons = Buttons.FILLED,
    /** Small ones at the right instead of the whole width. */
    val compactButtons: Boolean = false,
    val colorTitle: Boolean = false,
    /** How long a new notice opens by itself; 0 leaves it closed until it is tapped. */
    val seconds: Int = 0,
    val color: ColorFrom = ColorFrom.NOTICE,
    /** By package name. They go before everything else. */
    val appColors: Map<String, String> = emptyMap()
) {
    enum class Shows(val labelRes: Int) {
        BOTH(R.string.notice_shows_both),
        ICON(R.string.notice_shows_icon),
        TEXT(R.string.notice_shows_text),
        /** The icon of the app at the left and the picture of the sender at the right. */
        PHOTO(R.string.notice_shows_photo)
    }

    enum class Buttons(val labelRes: Int) {
        FILLED(R.string.notice_buttons_filled),
        ALL(R.string.notice_buttons_all),
        SOFT(R.string.notice_buttons_soft),
        OUTLINE(R.string.notice_buttons_outline)
    }

    enum class ColorFrom(val labelRes: Int) {
        NOTICE(R.string.notice_color_notice),
        APP(R.string.notice_color_app)
    }

    /** [asked] is what the notice wants. A call opens anyway: its buttons are how it is answered. */
    fun openSeconds(asked: Int, isCall: Boolean): Int = if (asked == 0 || seconds == 0 && isCall) asked else seconds

    /** Null when nothing gives it a color. */
    fun accent(packageName: String?, notice: Color?, app: Color?): Color? =
        appColors[packageName]?.let { safeParseColorFallback(it, Color.White) } ?: if (color == ColorFrom.APP) app ?: notice else notice

    internal fun inRange() = copy(
        closedText = closedText.coerceIn(CLOSED_TEXT), closedIcon = closedIcon.coerceIn(CLOSED_ICON),
        openText = openText.coerceIn(OPEN_TEXT), openIcon = openIcon.coerceIn(OPEN_ICON),
        lines = lines.coerceIn(LINES), glow = glow.coerceIn(GLOW), seconds = seconds.coerceIn(SECONDS)
    )

    companion object {
        val CLOSED_TEXT = 80..130
        val CLOSED_ICON = 70..120
        val OPEN_TEXT = 80..140
        val OPEN_ICON = 70..150
        val LINES = 1..6
        val GLOW = 0..60
        val SECONDS = 0..15
    }
}
