package com.d4viddf.hyperbridge.service

/**
 * The notices of social apps that only ask for attention, told by their channel: its name depends on the language, its
 * id does not. A channel that is not here is shown, so a new one never hides a message.
 */
object SocialAds {
    private val TIKTOK = setOf("recommend_video_push", "follow_new_video_push", "live_push", "audio_live_notify")
    private val FACEBOOK = setOf(
        "pymk", "video", "marketplace", "memories", "pages_you_follow", "updates_from_friends", "events", "birthday", "stages",
        "community_wellness_and_safety", "DATING", "reminders", "badge_stale_notif", "badge_stale_notif_no_badge", "110_foreground_service"
    )
    private val INSTAGRAM = setOf(
        "ads", "product_announcement", "shopping", "live_videos", "igtv_video", "first_posts", "view_counts", "reminders", "badging",
        "silent_badging", "silent_tray_mobility", "missed_notifications", "missed_notifications_silent", "fblite_media_upload"
    )
    /** What each app adds after the id, such as `pymk_SV` or `ads__device__deba2b37`. */
    private val SUFFIX = Regex("__device__.*$|_associated_\\d+$|_SV$")

    fun isAd(packageName: String, channelId: String?): Boolean {
        val channels = when (packageName) {
            "com.zhiliaoapp.musically" -> TIKTOK
            "com.facebook.lite", "com.facebook.katana" -> FACEBOOK
            "com.instagram.lite", "com.instagram.android" -> INSTAGRAM
            else -> return false
        }
        return channelId?.replace(SUFFIX, "") in channels
    }
}
