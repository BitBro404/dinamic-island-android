package com.d4viddf.hyperbridge.ui.panel

import org.junit.Assert.assertEquals
import org.junit.Test

class BrightnessScaleTest {
    @Test
    fun staysInRangeAndRoundTrips() {
        assertEquals(1, BrightnessScale.toSetting(-1f))
        assertEquals(255, BrightnessScale.toSetting(2f))
        for (setting in 1..255) assertEquals(setting, BrightnessScale.toSetting(BrightnessScale.toSlider(setting)))
        assertEquals(1f, BrightnessScale.toSlider(4000), 0f)
    }
}
