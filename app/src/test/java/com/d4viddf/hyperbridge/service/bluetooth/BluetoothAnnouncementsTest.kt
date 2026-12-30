package com.d4viddf.hyperbridge.service.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothAnnouncementsTest {
    @Test
    fun onlyAudioAndWearablesAreAnnounced() {
        assertEquals(BluetoothKind.AUDIO, BluetoothKind.fromMajorClass(0x0400))
        assertEquals(BluetoothKind.WEARABLE, BluetoothKind.fromMajorClass(0x0700))
        assertNull(BluetoothKind.fromMajorClass(0x0100))
        assertNull(BluetoothKind.fromMajorClass(null))
    }

    @Test
    fun aWatchThatKeepsReconnectingIsAnnouncedOnce() {
        val announcements = BluetoothAnnouncements()
        assertTrue(announcements.shouldAnnounce("watch", BluetoothKind.WEARABLE, 0))
        assertFalse(announcements.shouldAnnounce("watch", BluetoothKind.WEARABLE, 60_000))
        assertTrue(announcements.shouldAnnounce("buds", BluetoothKind.AUDIO, 60_000))
        assertTrue(announcements.shouldAnnounce("buds", BluetoothKind.AUDIO, 100_000))
        assertTrue(announcements.shouldAnnounce("watch", BluetoothKind.WEARABLE, 1_800_001))
    }

    @Test
    fun unknownBatteryIsNotShown() {
        assertNull(validBattery(-1))
        assertNull(validBattery(101))
        assertEquals(0, validBattery(0))
        assertEquals(80, validBattery(80))
    }
}
