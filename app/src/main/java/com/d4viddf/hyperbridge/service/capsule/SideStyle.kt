package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.R
import kotlinx.serialization.Serializable

/** What is at one side of the camera while the capsule is closed. */
@Serializable
data class SideStyle(
    val shows: Shows = Shows.AUTO,
    /** Name of a [CapsuleIcon], for [Shows.ICON]. */
    val icon: String = CapsuleIcon.FIRST,
    /** Of the icon and the text. Null leaves the ones of the capsule. */
    val color: String? = null,
    /** Percent. */
    val iconSize: Int = 100,
    val textSize: Int = 100,
    /** In dp, to the right and down. */
    val x: Int = 0,
    val y: Int = 0
) {
    enum class Shows(val labelRes: Int) {
        AUTO(R.string.side_auto),
        NOTHING(R.string.side_nothing),
        APP_ICON(R.string.side_app_icon),
        PICTURE(R.string.side_picture),
        ICON(R.string.side_icon),
        TEXT(R.string.side_text),
        TITLE(R.string.side_title),
        APP_NAME(R.string.side_app_name),
        TIME(R.string.side_time),
        PROGRESS(R.string.side_progress),
        HOUR(R.string.side_hour),
        BATTERY(R.string.side_battery)
    }

    internal fun inRange() = copy(
        iconSize = iconSize.coerceIn(SIZE), textSize = textSize.coerceIn(SIZE), x = x.coerceIn(X), y = y.coerceIn(Y),
        icon = if (icon in CapsuleIcon.byName) icon else CapsuleIcon.FIRST
    )

    companion object {
        val SIZE = 40..200
        val X = -150..150
        val Y = -30..30
    }
}

/** Null at a side means that it follows the more general one. */
@Serializable
data class SidesStyle(val left: SideStyle? = null, val right: SideStyle? = null) {
    internal fun inRange() = SidesStyle(left?.inRange(), right?.inRange())

    /** [auto]: what the capsule decides by itself. [text] is the one a side would show. */
    fun isWide(auto: Boolean, text: (SideStyle.Shows) -> String?): Boolean {
        val shows = listOf(left, right).map { it?.shows ?: SideStyle.Shows.AUTO }
        return auto && SideStyle.Shows.AUTO in shows || shows.any { (text(it)?.length ?: 0) > SHORT_TEXT }
    }

    companion object {
        /** The most letters that fit next to the camera at the normal width. */
        const val SHORT_TEXT = 4
    }
}

/** What the sides can be chosen for, besides a single app. Its name is the key; the one of an app is its package, which has dots. */
enum class SideScope(val labelRes: Int) {
    ALL(R.string.side_scope_all),
    MESSAGE(R.string.capsule_tint_message),
    CALL(R.string.capsule_tint_call),
    MUSIC(R.string.capsule_tint_music),
    WEATHER(R.string.island_action_weather),
    TIMER(R.string.capsule_tint_timer),
    CHARGING(R.string.capsule_tint_charging),
    PROGRESS(R.string.capsule_tint_progress),
    EVENT(R.string.look_events)
}

/** The app goes before the kind, and the kind before everything. Each side looks for its own. */
fun CapsuleStyle.sidesOf(scope: SideScope?, packageName: String?): SidesStyle {
    val found = listOf(packageName, scope?.name, SideScope.ALL.name).mapNotNull { sides[it] }
    return SidesStyle(found.firstNotNullOfOrNull { it.left }, found.firstNotNullOfOrNull { it.right })
}

/** [side] null lets it follow the more general one again. */
fun CapsuleStyle.withSide(key: String, isLeft: Boolean, side: SideStyle?): CapsuleStyle {
    val old = sides[key] ?: SidesStyle()
    val new = if (isLeft) old.copy(left = side) else old.copy(right = side)
    return copy(sides = if (new == SidesStyle()) sides - key else sides + (key to new))
}
