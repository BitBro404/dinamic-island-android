package com.d4viddf.hyperbridge.service.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The expected order is what HyperOS drew on the phone for each pair. */
class PlacedIslandTest {
    private fun front(first: PlacedIsland, second: PlacedIsland) = PlacedIsland.front(mapOf(1 to first, 2 to second))

    @Test
    fun aRecordingStartedAfterAMessageStaysBehindIt() {
        assertEquals(1, front(PlacedIsland(property = 1, priority = 2, since = 10), PlacedIsland(property = 2, priority = 1, since = 20)))
        assertEquals(2, front(PlacedIsland(property = 2, priority = 1, since = 10), PlacedIsland(property = 1, priority = 2, since = 20)))
    }

    @Test
    fun theLowestPriorityLeadsWithinAProperty() {
        assertEquals(1, front(PlacedIsland(1, 1, 10), PlacedIsland(1, 2, 20)))
        assertEquals(2, front(PlacedIsland(2, 3, 10), PlacedIsland(2, 2, 20)))
    }

    @Test
    fun theNewestLeadsAmongEquals() {
        assertEquals(2, front(PlacedIsland(1, 2, 10), PlacedIsland(1, 2, 20)))
        assertNull(PlacedIsland.front(emptyMap()))
    }

    @Test
    fun aLockscreenIslandGoesLast() {
        assertEquals(1, front(PlacedIsland(2, 2, 10), PlacedIsland(0, 2, 20)))
    }

    @Test
    fun readsTheIslandOrTheToolkitDefaults() {
        assertEquals(PlacedIsland(2, 1, 5), PlacedIsland.of("""{"param_v2":{"param_island":{"islandPriority":1,"islandProperty":2}}}""", 5))
        assertEquals(PlacedIsland(1, 2, 5), PlacedIsland.of("{}", 5))
        assertEquals(PlacedIsland(1, 2, 5), PlacedIsland.of(null, 5))
    }
}
