package com.d4viddf.hyperbridge.service.battery

/** True only when the level drops across 20 or 10 %, so a restart or a charger never alerts. */
class LowBatteryAlerts {
    private var last: Int? = null

    fun onLevel(level: Int, plugged: Boolean): Boolean {
        val previous = last
        last = level
        return !plugged && previous != null && THRESHOLDS.any { it in level..<previous }
    }

    private companion object {
        val THRESHOLDS = listOf(20, 10)
    }
}
