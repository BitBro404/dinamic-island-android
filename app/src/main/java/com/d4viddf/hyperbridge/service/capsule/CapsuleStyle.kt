package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** How the capsule of the app looks. Saved as one setting, so a value this version does not know is ignored. */
@Serializable
data class CapsuleStyle(
    /** Percent of the screen width at rest. */
    val width: Int = 36,
    /** Percent of the height that just covers the empty island of HyperOS. */
    val height: Int = 100,
    val offsetX: Int = 0,
    val offsetY: Int = 0,
    /** Percent of a fully round end. */
    val corners: Int = 100,
    val border: Int = 0,
    val borderColor: String = "#FFFFFFFF",
    val opacity: Int = 100,
    val background: Background = Background.BLACK,
    val customColor: String = "#FF1C1C1E",
    /** By the name of the [Tint]. The ones left out use the [background]. */
    val tints: Map<String, String> = emptyMap(),
    val cover: CoverShape = CoverShape.ROUNDED,
    val spins: Boolean = false,
    /** Percent of the normal speed of the animations. */
    val speed: Int = 100,
    /** Of the button that plays and pauses. */
    val playShape: CoverShape = CoverShape.CIRCLE,
    /** Of the music and the progress. It only moves in an open card. */
    val wavy: Boolean = false,
    /** Of the bars, the buttons and the progress. */
    val accentFrom: AccentFrom = AccentFrom.CONTENT,
    val accentColor: String = "#FF0A84FF",
    val halo: Halo = Halo.OFF,
    /** Percent. */
    val haloStrength: Int = 60,
    /** Charging, Wi-Fi and the like as two icons instead of a text. */
    val eventIcons: Boolean = false,
    val notices: NoticeStyle = NoticeStyle(),
    /** With a text next to the camera. Null: a bit more than [width]. */
    val wideWidth: Int? = null,
    /** What arrives goes back to [width] after a moment. */
    val contracts: Boolean = true,
    /** Of the open card: percent of the normal width, and distance from its place in dp. */
    val openWidth: Int = 100,
    val openX: Int = 0,
    val openY: Int = 0,
    /** By package name or by the name of a [SideScope]. */
    val sides: Map<String, SidesStyle> = emptyMap()
) {
    enum class Background(val labelRes: Int) {
        BLACK(R.string.capsule_color_black),
        DYNAMIC(R.string.capsule_color_dynamic),
        COVER(R.string.capsule_color_cover),
        CUSTOM(R.string.capsule_color_custom)
    }

    enum class CoverShape(val labelRes: Int) {
        ROUNDED(R.string.capsule_cover_rounded),
        SQUARE(R.string.capsule_cover_square),
        CIRCLE(R.string.capsule_cover_circle),
        FLOWER(R.string.capsule_cover_flower),
        COOKIE(R.string.capsule_cover_cookie),
        CLOVER(R.string.capsule_cover_clover),
        DROP(R.string.capsule_cover_drop);

        /** The others look broken while they turn. */
        val canSpin: Boolean get() = this == CIRCLE || this == FLOWER || this == COOKIE || this == CLOVER
    }

    enum class AccentFrom(val labelRes: Int) {
        CONTENT(R.string.capsule_accent_content),
        DYNAMIC(R.string.capsule_color_dynamic),
        CUSTOM(R.string.capsule_color_custom)
    }

    /** The light around the closed capsule when a notice arrives. */
    enum class Halo(val labelRes: Int) {
        OFF(R.string.capsule_halo_off),
        BRIEF(R.string.capsule_halo_brief),
        STEADY(R.string.capsule_halo_steady)
    }

    /** Part of the screen width. An island with a text next to the camera needs more. */
    fun restWidth(isWide: Boolean): Float = (if (isWide) wideWidth ?: maxOf(width, minOf(width + 14, 52)) else width) / 100f

    /** Distance from the middle of a screen of [screen] dp that keeps the whole capsule on it. */
    fun restShift(screen: Float, isWide: Boolean): Float = shift(offsetX, screen, screen * restWidth(isWide))

    fun openWidth(screen: Float): Float = (screen - 24) * openWidth / 100

    fun openShift(screen: Float): Float = shift(openX, screen, openWidth(screen))

    private fun shift(wanted: Int, screen: Float, width: Float): Float = ((screen - width) / 2).coerceAtLeast(0f).let { wanted.toFloat().coerceIn(-it, it) }

    /** The bubble goes to the left when only there it fits. [room] is what it takes, with its gap. */
    fun isBubbleLeft(screen: Float, isWide: Boolean, room: Float): Boolean {
        val (left, right) = edges(screen, isWide)
        return right + room > screen && left - room >= 0
    }

    /** The left and the right of the capsule. */
    fun edges(screen: Float, isWide: Boolean): Pair<Float, Float> {
        val half = screen * restWidth(isWide) / 2
        val center = screen / 2 + restShift(screen, isWide)
        return center - half to center + half
    }

    /** Everything a closed capsule can take, narrow or wide, with its bubble. */
    fun touchEdges(screen: Float, room: Float): Pair<Float, Float> {
        val all = listOf(false, true).map { isWide ->
            val (left, right) = edges(screen, isWide)
            if (isBubbleLeft(screen, isWide, room)) left - room to right else left to right + room
        }
        return all.minOf { it.first }.coerceAtLeast(0f) to all.maxOf { it.second }.coerceAtMost(screen)
    }

    /** In the unit of [barHeight]. */
    fun restHeight(barHeight: Float): Float = barHeight * COVERING_HEIGHT * height / 100

    /** Without [offsetY]: a lower or taller capsule keeps the camera in its middle. */
    fun restTop(barHeight: Float): Float = ((barHeight - restHeight(barHeight)) / 2 - barHeight * CAMERA_RISE).coerceAtLeast(0f)

    /** Distance from the top edge of the closed capsule, and of the open card. */
    fun top(barHeight: Float): Float = (restTop(barHeight) + offsetY).coerceAtLeast(0f)
    fun openTop(barHeight: Float): Float = (top(barHeight) + openY).coerceAtLeast(0f)

    fun encode(): String = json.encodeToString(this)

    internal fun inRange() = copy(
        width = width.coerceIn(WIDTH), height = height.coerceIn(HEIGHT), offsetX = offsetX.coerceIn(OFFSET_X),
        offsetY = offsetY.coerceIn(OFFSET_Y), corners = corners.coerceIn(CORNERS), border = border.coerceIn(BORDER),
        opacity = opacity.coerceIn(OPACITY), speed = speed.coerceIn(SPEED), haloStrength = haloStrength.coerceIn(HALO), notices = notices.inRange(),
        wideWidth = wideWidth?.coerceIn(WIDTH), openWidth = openWidth.coerceIn(OPEN_WIDTH), openX = openX.coerceIn(OFFSET_X), openY = openY.coerceIn(OPEN_Y),
        sides = sides.mapValues { it.value.inRange() }
    )

    companion object {
        val WIDTH = 20..100
        val HEIGHT = 60..200
        val OFFSET_X = -150..150
        val OFFSET_Y = -20..60
        val OPEN_WIDTH = 60..100
        val OPEN_Y = -60..60
        val CORNERS = 0..100
        val BORDER = 0..4
        /** Lower than this, the text cannot be read over the status bar. */
        val OPACITY = 40..100
        val SPEED = 50..200
        val HALO = 20..100

        /** One pixel more than the empty island of HyperOS at each side, or its outline shows. */
        private const val COVERING_HEIGHT = 0.892f
        private const val CAMERA_RISE = 0.023f
        internal val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

        fun decode(saved: String?): CapsuleStyle =
            saved?.let { runCatching { json.decodeFromString<CapsuleStyle>(it).inRange() }.getOrNull() } ?: CapsuleStyle()
    }
}

