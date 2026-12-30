package com.d4viddf.hyperbridge.service.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceTimerTest {
    private fun json(type: Int, at: Long, current: Long, total: Long) =
        """{"protocol":1,"scene":"timer","timerType":$type,"timerWhen":$at,"timerSystemCurrent":$current,"timerTotal":$total}"""

    @Test
    fun runningCountdownReportsElapsedShare() {
        val timer = SourceTimer.resolve(json(-1, 240_000, 0, 240_000), 1, true, 0)
        assertTrue(timer.isCountdown)
        assertFalse(timer.isPaused)
        assertEquals(0, timer.percent(0))
        assertEquals(25, timer.percent(60_000))
        assertEquals(100, timer.percent(999_000))
        assertEquals(180_000, timer.shownMillis(60_000))
    }

    @Test
    fun pausedTimersStandStill() {
        val countdown = SourceTimer.resolve(json(-2, 240_000, 60_000, 240_000), 1, true, 0)
        assertEquals(25, countdown.percent(200_000))
        assertEquals(180_000, countdown.shownMillis(200_000))
        val stopwatch = SourceTimer.resolve(json(2, 1_000, 21_000, 0), 1, false, 0)
        assertTrue(stopwatch.isPaused)
        assertNull(stopwatch.percent(500_000))
        assertEquals(20_000, stopwatch.shownMillis(500_000))
    }

    @Test
    fun otherClockAppsFallBackToTheNotificationTime() {
        for (param in listOf(null, "", "{}", "not json", """{"timerType":-1}""")) {
            val timer = SourceTimer.resolve(param, 90_000, true, 30_000)
            assertTrue(timer.isCountdown)
            assertNull(timer.percent(30_000))
            assertEquals(60_000, timer.shownMillis(30_000))
        }
        assertFalse(SourceTimer.resolve(null, 10_000, true, 30_000).isCountdown)
    }

    @Test
    fun aPausedClockTimerIsStillATimer() {
        assertTrue(SourceTimer.isClockTimer("com.android.deskclock", json(-2, 240_000, 60_000, 240_000)))
        assertFalse(SourceTimer.isClockTimer("com.android.deskclock", null))
        assertFalse(SourceTimer.isClockTimer("com.android.soundrecorder", json(1, 1_000, 2_000, 0)))
    }

    @Test
    fun formatsLikeAClock() {
        assertEquals("00:20", formatClock(20_767))
        assertEquals("04:00", formatClock(240_000))
        assertEquals("1:01:05", formatClock(3_665_000))
        assertEquals("00:00", formatClock(-5))
    }

    @Test
    fun aBarInSecondsGivesTheTotalButABarOfSetsDoesNot() {
        assertEquals(90_000L, SourceTimer.totalFromProgress(max = 90, progress = 30, leftMillis = 60_999))
        assertEquals(null, SourceTimer.totalFromProgress(max = 12, progress = 5, leftMillis = 60_000))
        assertEquals(null, SourceTimer.totalFromProgress(max = 0, progress = 0, leftMillis = 0))
    }
}
