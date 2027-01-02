package com.d4viddf.hyperbridge.service.hotspot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HotspotTest {
    @Test
    fun onlyTheNoticeOfTheSystemCounts() {
        assertTrue(Hotspot.isHotspot("android", "HOTSPOT_NOTIFICATION"))
        assertFalse(Hotspot.isHotspot("android", "USB"))
        assertFalse(Hotspot.isHotspot("com.other", "HOTSPOT_NOTIFICATION"))
    }

    @Test
    fun readsHowManyDevicesThereAre() {
        assertEquals(1, Hotspot.devices("1 dispositivo conectado. Su dispositivo podría calentarse y consumir más energía."))
        assertEquals(12, Hotspot.devices("12 devices connected"))
        assertEquals(0, Hotspot.devices("0 dispositivos conectados"))
        assertNull("it never makes up a number", Hotspot.devices("Ningún dispositivo conectado"))
        assertNull(Hotspot.devices(null))
    }

    @Test
    fun theRateIsInBitsPerSecond() {
        assertEquals(4_000_000L, Hotspot.rate(1_000_000, 2_000_000, 2_000))
        assertEquals(0L, Hotspot.rate(5, 5, 2_000))
        assertNull("the counter starts again with the hotspot", Hotspot.rate(2_000_000, 10, 2_000))
        assertNull("the phone does not tell", Hotspot.rate(-1, -1, 2_000))
        assertNull(Hotspot.rate(0, 5, 0))
    }

    @Test
    fun theUserChoosesTheUnit() {
        assertEquals("12.4 Mbps", Hotspot.rateText(12_400_000, isMbps = true, Locale.US))
        assertEquals("12,4 Mbps", Hotspot.rateText(12_400_000, isMbps = true, Locale.forLanguageTag("es-ES")))
        assertEquals("12400 kbps", Hotspot.rateText(12_400_000, isMbps = false, Locale.US))
        assertEquals("–", Hotspot.rateText(null, isMbps = true, Locale.US))
    }

    @Test
    fun knowsTheInterfaceOfTheHotspot() {
        listOf("ap0", "softap0", "swlan0", "ap_br_ap0").forEach { assertTrue(it, Hotspot.isInterface(it)) }
        listOf("wlan0", "ccmni1", "p2p0", "lo", "tap0").forEach { assertFalse(it, Hotspot.isInterface(it)) }
    }

    @Test
    fun theShortRateHasNoUnitAndFits() {
        assertEquals("12.4", Hotspot.shortRateText(12_400_000, isMbps = true, Locale.US))
        assertEquals("240", Hotspot.shortRateText(240_000_000, isMbps = true, Locale.US))
        assertEquals("850", Hotspot.shortRateText(850_000, isMbps = false, Locale.US))
        assertEquals("12k", Hotspot.shortRateText(12_400_000, isMbps = false, Locale.US))
        assertEquals("–", Hotspot.shortRateText(null, isMbps = false, Locale.US))
    }
}
