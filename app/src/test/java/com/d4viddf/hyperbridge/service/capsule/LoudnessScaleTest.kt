package com.d4viddf.hyperbridge.service.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoudnessScaleTest {
    @Test
    fun aCompressedSongStillMovesAtAnyVolume() {
        // Measured on the phone: 3 dB between the beats and the rest.
        listOf(-2300, -4300).forEach { loud ->
            val scale = LoudnessScale()
            val levels = (0 until 60).map { scale.next(if (it % 8 < 2) loud else loud - 300) }.takeLast(30)
            assertTrue("$levels", levels.max() > 0.85f)
            assertTrue("$levels", levels.min() < 0.45f)
        }
    }

    @Test
    fun aSteadySoundDoesNotJump() {
        val scale = LoudnessScale()
        val levels = (0 until 60).map { scale.next(-2300 + it % 2 * 20) }.takeLast(30)
        assertTrue("$levels", levels.max() - levels.min() < 0.15f)
    }

    @Test
    fun aLongSilenceMeansThereIsNothingToMeasure() {
        val scale = LoudnessScale()
        repeat(LoudnessScale.SILENT_READS - 1) { assertEquals(0f, scale.next(-9600), 0f) }
        assertTrue(scale.hasSignal)
        scale.next(-9600)
        assertFalse(scale.hasSignal)
        scale.next(-2000)
        assertTrue(scale.hasSignal)
    }
}
