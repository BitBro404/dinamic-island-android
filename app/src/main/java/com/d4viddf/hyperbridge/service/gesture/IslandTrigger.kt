package com.d4viddf.hyperbridge.service.gesture

import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.gesture.IslandAction.Kind

/**
 * A gesture the user can give an action to. All but the long presses are only for the capsule of the
 * app: HyperOS keeps part of the taps on its own island. [key] is the name of the saved setting.
 */
enum class IslandTrigger(val labelRes: Int, val key: String, default: Kind, val isTap: Boolean, val needsCapsule: Boolean = true) {
    TAP(R.string.island_tap, "island_tap", Kind.OPEN_CARD, isTap = true),
    DOUBLE_TAP(R.string.island_double_tap, "island_double_tap", Kind.NONE, isTap = true),
    LONG_PRESS_LEFT(R.string.island_long_press_left, "island_long_press_left", Kind.WEATHER, isTap = true, needsCapsule = false),
    LONG_PRESS_RIGHT(R.string.island_long_press_right, "island_long_press_right", Kind.PANEL, isTap = true, needsCapsule = false),
    SWIPE_LEFT(R.string.island_swipe_left, "island_swipe_left", Kind.BROWSE, isTap = false),
    SWIPE_RIGHT(R.string.island_swipe_right, "island_swipe_right", Kind.BROWSE, isTap = false),
    SWIPE_UP(R.string.island_swipe_up, "island_swipe_up", Kind.HIDE, isTap = false),
    SWIPE_DOWN(R.string.island_swipe_down, "island_swipe_down", Kind.SHADE, isTap = false);

    val default = IslandAction(default)
}
