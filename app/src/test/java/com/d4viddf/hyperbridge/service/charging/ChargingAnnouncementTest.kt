package com.d4viddf.hyperbridge.service.charging

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingAnnouncementTest {
    private val announcement = ChargingAnnouncement(visibleMs = 6_000)

    @Test
    fun showsBrieflyAfterPluggingInAndAgainOnTheNextPlug() {
        assertFalse(announcement.isVisible(plugged = false, now = 0))
        assertTrue(announcement.isVisible(plugged = true, now = 1_000))
        assertTrue(announcement.isVisible(plugged = true, now = 6_900))
        assertFalse(announcement.isVisible(plugged = true, now = 7_000))
        assertFalse(announcement.isVisible(plugged = true, now = 900_000))
        assertFalse(announcement.isVisible(plugged = false, now = 900_001))
        assertTrue(announcement.isVisible(plugged = true, now = 900_002))
    }
}
