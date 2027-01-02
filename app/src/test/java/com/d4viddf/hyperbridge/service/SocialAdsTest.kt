package com.d4viddf.hyperbridge.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SocialAdsTest {
    private val tiktok = "com.zhiliaoapp.musically"
    private val facebook = "com.facebook.lite"
    private val instagram = "com.instagram.lite"

    @Test
    fun theChannelsThatAdvertiseAreAds() {
        listOf("recommend_video_push_associated_4", "follow_new_video_push_associated_4", "audio_live_notify_associated_2").forEach { assertTrue(it, SocialAds.isAd(tiktok, it)) }
        listOf("pymk_SV", "video_SV", "DATING_SV", "badge_stale_notif_no_badge", "110_foreground_service").forEach { assertTrue(it, SocialAds.isAd(facebook, it)) }
        listOf("ads__device__deba2b37", "badging__device__86cf5f2d", "fblite_media_upload").forEach { assertTrue(it, SocialAds.isAd(instagram, it)) }
        assertTrue(SocialAds.isAd("com.facebook.katana", "pymk"))
    }

    @Test
    fun whatIsPersonalOrUnknownIsNot() {
        listOf("im_push_associated_4", "comment_push_associated_4", "other_channel_associated_4").forEach { assertFalse(it, SocialAds.isAd(tiktok, it)) }
        listOf("messages", "messages_default_pri_SV", "friend_SV", "group_SV", "other", "video_call").forEach { assertFalse(it, SocialAds.isAd(facebook, it)) }
        listOf("instagram_direct__device__9d2d7cf9", "instagram_direct_video", "likes__device__390a5b9b", "a_new_channel", "", null).forEach { assertFalse("$it", SocialAds.isAd(instagram, it)) }
    }

    @Test
    fun otherAppsKeepTheirChannels() {
        listOf("com.whatsapp", "org.telegram.messenger", "com.example").forEach { assertFalse(it, SocialAds.isAd(it, "ads")) }
        assertFalse(SocialAds.isAd(tiktok, "pymk_SV"))
    }
}
