package com.d4viddf.hyperbridge.service.capsule

/** What the capsule drawn by the app shows. */
object CapsulePolicy {
    enum class Kind { ISLAND, MUSIC, WEATHER }

    /** One thing to show. [id] is only used by [Kind.ISLAND]. */
    data class Slot(val kind: Kind, val id: Int = 0)

    data class Island(val id: Int, val since: Long)

    /** An island that only HyperOS can draw would be hidden under the capsule, so it steps aside for it. */
    fun isShown(enabled: Boolean, islandsOnHyperOs: Boolean, isUpright: Boolean, isUnlocked: Boolean): Boolean =
        enabled && !islandsOnHyperOs && isUpright && isUnlocked

    /**
     * The first one is drawn big and the second as a bubble. The
     * newest leads and weather is always last.
     */
    fun order(islands: List<Island>, musicSince: Long?, hasWeather: Boolean): List<Slot> {
        val going = islands.map { it.since to Slot(Kind.ISLAND, it.id) } + listOfNotNull(musicSince?.let { it to Slot(Kind.MUSIC) })
        return going.sortedByDescending { it.first }.map { it.second } + listOfNotNull(Slot(Kind.WEATHER).takeIf { hasWeather })
    }

    /** The user brought [chosen] to the front at [chosenAt]; it stays there until something newer arrives. */
    fun lead(slots: List<Slot>, newest: Long, chosen: Slot?, chosenAt: Long): List<Slot> =
        if (chosen !in slots || newest > chosenAt) slots
        else listOfNotNull(chosen) + (slots - setOfNotNull(chosen))

    /** The one after [front] in [order], back to the first at the end. Null when there is nothing else. */
    fun next(order: List<Slot>, front: Slot?): Slot? =
        order.getOrNull((order.indexOf(front) + 1) % order.size.coerceAtLeast(1)).takeIf { it != front }

    /** Weather is always there, so it never takes the place of a bubble. */
    fun bubble(slots: List<Slot>): Slot? = slots.getOrNull(1)?.takeIf { it.kind != Kind.WEATHER }
}
