package com.d4viddf.hyperbridge.service.hotspot

/** Android counts what the devices use in jumps, one every four to eight seconds, so the speed is an average of the last ones. */
class SpeedMeter {
    /** Bits per second. */
    data class Speed(val download: Long, val upload: Long)

    private val readings = ArrayDeque<Pair<Long, Hotspot.Traffic>>()

    /** [at] in milliseconds. */
    @Synchronized
    fun add(at: Long, traffic: Hotspot.Traffic) {
        readings.lastOrNull()?.let { (_, last) -> if (traffic.downloaded < last.downloaded || traffic.uploaded < last.uploaded) readings.clear() }
        readings.addLast(at to traffic)
        while (at - readings.first().first > WINDOW_MS) readings.removeFirst()
    }

    /** Null until there is at least one whole jump. */
    @Synchronized
    fun speed(): Speed? {
        val (from, first) = readings.firstOrNull() ?: return null
        val (to, last) = readings.last()
        val ms = to - from
        if (ms < JUMP_MS) return null
        return Speed((last.downloaded - first.downloaded) * 8_000 / ms, (last.uploaded - first.uploaded) * 8_000 / ms)
    }

    private companion object {
        const val WINDOW_MS = 16_000L
        const val JUMP_MS = 6_000L
    }
}
