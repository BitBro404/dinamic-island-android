package com.d4viddf.hyperbridge.ui.panel

import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Squared curve: eyes notice changes in the dark end far more than in the bright one. */
object BrightnessScale {
    private const val MIN = 1
    private const val MAX = 255

    fun toSetting(slider: Float): Int = (MIN + slider.coerceIn(0f, 1f).let { it * it } * (MAX - MIN)).roundToInt()

    fun toSlider(setting: Int): Float = sqrt((setting.coerceIn(MIN, MAX) - MIN) / (MAX - MIN).toFloat())
}
