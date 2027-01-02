package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.models.NotificationType
import com.d4viddf.hyperbridge.service.gym.OpenGym

/**
 * Who gets the focus of the capsule, in the usual order, which the user can change: the first one goes before the rest,
 * however old it is. Weather is always there, so it comes after all of them.
 */
enum class NoticeLevel(val labelRes: Int) {
    CALL(R.string.capsule_tint_call),
    /** A route, a ride or an order on its way. */
    TRAVEL(R.string.notice_level_travel),
    /** The exercise of openGym and its rests. */
    WORKOUT(R.string.notice_level_workout),
    /** A file on its way, see [com.d4viddf.hyperbridge.service.transfer.FileTransfer]. */
    TRANSFER(R.string.notice_level_transfer),
    WORK(R.string.notice_level_work),
    SOCIAL(R.string.notice_level_social),
    GOOGLE(R.string.notice_level_google),
    SYSTEM(R.string.notice_level_system),
    MUSIC(R.string.capsule_tint_music),
    HOTSPOT(R.string.system_toggle_hotspot),
    CHARGING(R.string.capsule_tint_charging),
    /** There for as long as something is on, such as USB debugging. */
    BACKGROUND(R.string.notice_level_permanent);

    companion object {
        /** It sends notices of Google, such as the ones of Wallet, and has no icon in the launcher. */
        const val GOOGLE_SERVICES = "com.google.android.gms"

        private val WORK_APPS = setOf(
            "com.microsoft.teams", "co.mangotechnologies.clickup", "com.anthropic.claude", "com.openai.chatgpt",
            "com.google.android.apps.bard", "com.microsoft.copilot", "ai.perplexity.app.android", "com.deepseek.chat", "ai.x.grok"
        )
        private val SOCIAL_APPS = setOf(
            "com.twitter.android", "com.zhiliaoapp.musically", "com.snapchat.android", "com.linkedin.android",
            "com.discord", "com.reddit.frontpage", "com.pinterest"
        )
        private val SOCIAL_FAMILIES = listOf("com.whatsapp", "com.facebook.", "com.instagram.", "org.telegram.")
        private val GOOGLE_APPS = setOf("com.android.vending", "com.android.chrome")
        private val XIAOMI_APPS = setOf(
            "com.android.deskclock", "com.android.soundrecorder", "com.android.providers.downloads.ui", "com.mi.android.globalFileexplorer"
        )
        /** The app store and the games of Xiaomi, which only advertise. */
        private val XIAOMI_ADS = setOf("com.xiaomi.mipicks", "com.xiaomi.glgm")

        /** [chosen] is what the user gave to each app. */
        fun of(type: String?, packageName: String?, isPermanent: Boolean = false, chosen: Map<String, NoticeLevel> = emptyMap()): NoticeLevel = when {
            type == NotificationType.CALL.name -> CALL
            type == NotificationType.NAVIGATION.name -> TRAVEL
            type == NotificationType.TIMER.name && packageName != null && OpenGym.isOpenGym(packageName) -> WORKOUT
            isPermanent -> BACKGROUND
            packageName == null -> SYSTEM
            packageName in chosen -> chosen.getValue(packageName)
            packageName in WORK_APPS -> WORK
            packageName in SOCIAL_APPS || SOCIAL_FAMILIES.any(packageName::startsWith) -> SOCIAL
            packageName in GOOGLE_APPS || packageName.startsWith("com.google.android.") -> GOOGLE
            else -> SYSTEM
        }

        /** A download, a route or a timer is also there for a while, but it moves on and has something to tell. */
        fun isPermanent(type: NotificationType, isOngoing: Boolean): Boolean = isOngoing && type == NotificationType.STANDARD

        /** Many social apps do not mark their messages as such, so a plain notice of theirs counts as one. */
        fun isSocialMessage(packageName: String, isOngoing: Boolean, isGroupSummary: Boolean): Boolean =
            !isOngoing && !isGroupSummary && of(null, packageName) == SOCIAL

        /** The ones the user can give to an app. */
        val choosable = listOf(WORK, SOCIAL, GOOGLE, SYSTEM)

        /** A call always goes first. */
        val movable = entries - CALL

        fun encodeOrder(order: List<NoticeLevel>): String = order.joinToString(",") { it.name }

        /**
         * One that is missing goes after the one that is before it in the usual order. A workout and a transfer also go
         * before the music, even for those who had raised it before these two existed.
         */
        fun decodeOrder(saved: String?): List<NoticeLevel> {
            val kept = saved.orEmpty().split(',').mapNotNull { name -> movable.find { it.name == name } }.distinct()
            return listOf(CALL) + movable.filter { it !in kept }.fold(kept) { order, missing ->
                val after = order.indexOf(movable.takeWhile { it != missing }.lastOrNull { it in order }) + 1
                val music = order.indexOf(MUSIC)
                val at = if ((missing == WORKOUT || missing == TRANSFER) && music in 0 until after) music else after
                order.take(at) + missing + order.drop(at)
            }
        }

        fun encode(chosen: Map<String, NoticeLevel>): String = chosen.entries.joinToString(",") { "${it.key}=${it.value.name}" }

        fun decode(saved: String?): Map<String, NoticeLevel> = saved.orEmpty().split(',').mapNotNull { entry ->
            val packageName = entry.substringBefore('=').ifEmpty { return@mapNotNull null }
            choosable.find { it.name == entry.substringAfter('=', "") }?.let { packageName to it }
        }.toMap()

        fun isXiaomi(packageName: String): Boolean = packageName !in XIAOMI_ADS &&
            (packageName in XIAOMI_APPS || packageName.startsWith("com.miui.") || packageName.startsWith("com.xiaomi."))

        /** The apps whose notices the user wants without having to look for them in the library. */
        fun isKnown(packageName: String): Boolean = of(null, packageName) != SYSTEM || isXiaomi(packageName)

        /** Google and Xiaomi keep notices of their own services in the shade for good, with nothing to tell. */
        fun isServiceNoise(packageName: String, isPermanent: Boolean, isMinimal: Boolean): Boolean =
            (isPermanent || isMinimal) && (isXiaomi(packageName) || of(null, packageName) == GOOGLE)
    }
}
