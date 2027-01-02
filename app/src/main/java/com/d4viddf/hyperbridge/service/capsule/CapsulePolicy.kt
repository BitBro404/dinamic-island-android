package com.d4viddf.hyperbridge.service.capsule

/** What the capsule drawn by the app shows. */
object CapsulePolicy {
    enum class Kind { ISLAND, MUSIC, WEATHER }

    /** One thing to show. [id] is only used by [Kind.ISLAND]. */
    data class Slot(val kind: Kind, val id: Int = 0)

    data class Island(val id: Int, val since: Long, val level: NoticeLevel = NoticeLevel.SYSTEM)

    /** An island that only HyperOS can draw would be hidden under the capsule, so it steps aside for it. */
    fun isShown(enabled: Boolean, islandsOnHyperOs: Boolean, isUpright: Boolean, isUnlocked: Boolean): Boolean =
        enabled && !islandsOnHyperOs && isUpright && isUnlocked

    /** The first one is drawn big and the second as a bubble. The highest level leads, and the newest within it. */
    fun order(islands: List<Island>, musicSince: Long?, hasWeather: Boolean): List<Slot> {
        val (background, notices) = islands.sortedWith(compareBy<Island> { it.level }.thenByDescending { it.since })
            .partition { it.level == NoticeLevel.BACKGROUND }
        return notices.map { Slot(Kind.ISLAND, it.id) } + listOfNotNull(Slot(Kind.MUSIC).takeIf { musicSince != null }) +
            background.map { Slot(Kind.ISLAND, it.id) } + listOfNotNull(Slot(Kind.WEATHER).takeIf { hasWeather })
    }

    /**
     * The user brought [chosen] to the front at [chosenAt]. It stays there until something new of its level or higher
     * arrives. Music is only above the notices of the background, which never take the front, and the weather.
     */
    fun lead(islands: List<Island>, musicSince: Long?, hasWeather: Boolean, chosen: Slot?, chosenAt: Long): List<Slot> {
        val slots = order(islands, musicSince, hasWeather)
        if (chosen == null || chosen !in slots) return slots
        val level = islands.firstOrNull { chosen == Slot(Kind.ISLAND, it.id) }?.level
        val isOvertaken = islands.any {
            it.id != chosen.id && it.since > chosenAt && it.level != NoticeLevel.BACKGROUND && (level == null || it.level <= level)
        } || (chosen.kind == Kind.WEATHER || level == NoticeLevel.BACKGROUND) && musicSince != null && musicSince > chosenAt
        return if (isOvertaken) slots else listOf(chosen) + (slots - chosen)
    }

    /** The one [step] places after [front] in [order], going around at both ends. Null when there is nothing else. */
    fun next(order: List<Slot>, front: Slot?, step: Int = 1): Slot? =
        order.getOrNull((order.indexOf(front) + step).mod(order.size.coerceAtLeast(1))).takeIf { it != front }

    /** Weather is always there, so it never takes the place of a bubble. */
    fun bubble(slots: List<Slot>): Slot? = slots.getOrNull(1)?.takeIf { it.kind != Kind.WEATHER }
}
