package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.models.NotificationType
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
        assertEquals(NoticeLevel.TRAVEL, NoticeLevel.of("NAVIGATION", "com.google.android.apps.maps", isPermanent = true))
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

    @Test
    fun aPermanentNoticeGoesBehindWhateverItsAppIs() {
        assertEquals(NoticeLevel.BACKGROUND, NoticeLevel.of("STANDARD", "com.whatsapp", isPermanent = true))
        assertEquals(NoticeLevel.BACKGROUND, NoticeLevel.of(null, null, isPermanent = true))
        assertEquals(NoticeLevel.BACKGROUND, NoticeLevel.of("STANDARD", "a.b", isPermanent = true, mapOf("a.b" to NoticeLevel.WORK)))
        assertEquals(NoticeLevel.CALL, NoticeLevel.of("CALL", "com.whatsapp", isPermanent = true))
    }

    @Test
    fun theLevelTheUserChoseGoesBeforeTheUsualOne() {
        val chosen = mapOf("com.whatsapp" to NoticeLevel.WORK, "com.microsoft.teams" to NoticeLevel.SYSTEM)
        assertEquals(NoticeLevel.WORK, NoticeLevel.of("MESSAGE", "com.whatsapp", chosen = chosen))
        assertEquals(NoticeLevel.SYSTEM, NoticeLevel.of("MESSAGE", "com.microsoft.teams", chosen = chosen))
        assertEquals(NoticeLevel.SOCIAL, NoticeLevel.of("MESSAGE", "com.discord", chosen = chosen))
        assertEquals(NoticeLevel.CALL, NoticeLevel.of("CALL", "com.microsoft.teams", chosen = chosen))
    }

    @Test
    fun chosenLevelsSurviveBeingSavedAndBadOnesAreIgnored() {
        val chosen = mapOf("com.whatsapp" to NoticeLevel.WORK, "a.b" to NoticeLevel.GOOGLE)
        assertEquals(chosen, NoticeLevel.decode(NoticeLevel.encode(chosen)))
        listOf(null, "", "=", "a.b", "a.b=PLAID", "a.b=CALL", "a.b=BACKGROUND", "=WORK").forEach { assertEquals("$it", emptyMap<String, NoticeLevel>(), NoticeLevel.decode(it)) }
        assertEquals(mapOf("c.d" to NoticeLevel.WORK), NoticeLevel.decode("a.b=PLAID,c.d=WORK"))
    }

    @Test
    fun onlyAPlainNoticeThatStaysIsPermanent() {
        assertEquals(listOf(NotificationType.STANDARD), NotificationType.entries.filter { NoticeLevel.isPermanent(it, isOngoing = true) })
        assertEquals(emptyList<NotificationType>(), NotificationType.entries.filter { NoticeLevel.isPermanent(it, isOngoing = false) })
    }

    @Test
    fun aPlainNoticeOfASocialAppIsAMessage() {
        listOf("com.whatsapp", "org.telegram.messenger", "com.zhiliaoapp.musically", "com.facebook.lite", "com.instagram.lite").forEach {
            assertTrue(it, NoticeLevel.isSocialMessage(it, isOngoing = false, isGroupSummary = false))
            assertFalse(it, NoticeLevel.isSocialMessage(it, isOngoing = true, isGroupSummary = false))
            assertFalse(it, NoticeLevel.isSocialMessage(it, isOngoing = false, isGroupSummary = true))
        }
        listOf("com.google.android.gm", "com.openai.chatgpt", "com.example").forEach {
            assertFalse(it, NoticeLevel.isSocialMessage(it, isOngoing = false, isGroupSummary = false))
        }
    }

    private val usualOrder = listOf(
        NoticeLevel.CALL, NoticeLevel.TRAVEL, NoticeLevel.WORKOUT, NoticeLevel.TRANSFER, NoticeLevel.WORK, NoticeLevel.SOCIAL, NoticeLevel.GOOGLE, NoticeLevel.SYSTEM, NoticeLevel.MUSIC, NoticeLevel.HOTSPOT, NoticeLevel.CHARGING,
        NoticeLevel.BACKGROUND
    )

    @Test
    fun theOrderSurvivesBeingSavedAndDamaged() {
        assertEquals(usualOrder, NoticeLevel.decodeOrder(null))
        assertEquals(usualOrder, NoticeLevel.decodeOrder(",nonsense,CALL"))
        val musicFirst = listOf(NoticeLevel.CALL, NoticeLevel.MUSIC) + (usualOrder - NoticeLevel.CALL - NoticeLevel.MUSIC)
        assertEquals(musicFirst, NoticeLevel.decodeOrder(NoticeLevel.encodeOrder(musicFirst)))
        assertEquals("calls stay first", musicFirst, NoticeLevel.decodeOrder(NoticeLevel.encodeOrder(musicFirst.drop(1) + NoticeLevel.CALL)))
        assertEquals("a missing one goes after the one before it", NoticeLevel.CHARGING, NoticeLevel.decodeOrder("WORK,MUSIC,SOCIAL")[7])
        assertEquals("an order saved before routes had a level", NoticeLevel.TRAVEL, NoticeLevel.decodeOrder("MUSIC,WORK,SOCIAL,GOOGLE,SYSTEM,CHARGING,BACKGROUND")[1])
    }

    @Test
    fun aWorkoutAndATransferGoBeforeTheMusicUntilTheUserMovesThem() {
        val added = listOf(NoticeLevel.WORKOUT, NoticeLevel.TRANSFER, NoticeLevel.MUSIC)
        listOf("MUSIC,TRAVEL,WORK,SOCIAL,GOOGLE,SYSTEM,CHARGING,BACKGROUND", "WORK,TRAVEL,SOCIAL,MUSIC,GOOGLE,SYSTEM,CHARGING,BACKGROUND").forEach { saved ->
            val order = NoticeLevel.decodeOrder(saved)
            assertEquals(saved, added, order.filter { it in added })
            assertEquals(saved, NoticeLevel.entries.size, order.distinct().size)
        }
        val moved = listOf(NoticeLevel.CALL, NoticeLevel.MUSIC) + (usualOrder - NoticeLevel.CALL - NoticeLevel.MUSIC)
        assertEquals("what the user moved stays", moved, NoticeLevel.decodeOrder(NoticeLevel.encodeOrder(moved)))
    }

    @Test
    fun onlyTheTimerOfOpenGymIsAWorkout() {
        assertEquals(NoticeLevel.WORKOUT, NoticeLevel.of("TIMER", "ch.duartesantos.opengym", chosen = mapOf("ch.duartesantos.opengym" to NoticeLevel.SYSTEM)))
        assertEquals(NoticeLevel.SYSTEM, NoticeLevel.of("STANDARD", "ch.duartesantos.opengym"))
        assertEquals(NoticeLevel.SYSTEM, NoticeLevel.of("TIMER", "com.android.deskclock"))
    }

    @Test
    fun anAppCannotBeMusicNorCharging() {
        assertEquals(emptyMap<String, NoticeLevel>(), NoticeLevel.decode("a.b=MUSIC,a.c=CHARGING,a.d=CALL,a.e=BACKGROUND"))
    }
}
