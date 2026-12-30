package com.d4viddf.hyperbridge.service.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenGymTest {
    private val app = "ch.duartesantos.opengym"

    @Test
    fun recognizesTheRestOverAlertOfEveryBuild() {
        assertTrue(OpenGym.isRestOver(app, "rest-over"))
        assertTrue(OpenGym.isRestOver("$app.offline", "rest-over-quiet"))
        assertFalse(OpenGym.isRestOver(app, "workout-card"))
        assertFalse(OpenGym.isRestOver("com.other", "rest-over"))
        assertFalse(OpenGym.isRestOver(app, null))
    }

    @Test
    fun readsThePausedClockOnlyFromOpenGym() {
        assertEquals(65_000L, OpenGym.pausedRestMillis(app, "Descanso 1:05"))
        assertNull(OpenGym.pausedRestMillis(app, "Press banca"))
        assertNull(OpenGym.pausedRestMillis("com.other", "Rest 1:05"))
        assertNull(OpenGym.pausedRestMillis(app, null))
    }

    @Test
    fun titleNamesTheSet() {
        assertEquals("Up next: Press, 80 kg × 8", OpenGym.title("Rest", "Up next: Press, 80 kg × 8", true))
        assertEquals("Press · 80 kg × 8", OpenGym.title("Press", "80 kg × 8", false))
        assertEquals("Rest", OpenGym.title("Rest", "", true))
    }
}
