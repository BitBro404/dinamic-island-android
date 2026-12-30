package com.d4viddf.hyperbridge.service.charging

/** Like on an iPhone, plugging in shows the island for a moment instead of until unplugged. */
class ChargingAnnouncement(private val visibleMs: Long) {
    private var pluggedAt: Long? = null

    fun isVisible(plugged: Boolean, now: Long): Boolean {
        if (!plugged) {
            pluggedAt = null
            return false
        }
        val since = pluggedAt ?: now.also { pluggedAt = it }
        return now - since < visibleMs
    }
}
