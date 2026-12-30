package com.d4viddf.hyperbridge.service.timer

import com.d4viddf.hyperbridge.service.NotificationLifecyclePolicy.isCurrentRemoval
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerRemovalTest {
    @Test
    fun aStoppedTimerStaysStoppedButARestartedOneShowsAgain() {
        assertTrue(isCurrentRemoval("clock", 1_000, "clock", 1_000))
        assertFalse(isCurrentRemoval("clock", 1_001, "clock", 1_000))
    }
}
