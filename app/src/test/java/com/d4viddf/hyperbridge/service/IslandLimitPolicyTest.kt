package com.d4viddf.hyperbridge.service

import com.d4viddf.hyperbridge.models.ActiveIsland
import com.d4viddf.hyperbridge.models.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandLimitPolicyTest {
    private fun island(type: NotificationType, postTime: Long) = ActiveIsland(
        id = postTime.toInt(), type = type, postTime = postTime, packageName = "app",
        title = "", text = "", subText = "", lastContentHash = 0
    )

    @Test
    fun nothingGoesUpToTheLimit() {
        val islands = mapOf("a" to island(NotificationType.MESSAGE, 1), "b" to island(NotificationType.MESSAGE, 2))
        assertNull(IslandLimitPolicy.toEvict(islands, "b", 2))
    }

    @Test
    fun theOldestMessageGoesAndACallStays() {
        val islands = mapOf(
            "call" to island(NotificationType.CALL, 1),
            "timer" to island(NotificationType.TIMER, 2),
            "new" to island(NotificationType.STANDARD, 5),
            "old" to island(NotificationType.MESSAGE, 3),
            "mid" to island(NotificationType.STANDARD, 4)
        )
        assertEquals("old", IslandLimitPolicy.toEvict(islands, "new", 4))
    }

    @Test
    fun theNewIslandIsNeverTheOneToGo() {
        val islands = mapOf("call" to island(NotificationType.CALL, 1), "new" to island(NotificationType.MESSAGE, 2))
        assertNull(IslandLimitPolicy.toEvict(islands, "new", 1))
    }
}
