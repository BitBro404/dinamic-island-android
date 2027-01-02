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
    fun titleNamesTheExerciseAndThenTheSet() {
        assertEquals("Press · 80 kg × 8", OpenGym.title("Rest", "Up next: Press, 80 kg × 8", true))
        assertEquals("Press · Serie 2 · 82,5 kg × 8", OpenGym.title("Descanso", "A continuación: Press, Serie 2 · 82,5 kg × 8", true))
        assertEquals("only the last comma is not of the name", "Press, inclinado · 80 kg × 8", OpenGym.title("Rest", "Up next: Press, inclinado, 80 kg × 8", true))
        assertEquals("Press · 80 kg × 8", OpenGym.title("Press", "80 kg × 8", false))
        assertEquals("Plancha", OpenGym.title("Rest", "Up next: Plancha", true))
        assertEquals("a text it does not know stays whole", "Otra cosa, 3", OpenGym.title("Rest", "Otra cosa, 3", true))
        assertEquals("Rest", OpenGym.title("Rest", "", true))
    }
}
