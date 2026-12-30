package com.d4viddf.hyperbridge.service.gym

/** What openGym's notifications mean. Its workout card and its rest countdown share one notification. */
object OpenGym {
    /** The test and offline builds only add a suffix. */
    fun isOpenGym(packageName: String): Boolean =
        packageName == PACKAGE || packageName.startsWith("$PACKAGE.")

    fun isRestOver(packageName: String, channelId: String?): Boolean =
        isOpenGym(packageName) && channelId?.startsWith("rest-over") == true

    /** A paused rest has no clock, only a title such as "Rest 1:05". Null for anything else. */
    fun pausedRestMillis(packageName: String, title: String?): Long? {
        if (!isOpenGym(packageName)) return null
        val (minutes, seconds) = pausedTitle.find(title.orEmpty())?.destructured ?: return null
        return (minutes.toLong() * 60 + seconds.toLong()) * 1000
    }

    /** During a rest the text already names the next set; during a set the title is the exercise. */
    fun title(title: String, text: String, isCountdown: Boolean): String = when {
        text.isBlank() -> title
        isCountdown -> text
        else -> "$title · $text"
    }

    private const val PACKAGE = "ch.duartesantos.opengym"
    private val pausedTitle = Regex("""\s(\d{1,3}):([0-5]\d)$""")
}
