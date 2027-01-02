package com.d4viddf.hyperbridge.service.gym

/** What openGym's notifications mean. Its workout card and its rest countdown share one notification. */
object OpenGym {
    /** The test and offline builds only add a suffix. */
    fun isOpenGym(packageName: String): Boolean =
        packageName == PACKAGE || packageName.startsWith("$PACKAGE.")

    fun isRestOver(packageName: String, channelId: String?): Boolean =
        isOpenGym(packageName) && channelId?.startsWith("rest-over") == true

    fun isWorkout(packageName: String, channelId: String?): Boolean =
        isOpenGym(packageName) && channelId == "workout-card"

    /** A paused rest has no clock, only a title such as "Rest 1:05". Null for anything else. */
    fun pausedRestMillis(packageName: String, title: String?): Long? {
        if (!isOpenGym(packageName)) return null
        val (minutes, seconds) = pausedTitle.find(title.orEmpty())?.destructured ?: return null
        return (minutes.toLong() * 60 + seconds.toLong()) * 1000
    }

    /** The exercise and then its set. A rest says both in its text, as in "Up next: Press, 80 kg × 8"; a set has the exercise as title. */
    fun title(title: String, text: String, isCountdown: Boolean): String = when {
        text.isBlank() -> title
        isCountdown -> upNext.matchEntire(text)?.destructured?.let { (exercise, set) -> if (set.isEmpty()) exercise else "$exercise · $set" } ?: text
        else -> "$title · $text"
    }

    private const val PACKAGE = "ch.duartesantos.opengym"
    /** Names may have commas, so only the last one counts. The one of a decimal has no space after it. */
    private val upNext = Regex("""[^:]+:\s*(.+?)(?:, ((?:(?!, ).)+))?""")
    private val pausedTitle = Regex("""\s(\d{1,3}):([0-5]\d)$""")
}
