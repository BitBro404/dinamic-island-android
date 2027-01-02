package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.models.NotificationType

/** Who gets the focus of the capsule: the first one goes before the rest, however old it is. Music and weather come after all. */
enum class NoticeLevel {
    CALL, WORK, SOCIAL, GOOGLE, SYSTEM;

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

        fun of(type: String?, packageName: String?): NoticeLevel = when {
            type == NotificationType.CALL.name -> CALL
            packageName == null -> SYSTEM
            packageName in WORK_APPS -> WORK
            packageName in SOCIAL_APPS || SOCIAL_FAMILIES.any(packageName::startsWith) -> SOCIAL
            packageName in GOOGLE_APPS || packageName.startsWith("com.google.android.") -> GOOGLE
            else -> SYSTEM
        }

        fun isXiaomi(packageName: String): Boolean = packageName !in XIAOMI_ADS &&
            (packageName in XIAOMI_APPS || packageName.startsWith("com.miui.") || packageName.startsWith("com.xiaomi."))

        /** The apps whose notices the user wants without having to look for them in the library. */
        fun isKnown(packageName: String): Boolean = of(null, packageName) != SYSTEM || isXiaomi(packageName)

        /** Google and Xiaomi keep notices of their own services in the shade for good, with nothing to tell. */
        fun isServiceNoise(packageName: String, isPermanent: Boolean, isMinimal: Boolean): Boolean =
            (isPermanent || isMinimal) && (isXiaomi(packageName) || of(null, packageName) == GOOGLE)
    }
}
