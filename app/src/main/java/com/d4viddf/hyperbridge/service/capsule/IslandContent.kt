package com.d4viddf.hyperbridge.service.capsule

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** A running clock: [at] is when it started, or when it ends if it [isCountdown]. */
data class IslandClock(val at: Long, val isCountdown: Boolean) {
    fun text(now: Long): String {
        // A countdown shows the second that is running out, like the clock app does.
        val seconds = (if (isCountdown) (at - now + 999) / 1000 else (now - at) / 1000).coerceAtLeast(0)
        return clockTime(seconds)
    }
}

internal fun clockTime(seconds: Long): String {
    val (hours, minutes, rest) = Triple(seconds / 3600, seconds / 60 % 60, seconds % 60)
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, rest) else "%d:%02d".format(minutes, rest)
}

/**
 * What an island says, read from the `miui.focus.param` the translators build for HyperOS. The capsule
 * draws this, so every island of the app works in it without its own code.
 */
data class IslandContent(
    val leftPic: String?,
    val leftText: String?,
    val rightPic: String?,
    val rightText: String?,
    val clock: IslandClock?,
    val progress: Int?,
    val smallPic: String?,
    val title: String?,
    val detail: String?,
    val cardPic: String?,
    /** Keys in the `miui.focus.actions` bundle, with the title to use when the action has none. */
    val actions: List<Pair<String, String?>>,
    val color: String?,
    /** Seconds the card opens by itself when the island arrives; 0 when it stays closed. */
    val opensFor: Int,
    /** How many messages wait in the chat, next to its name; null for one or none. */
    val count: String? = null,
    /** The name of the [CapsuleIcon] that tells a like, a comment or a new follower. */
    val mark: String? = null,
    /** The icon of a short notice whose usual one tells how it went. */
    val shortPic: String? = null
) {
    /** Closed, it only tells the app, with its icon [appPic], and who or what it is about. The card keeps the rest. */
    fun named(appPic: String, unread: Int = 0, mark: String? = null): IslandContent =
        if (title == null || clock != null || progress != null) this
        else copy(
            leftPic = appPic, leftText = null, rightText = title, cardPic = cardPic ?: leftPic ?: smallPic,
            count = if (unread > 1) "· $unread" else null, mark = mark
        )

    /** What fits next to the camera at the normal width. [unread] is only for messages, and takes the place of the name. */
    fun short(unread: Int?): IslandContent {
        if ((leftPic ?: smallPic) == null) return this
        fun String.ifFits() = takeIf { unread == null && length <= SidesStyle.SHORT_TEXT }
        return copy(
            leftPic = shortPic ?: leftPic, rightPic = if (shortPic != null) leftPic else rightPic,
            leftText = leftText?.ifFits(), rightText = progress?.let { "$it%" } ?: rightText?.ifFits(),
            // The user may have asked for them at a side.
            title = cardTitle(), detail = detail ?: rightText ?: leftText,
            count = unread?.let { if (it > 99) "99+" else "$it" }
        )
    }

    /** The title brings the exercise and its set, see [com.d4viddf.hyperbridge.service.gym.OpenGym.title]. */
    fun workout(): IslandContent {
        val exercise = title?.substringBefore(" · ")
        val set = title?.substringAfter(" · ", "")?.ifEmpty { null }
        return copy(leftText = exercise, title = exercise, detail = listOfNotNull(detail, set).joinToString(" · ").ifEmpty { null })
    }

    /** The percentage is drawn in the circle, so the text only has the rest, if the user wants it. */
    fun charging(): IslandContent = copy(detail = detail?.substringAfter(" · ", "")?.ifEmpty { null })

    companion object {
        private const val DEFAULT_OPEN_SECONDS = 5

        /** Null when there is no island in [param], or one drawn with custom views. */
        fun parse(param: String?): IslandContent? = runCatching {
            val root = Json.parseToJsonElement(param ?: return null) as JsonObject
            val body = root.child("param_v2") ?: return null
            val island = body.child("param_island") ?: return null
            val big = island.child("bigIslandArea")
            val left = big.child("imageTextInfoLeft")
            val right = big.child("imageTextInfoRight")
            val digits = big.child("sameWidthDigitInfo") ?: big.child("fixedWidthDigitInfo")
            val ring = big.child("progressTextInfo")
            val small = island.child("smallIslandArea")
            val card = body.child("chatInfo") ?: body.child("baseInfo") ?: body.child("iconTextInfo") ?: body.child("highlightInfo")
            val leftPic = left.child("picInfo").text("pic") ?: big.child("picInfo").text("pic")
            val smallRing = small.child("combinePicInfo")
            IslandContent(
                leftPic = leftPic,
                leftText = left.child("textInfo").label(),
                rightPic = right.child("picInfo").text("pic"),
                rightText = right.child("textInfo").label() ?: ring.child("textInfo").label()
                    ?: digits.text("digit") ?: digits.text("content") ?: big.child("textInfo").label(),
                clock = digits.child("timerInfo").clock() ?: card.child("timerInfo").clock(),
                progress = (ring.child("progressInfo") ?: left.child("progressInfo")
                    ?: smallRing.child("progressInfo") ?: body.child("progressInfo")).int("progress")?.coerceIn(0, 100),
                smallPic = small.child("picInfo").text("pic") ?: smallRing.child("picInfo").text("pic") ?: leftPic,
                title = card.text("title"),
                detail = card.text("content") ?: card.text("subTitle"),
                cardPic = card.text("picProfile") ?: card.text("picFunction") ?: card.child("animIconInfo").text("src"),
                actions = (listOf(body, card).flatMap { it.list("actions") } + body.list("textButton"))
                    .mapNotNull { action -> action.text("action")?.let { it to action.text("actionTitle") } }
                    .distinctBy { it.first },
                color = ring.child("progressInfo").text("colorReach") ?: island.text("highlightColor"),
                opensFor = if (body.flag("enableFloat") && body.flag("islandFirstFloat")) {
                    island.int("expandedTime")?.takeIf { it > 0 }?.coerceAtMost(15) ?: DEFAULT_OPEN_SECONDS
                } else 0
            )
        }.getOrNull()

        private fun JsonObject?.child(key: String): JsonObject? = this?.get(key) as? JsonObject
        private fun JsonObject?.value(key: String): JsonPrimitive? = this?.get(key) as? JsonPrimitive
        private fun JsonObject?.int(key: String): Int? = value(key)?.intOrNull
        private fun JsonObject?.flag(key: String): Boolean = value(key)?.booleanOrNull == true
        private fun JsonObject?.list(key: String): List<JsonObject> = (this?.get(key) as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
        /** Blank texts, often of non-breaking spaces, only widen the island of HyperOS. */
        private fun JsonObject?.text(key: String): String? = value(key)?.contentOrNull?.takeIf { it.isNotBlank() }?.trim()
        private fun JsonObject?.label(): String? = text("title") ?: text("content")
        private fun JsonObject?.clock(): IslandClock? {
            val at = value("timerWhen")?.longOrNull ?: return null
            // Other types are paused clocks, whose time is already written as text.
            return when (int("timerType")) {
                1 -> IslandClock(at, isCountdown = false)
                -1 -> IslandClock(at, isCountdown = true)
                else -> null
            }
        }
    }
}
