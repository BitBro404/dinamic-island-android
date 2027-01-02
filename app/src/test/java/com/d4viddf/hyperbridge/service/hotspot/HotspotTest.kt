package com.d4viddf.hyperbridge.service.hotspot

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

    private fun traffic(megabytes: Int) = Hotspot.Traffic(downloaded = megabytes * 1_000_000L, uploaded = megabytes * 100_000L)

    @Test
    fun theSpeedIsTheAverageOfWhatAndroidTellsInJumps() {
        val meter = SpeedMeter()
        // 1 MB per second, told every six seconds.
        (0..30 step 2).forEach { second -> meter.add(second * 1_000L, traffic(second / 6 * 6)) }
        val download = meter.speed()!!.download
        assertTrue("$download", download in 6_000_000L..10_000_000L)
        assertEquals(download / 10, meter.speed()!!.upload)
    }

    @Test
    fun oneJumpIsNotASpeedYet() {
        val meter = SpeedMeter()
        assertNull(meter.speed())
        meter.add(0, traffic(0))
        meter.add(2_000, traffic(6))
        assertNull(meter.speed())
        meter.add(6_000, traffic(6))
        assertEquals(8_000_000L, meter.speed()!!.download)
    }

    @Test
    fun theSpeedStartsAgainAfterAPauseOrWhenTheCountersDo() {
        val meter = SpeedMeter()
        (0..8 step 2).forEach { meter.add(it * 1_000L, traffic(it)) }
        meter.add(10_000, traffic(1))
        assertNull("the counters went back", meter.speed())
        (12..20 step 2).forEach { meter.add(it * 1_000L, traffic(it)) }
        assertNotNull(meter.speed())
        meter.add(90_000, traffic(900))
        assertNull("nobody was looking", meter.speed())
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

    @Test
    fun theGraphKeepsTheLastMinuteAndStartsAgainAfterAPause() {
        val meter = SpeedMeter()
        assertEquals(emptyList<SpeedMeter.Point>(), meter.history())
        (0..120 step 4).forEach { meter.add(it * 1_000L, traffic(it)) }
        val history = meter.history()
        assertEquals(120_000L, history.last().at)
        assertEquals(60_000L, history.first().at)
        assertEquals(meter.speed(), history.last().speed)
        meter.add(300_000, traffic(500))
        assertEquals("nobody was looking", emptyList<SpeedMeter.Point>(), meter.history())
    }
}
