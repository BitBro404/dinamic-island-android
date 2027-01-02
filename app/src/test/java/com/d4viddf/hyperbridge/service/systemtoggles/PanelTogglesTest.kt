package com.d4viddf.hyperbridge.service.systemtoggles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PanelTogglesTest {
    @Test
    fun everyToggleHasItsPlaceOnce() {
        assertEquals(SystemToggle.entries.toSet(), (PanelToggles.BIG + PanelToggles.ROUND).toSet())
        assertEquals(SystemToggle.entries.size, (PanelToggles.BIG + PanelToggles.ROUND).size)
    }

    @Test
    fun aTapChangesWhatAndroidAllowsAndOpensTheRest() {
        val direct = setOf(SystemToggle.RINGER, SystemToggle.DO_NOT_DISTURB, SystemToggle.AUTO_BRIGHTNESS)
        SystemToggle.entries.forEach { toggle ->
            listOf(ToggleValue.ON, ToggleValue.OFF, null).forEach { value ->
                val opens = PanelToggles.opens(toggle, value)
                if (toggle in direct) assertNull(toggle.name, opens) else assertNotNull(toggle.name, opens)
            }
            assertNotNull("a long press always has its settings", PanelToggles.settings(toggle))
        }
        assertEquals("android.settings.panel.action.WIFI", PanelToggles.opens(SystemToggle.WIFI, ToggleValue.ON))
        assertEquals("android.settings.panel.action.NFC", PanelToggles.opens(SystemToggle.NFC, ToggleValue.OFF))
    }

    @Test
    fun androidOnlyAsksToTurnBluetoothOn() {
        assertEquals("android.bluetooth.adapter.action.REQUEST_ENABLE", PanelToggles.opens(SystemToggle.BLUETOOTH, ToggleValue.OFF))
        assertEquals("android.settings.BLUETOOTH_SETTINGS", PanelToggles.opens(SystemToggle.BLUETOOTH, ToggleValue.ON))
        assertEquals("android.settings.BLUETOOTH_SETTINGS", PanelToggles.opens(SystemToggle.BLUETOOTH, null))
    }

    @Test
    fun theSoundGoesAroundItsThreeModes() {
        assertEquals(ToggleValue.VIBRATE, PanelToggles.nextRinger(ToggleValue.RING))
        assertEquals(ToggleValue.SILENT, PanelToggles.nextRinger(ToggleValue.VIBRATE))
        assertEquals(ToggleValue.RING, PanelToggles.nextRinger(ToggleValue.SILENT))
        assertEquals(ToggleValue.RING, PanelToggles.nextRinger(null))
    }

    @Test
    fun onlyWhatIsOnIsLit() {
        listOf(ToggleValue.ON, ToggleValue.RING).forEach { assertTrue(it.name, PanelToggles.isLit(it)) }
        listOf(ToggleValue.OFF, ToggleValue.SILENT, ToggleValue.VIBRATE, null).forEach { assertFalse("$it", PanelToggles.isLit(it)) }
    }

    @Test
    fun aTapShowsWhatComesNextBeforeTheSystemTells() {
        assertEquals(ToggleValue.OFF, PanelToggles.next(SystemToggle.DO_NOT_DISTURB, ToggleValue.ON))
        assertEquals(ToggleValue.ON, PanelToggles.next(SystemToggle.AUTO_BRIGHTNESS, ToggleValue.OFF))
        assertEquals(ToggleValue.VIBRATE, PanelToggles.next(SystemToggle.RINGER, ToggleValue.RING))
    }

    @Test
    fun onlyWhatTheAppChangesByItselfNeedsAPermission() {
        fun needs(toggle: SystemToggle, value: ToggleValue?) = PanelToggles.needs(toggle, value)
        assertEquals(PanelToggles.Access.WRITE, needs(SystemToggle.AUTO_BRIGHTNESS, ToggleValue.ON))
        assertEquals(PanelToggles.Access.POLICY, needs(SystemToggle.DO_NOT_DISTURB, ToggleValue.OFF))
        assertEquals(null, needs(SystemToggle.RINGER, ToggleValue.RING))
        // Into silence and out of it.
        assertEquals(PanelToggles.Access.POLICY, needs(SystemToggle.RINGER, ToggleValue.VIBRATE))
        assertEquals(PanelToggles.Access.POLICY, needs(SystemToggle.RINGER, ToggleValue.SILENT))
        assertEquals(null, needs(SystemToggle.WIFI, ToggleValue.ON))
    }
}