/** What can have its own color. */
enum class CapsuleTint(val labelRes: Int) {
    WEATHER(R.string.island_action_weather),
    MUSIC(R.string.capsule_tint_music),
    MESSAGE(R.string.capsule_tint_message),
    CALL(R.string.capsule_tint_call),
    TIMER(R.string.capsule_tint_timer),
    CHARGING(R.string.capsule_tint_charging),
    PROGRESS(R.string.capsule_tint_progress);

    companion object {
        /** [type] is the kind of notification the app saw. What it does not say is read from the [content]. */
        fun of(type: String?, isCharging: Boolean, content: IslandContent): CapsuleTint? = when {
            isCharging -> CHARGING
            type == "MESSAGE" -> MESSAGE
            type == "CALL" -> CALL
            type == "TIMER" -> TIMER
            type == "DOWNLOAD" || type == "PROGRESS" || content.progress != null -> PROGRESS
            else -> null
        }
    }
}

/** A change of the system that two icons can tell. */
enum class CapsuleEvent {
    ON, OFF, CHARGING, HOTSPOT;

    companion object {
        const val TYPE_ON = "EVENT_ON"
        const val TYPE_OFF = "EVENT_OFF"
        const val TYPE_HOTSPOT = "HOTSPOT"

        fun of(type: String?, isCharging: Boolean): CapsuleEvent? = when {
            isCharging -> CHARGING
            type == TYPE_ON -> ON
            type == TYPE_OFF -> OFF
            type == TYPE_HOTSPOT -> HOTSPOT
            else -> null
        }
    }
}
