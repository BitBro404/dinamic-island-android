package com.d4viddf.hyperbridge.service.hotspot

/** Android counts what the devices use in jumps, one every four to eight seconds, so the speed is an average of the last ones. */
class SpeedMeter {
    /** Bits per second. */
    data class Speed(val download: Long, val upload: Long)

    data class Point(val at: Long, val speed: Speed)

    private val readings = ArrayDeque<Pair<Long, Hotspot.Traffic>>()
    private val points = ArrayDeque<Point>()

    /** [at] in milliseconds. */
    @Synchronized
    fun add(at: Long, traffic: Hotspot.Traffic) {
        readings.lastOrNull()?.let { (_, last) -> if (traffic.downloaded < last.downloaded || traffic.uploaded < last.uploaded) readings.clear() }
        readings.addLast(at to traffic)
        while (at - readings.first().first > WINDOW_MS) readings.removeFirst()
        val speed = speed()
        if (speed == null) points.clear() else points.addLast(Point(at, speed))
        while (points.isNotEmpty() && at - points.first().at > HISTORY_MS) points.removeFirst()
    }

    /** The speeds of the last minute, without what nobody looked at. */
    @Synchronized
    fun history(): List<Point> = points.toList()

    /** Null until there is at least one whole jump. */
    @Synchronized
    fun speed(): Speed? {
        val (from, first) = readings.firstOrNull() ?: return null
        val (to, last) = readings.last()
        val ms = to - from
        if (ms < JUMP_MS) return null
        return Speed((last.downloaded - first.downloaded) * 8_000 / ms, (last.uploaded - first.uploaded) * 8_000 / ms)
    }

    companion object {
        const val HISTORY_MS = 60_000L
        private const val WINDOW_MS = 16_000L
        private const val JUMP_MS = 6_000L
    }
}
