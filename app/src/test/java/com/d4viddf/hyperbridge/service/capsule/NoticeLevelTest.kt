package com.d4viddf.hyperbridge.service.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeLevelTest {
    @Test
    fun eachAppGetsTheLevelOfTheUser() {
        assertEquals(NoticeLevel.WORK, NoticeLevel.of("MESSAGE", "com.microsoft.teams"))
        assertEquals(NoticeLevel.WORK, NoticeLevel.of("STANDARD", "com.google.android.apps.bard"))
        assertEquals(NoticeLevel.SOCIAL, NoticeLevel.of("MESSAGE", "com.whatsapp.w4b"))
        assertEquals(NoticeLevel.SOCIAL, NoticeLevel.of("STANDARD", "com.instagram.lite"))
        assertEquals(NoticeLevel.GOOGLE, NoticeLevel.of("STANDARD", "com.google.android.apps.docs"))
        assertEquals(NoticeLevel.SYSTEM, NoticeLevel.of("STANDARD", "com.xiaomi.calendar"))
        assertEquals(NoticeLevel.SYSTEM, NoticeLevel.of("EVENT_ON", null))
        assertEquals(NoticeLevel.CALL, NoticeLevel.of("CALL", "com.whatsapp"))
    }

    @Test
    fun knownAppsLeaveOutTheRestAndTheAds() {
        listOf("com.xiaomi.calendar", "com.miui.notes", "com.google.android.gms", "com.microsoft.teams").forEach { assertTrue(it, NoticeLevel.isKnown(it)) }
        listOf("com.xiaomi.mipicks", "movistar.android.app").forEach { assertFalse(it, NoticeLevel.isKnown(it)) }
    }

    @Test
    fun onlyTheServicesOfGoogleAndXiaomiAreNoise() {
        assertTrue(NoticeLevel.isServiceNoise("com.miui.misound", isPermanent = true, isMinimal = false))
        assertTrue(NoticeLevel.isServiceNoise("com.google.android.googlequicksearchbox", isPermanent = false, isMinimal = true))
        assertFalse(NoticeLevel.isServiceNoise("com.xiaomi.calendar", isPermanent = false, isMinimal = false))
        assertFalse(NoticeLevel.isServiceNoise("com.whatsapp", isPermanent = true, isMinimal = true))
    }
}
