package com.d4viddf.hyperbridge.service.bluetooth

/** Device kinds worth an island. [repeatMs] keeps a watch that drops and reconnects from nagging. */
enum class BluetoothKind(val emoji: String, val repeatMs: Long) {
    AUDIO("🎧", 30_000L),
    WEARABLE("⌚", 30 * 60_000L);

    companion object {
        /** BluetoothClass.Device.Major values. */
        fun fromMajorClass(major: Int?): BluetoothKind? = when (major) {
            0x0400 -> AUDIO
            0x0700 -> WEARABLE
            else -> null
        }
    }
}

class BluetoothAnnouncements {
    private val lastShown = HashMap<String, Long>()

    fun shouldAnnounce(address: String, kind: BluetoothKind, now: Long): Boolean {
        val last = lastShown[address]
        if (last != null && now - last < kind.repeatMs) return false
        lastShown[address] = now
        return true
    }
}

/** A connected device as the panel shows it; [battery] is null when the device does not report it. */
data class ConnectedBluetooth(val name: String, val kind: BluetoothKind, val battery: Int?)

fun validBattery(level: Int): Int? = level.takeIf { it in 0..100 }
