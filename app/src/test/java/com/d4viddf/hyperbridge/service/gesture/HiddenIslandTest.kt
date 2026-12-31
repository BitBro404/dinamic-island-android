package com.d4viddf.hyperbridge.service.gesture

import com.d4viddf.hyperbridge.models.NotificationType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenIslandTest {
    @Test
    fun aMessageReturnsOnlyWithNewContent() {
        val hidden = HiddenIsland(NotificationType.MESSAGE, "Ana", "hola")
        assertTrue(hidden.staysHidden(NotificationType.MESSAGE, "Ana", "hola"))
        assertFalse(hidden.staysHidden(NotificationType.MESSAGE, "Ana", "sigues ahi?"))
    }

    @Test
    fun musicReturnsWithAnotherSong() {
        val hidden = HiddenIsland(NotificationType.MEDIA, "Song", "0:10")
        assertTrue(hidden.staysHidden(NotificationType.MEDIA, "Song", "0:11"))
        assertFalse(hidden.staysHidden(NotificationType.MEDIA, "Another", "0:01"))
    }

    @Test
    fun aRunningTaskStaysHiddenWhileItChanges() {
        val hidden = HiddenIsland(NotificationType.TIMER, "Timer", "4:59")
        assertTrue(hidden.staysHidden(NotificationType.TIMER, "Timer 2", "4:58"))
        assertFalse(hidden.staysHidden(NotificationType.CALL, "Ana", "Incoming"))
    }
}
