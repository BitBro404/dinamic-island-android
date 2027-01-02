package com.d4viddf.hyperbridge.service.bluetooth

/** The device kinds whose battery the panel shows. */
enum class BluetoothKind(val emoji: String) {
    AUDIO("🎧"),
    WEARABLE("⌚");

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

    /** Only a watch: what plays on earphones already has the island of the music. */
    fun shouldAnnounce(address: String, kind: BluetoothKind, now: Long): Boolean {
        if (kind == BluetoothKind.AUDIO) return false
        val last = lastShown[address]
        if (last != null && now - last < REPEAT_MS) return false
        lastShown[address] = now
        return true
    }

    private companion object {
        /** Keeps a watch that drops and reconnects from nagging. */
        const val REPEAT_MS = 30 * 60_000L
    }
}

/** A connected device as the panel shows it; [battery] is null when the device does not report it. */
data class ConnectedBluetooth(val name: String, val kind: BluetoothKind, val battery: Int?)

fun validBattery(level: Int): Int? = level.takeIf { it in 0..100 }
