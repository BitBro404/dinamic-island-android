package com.d4viddf.hyperbridge.service

import com.d4viddf.hyperbridge.models.ActiveIsland
import com.d4viddf.hyperbridge.models.NotificationType

object IslandLimitPolicy {
    /** The oldest message or plain notification, once there are more than [max]. Calls, timers, routes and progress stay. */
    fun toEvict(islands: Map<String, ActiveIsland>, newKey: String, max: Int): String? {
        if (islands.size <= max) return null
        return islands.entries
            .filter { it.key != newKey && (it.value.type == NotificationType.MESSAGE || it.value.type == NotificationType.STANDARD) }
            .minByOrNull { it.value.postTime }
            ?.key
    }
}
