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

    /** How long something new stays in front, and wide, before it takes its place. */
    const val ARRIVAL_MS = 5_000L
    /** Their text matters all the time. */
    private val LONG = setOf(NoticeLevel.CALL, NoticeLevel.TRAVEL, NoticeLevel.WORKOUT)

    fun isShort(level: NoticeLevel, changedAt: Long, now: Long): Boolean = level !in LONG && now - changedAt >= ARRIVAL_MS

    /** Still going on, so a swipe to a side must not lose it. [isRunning] when it has a clock or a progress. */
    fun stays(level: NoticeLevel, isRunning: Boolean): Boolean =
        isRunning || level in LONG || level == NoticeLevel.HOTSPOT || level == NoticeLevel.CHARGING

    /** How many messages of [packageName] there are in [waiting], which has the ones of each chat. */
    fun unread(packageName: String, waiting: List<Pair<String?, Int>>): Int =
        waiting.filter { it.first == packageName }.sumOf { it.second.coerceAtLeast(1) }

    /** The first one is drawn big and the second as a bubble. The first of [levels] leads, and the newest within it. */
    fun order(islands: List<Island>, musicSince: Long?, hasWeather: Boolean, levels: List<NoticeLevel> = NoticeLevel.entries): List<Slot> {
        val slots = islands.sortedByDescending { it.since }.map { it.level to Slot(Kind.ISLAND, it.id) } +
            listOfNotNull((NoticeLevel.MUSIC to Slot(Kind.MUSIC)).takeIf { musicSince != null })
        return slots.sortedBy { levels.indexOf(it.first) }.map { it.second } + listOfNotNull(Slot(Kind.WEATHER).takeIf { hasWeather })
    }

    /**
     * What arrives leads for a moment, whatever its level, unless there is a call. Then the one the user brought to the
     * front at [chosenAt] does, until something new of its level or higher arrives. Notices of the background never take the front.
     */
    fun lead(
        islands: List<Island>, musicSince: Long?, hasWeather: Boolean, chosen: Slot?, chosenAt: Long,
        levels: List<NoticeLevel> = NoticeLevel.entries, now: Long = Long.MAX_VALUE
    ): List<Slot> {
        val slots = order(islands, musicSince, hasWeather, levels)
        val new = islands.filter { it.since > chosenAt && it.level != NoticeLevel.BACKGROUND }
        if (islands.none { it.level == NoticeLevel.CALL }) new.filter { now - it.since < ARRIVAL_MS }.maxByOrNull { it.since }?.let {
            val arrived = Slot(Kind.ISLAND, it.id)
            return listOf(arrived) + (slots - arrived)
        }
        if (chosen == null || chosen !in slots) return slots
        val rank = when (chosen.kind) {
            Kind.ISLAND -> levels.indexOf(islands.first { it.id == chosen.id }.level)
            Kind.MUSIC -> levels.indexOf(NoticeLevel.MUSIC)
            Kind.WEATHER -> levels.size
        }
        val isOvertaken = new.any { Slot(Kind.ISLAND, it.id) != chosen && levels.indexOf(it.level) <= rank } ||
            musicSince != null && musicSince > chosenAt && levels.indexOf(NoticeLevel.MUSIC) < rank
        return if (isOvertaken) slots else listOf(chosen) + (slots - chosen)
    }

    /** The one [step] places after [front] in [order], going around at both ends. Null when there is nothing else. */
    fun next(order: List<Slot>, front: Slot?, step: Int = 1): Slot? =
        order.getOrNull((order.indexOf(front) + step).mod(order.size.coerceAtLeast(1))).takeIf { it != front }

    /** Weather is always there, so it never takes the place of a bubble. */
    fun bubble(slots: List<Slot>): Slot? = slots.getOrNull(1)?.takeIf { it.kind != Kind.WEATHER }
}
