package com.d4viddf.hyperbridge.service.gesture

/** One of our islands on screen. [since] is when it was added or last brought to the front. */
data class PlacedIsland(val property: Int, val priority: Int, val since: Long) {
    companion object {
        /** Measured on HyperOS 3 with pairs of islands: any with property 1 goes before any with 2, and 0 goes last. */
        private val PROPERTY_ORDER = listOf(1, 2, 0)
        private val PROPERTY = Regex("\"islandProperty\":(\\d+)")
        private val PRIORITY = Regex("\"islandPriority\":(\\d+)")

        /** [param] is the `miui.focus.param` of the island. What it leaves out gets the toolkit's values. */
        fun of(param: String?, since: Long): PlacedIsland {
            fun read(field: Regex) = param?.let { field.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            return PlacedIsland(property = read(PROPERTY) ?: 1, priority = read(PRIORITY) ?: 2, since)
        }

        /** The island HyperOS draws big: by property, then the lowest priority number, then the newest. */
        fun front(islands: Map<Int, PlacedIsland>): Int? = islands.entries.minWithOrNull(
            compareBy({ PROPERTY_ORDER.indexOf(it.value.property) }, { it.value.priority }, { -it.value.since })
        )?.key
    }
}
