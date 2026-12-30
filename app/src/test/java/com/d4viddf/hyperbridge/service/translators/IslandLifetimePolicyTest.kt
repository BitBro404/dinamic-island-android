package com.d4viddf.hyperbridge.service.translators

import com.d4viddf.hyperbridge.models.NotificationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandLifetimePolicyTest {

    @Test
    fun callsNavigationAndTimersOutliveTheOneHourDefault() {
        assertEquals(86_400_000, IslandLifetimePolicy.sourceOwnedTimeout(NotificationType.CALL))
        assertEquals(86_400_000, IslandLifetimePolicy.sourceOwnedTimeout(NotificationType.NAVIGATION))
        assertEquals(86_400_000, IslandLifetimePolicy.sourceOwnedTimeout(NotificationType.TIMER))
    }

    @Test
    fun otherTypesKeepTheirOwnTimeout() {
        NotificationType.entries
            .filter { it !in setOf(NotificationType.CALL, NotificationType.NAVIGATION, NotificationType.TIMER) }
            .forEach { assertNull(it.name, IslandLifetimePolicy.sourceOwnedTimeout(it)) }
    }
}
