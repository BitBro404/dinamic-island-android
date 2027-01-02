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

    /** What happened, when it is not a message. [icon] is the name of a `CapsuleIcon`. */
    enum class Kind(val icon: String) { LIKE("Favorite"), COMMENT("ChatBubble"), FOLLOWER("Person") }

    private val TIKTOK_KINDS = mapOf("digg_push" to Kind.LIKE, "comment_push" to Kind.COMMENT, "follow_push" to Kind.FOLLOWER)
    private val FACEBOOK_KINDS = mapOf("comments" to Kind.COMMENT, "friend" to Kind.FOLLOWER)
    private val INSTAGRAM_KINDS = mapOf(
        "likes" to Kind.LIKE, "comment_likes" to Kind.LIKE, "comments" to Kind.COMMENT, "new_followers" to Kind.FOLLOWER, "accepted_follow" to Kind.FOLLOWER
    )

    /** Null for a message, or a channel that does not tell. */
    fun kind(packageName: String, channelId: String?): Kind? = when (packageName) {
        "com.zhiliaoapp.musically" -> TIKTOK_KINDS
        "com.facebook.lite", "com.facebook.katana" -> FACEBOOK_KINDS
        "com.instagram.lite", "com.instagram.android" -> INSTAGRAM_KINDS
        else -> null
    }?.get(channelId?.replace(SUFFIX, ""))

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
