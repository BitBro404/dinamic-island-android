package com.d4viddf.hyperbridge.service.battery

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LowBatteryAlertsTest {
    private val alerts = LowBatteryAlerts()
    private fun level(value: Int, plugged: Boolean = false) = alerts.onLevel(value, plugged)

    @Test
    fun alertsOncePerThresholdWhileDischarging() {
        assertFalse(level(21))
        assertTrue(level(20))
        assertFalse(level(20))
        assertFalse(level(11))
        assertTrue(level(9)) // Skipped levels still count.
        assertFalse(level(8))
    }

    @Test
    fun startingLowOrChargingDoesNotAlert() {
        assertFalse(level(15))
        assertFalse(level(10, plugged = true))
        assertFalse(level(10))
    }

    @Test
    fun alertsAgainAfterRecharging() {
        level(21)
        assertTrue(level(20))
        assertFalse(level(60, plugged = true))
        assertTrue(level(20))
    }
}
