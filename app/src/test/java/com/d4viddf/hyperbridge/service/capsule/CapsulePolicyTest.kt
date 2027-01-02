package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.service.capsule.CapsulePolicy.Island
import com.d4viddf.hyperbridge.service.capsule.CapsulePolicy.Kind
import com.d4viddf.hyperbridge.service.capsule.CapsulePolicy.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsulePolicyTest {
    private val music = Slot(Kind.MUSIC)
    private val weather = Slot(Kind.WEATHER)
    private fun island(id: Int) = Slot(Kind.ISLAND, id)

    @Test
    fun weatherOnlyLeadsWhenNothingIsGoingOn() {
        assertEquals(listOf(weather), CapsulePolicy.order(emptyList(), null, hasWeather = true))
        assertEquals(listOf(music, weather), CapsulePolicy.order(emptyList(), 5, hasWeather = true))
        assertEquals(emptyList<Slot>(), CapsulePolicy.order(emptyList(), null, hasWeather = false))
    }

    @Test
    fun theNewestOfALevelLeads() {
        assertEquals(
            listOf(island(2), island(1), music, weather),
            CapsulePolicy.order(listOf(Island(1, since = 10), Island(2, since = 30)), 20, hasWeather = true)
        )
    }

    @Test
    fun theHighestLevelLeadsHoweverOldItIs() {
        val islands = listOf(
            Island(1, since = 10, NoticeLevel.WORK), Island(2, since = 50, NoticeLevel.SOCIAL), Island(3, since = 40, NoticeLevel.SOCIAL),
            Island(4, since = 60, NoticeLevel.SYSTEM), Island(5, since = 5, NoticeLevel.CALL)
        )
        assertEquals(
            listOf(island(5), island(1), island(2), island(3), island(4), music, weather),
            CapsulePolicy.order(islands, musicSince = 70, hasWeather = true)
        )
    }

    @Test
    fun switchingGoesThroughEverythingAndBack() {
        val order = listOf(music, island(1), weather)
        assertEquals(listOf(island(1), weather, music), order.map { CapsulePolicy.next(order, it) })
        assertEquals(null, CapsulePolicy.next(listOf(music), music))
        assertEquals(null, CapsulePolicy.next(emptyList(), null))
    }

    @Test
    fun switchingBackUndoesSwitching() {
        val order = listOf(island(2), island(1), music, weather)
        assertEquals(listOf(weather, island(2), island(1), music), order.map { CapsulePolicy.next(order, it, -1) })
        assertEquals(null, CapsulePolicy.next(listOf(island(1)), island(1), -1))
        assertEquals(null, CapsulePolicy.next(emptyList(), null, -1))
    }

    private val teams = Island(1, since = 10, NoticeLevel.WORK)
    private val chat = Island(2, since = 10, NoticeLevel.SOCIAL)

    private fun front(chosen: Slot?, vararg islands: Island, musicSince: Long? = 10) =
        CapsulePolicy.lead(islands.toList(), musicSince, hasWeather = true, chosen, chosenAt = 20).first()

    @Test
    fun theChosenOneLeadsAndTheRestWaitInOrder() {
        assertEquals(
            listOf(island(2), island(1), music, weather),
            CapsulePolicy.lead(listOf(teams, chat), 10, hasWeather = true, island(2), chosenAt = 20)
        )
        assertEquals(island(1), front(null, teams, chat))
        assertEquals(island(1), front(island(9), teams, chat))
    }

    @Test
    fun onlySomethingNewOfItsLevelOrHigherTakesTheFront() {
        assertEquals(island(2), front(island(2), teams, chat, Island(3, since = 30, NoticeLevel.SYSTEM)))
        assertEquals(island(2), front(island(2), teams, chat, musicSince = 30))
        assertEquals(island(3), front(island(2), chat, Island(3, since = 30, NoticeLevel.SOCIAL)))
        assertEquals(island(3), front(island(2), chat, Island(3, since = 30, NoticeLevel.WORK)))
        assertEquals(island(3), front(music, Island(3, since = 30, NoticeLevel.SYSTEM)))
        assertEquals(music, front(weather, musicSince = 30))
    }

    @Test
    fun theChosenOneStaysWhenItHasSomethingNewToSay() {
        assertEquals(island(2), front(island(2), teams, chat.copy(since = 30)))
    }

    @Test
    fun weatherIsNeverABubble() {
        assertEquals(island(1), CapsulePolicy.bubble(listOf(music, island(1), weather)))
        assertEquals(music, CapsulePolicy.bubble(listOf(weather, music)))
        assertEquals(null, CapsulePolicy.bubble(listOf(music, weather)))
        assertEquals(null, CapsulePolicy.bubble(listOf(music)))
    }

    @Test
    fun theCapsuleNeverCoversAnIslandItCannotDraw() {
        assertTrue(CapsulePolicy.isShown(enabled = true, islandsOnHyperOs = false, isUpright = true, isUnlocked = true))
        assertFalse(CapsulePolicy.isShown(enabled = true, islandsOnHyperOs = true, isUpright = true, isUnlocked = true))
        assertFalse(CapsulePolicy.isShown(enabled = true, islandsOnHyperOs = false, isUpright = false, isUnlocked = true))
        assertFalse(CapsulePolicy.isShown(enabled = true, islandsOnHyperOs = false, isUpright = true, isUnlocked = false))
        assertFalse(CapsulePolicy.isShown(enabled = false, islandsOnHyperOs = false, isUpright = true, isUnlocked = true))
    }

    private val usb = Island(7, since = 10, NoticeLevel.BACKGROUND)

    @Test
    fun aPermanentNoticeWaitsBehindTheMusic() {
        val charging = Island(8, since = 5, NoticeLevel.SYSTEM)
        assertEquals(
            listOf(island(8), music, island(7), weather),
            CapsulePolicy.order(listOf(usb, charging), musicSince = 1, hasWeather = true)
        )
        assertEquals(listOf(island(7), weather), CapsulePolicy.order(listOf(usb), null, hasWeather = true))
    }

    @Test
    fun aNewPermanentNoticeNeverTakesTheFront() {
        val new = usb.copy(since = 30)
        assertEquals(music, front(music, new))
        assertEquals(weather, front(weather, new))
        assertEquals(island(2), front(island(2), chat, new))
        assertEquals(island(7), front(island(7), usb, Island(9, since = 30, NoticeLevel.BACKGROUND)))
    }

    @Test
    fun musicThatStartsTakesTheFrontFromAPermanentNotice() {
        assertEquals(music, front(island(7), usb, musicSince = 30))
        assertEquals(island(7), front(island(7), usb, musicSince = 10))
    }

    private val musicFirst = listOf(
        NoticeLevel.CALL, NoticeLevel.MUSIC, NoticeLevel.WORK, NoticeLevel.SOCIAL, NoticeLevel.GOOGLE, NoticeLevel.SYSTEM, NoticeLevel.CHARGING,
        NoticeLevel.BACKGROUND
    )
    private val charging = Island(8, since = 10, NoticeLevel.CHARGING)

    private fun frontAt(now: Long, vararg islands: Island, levels: List<NoticeLevel> = musicFirst, chosen: Slot? = null, chosenAt: Long = 0) =
        CapsulePolicy.lead(islands.toList(), 1, hasWeather = true, chosen, chosenAt, levels, now).take(2)

    @Test
    fun theUserDecidesTheOrder() {
        assertEquals(
            listOf(music, island(1), island(2), island(8), island(7), weather),
            CapsulePolicy.order(listOf(usb, charging, chat, teams), musicSince = 1, hasWeather = true, musicFirst)
        )
    }

    @Test
    fun chargingIsBehindTheMusicAndBeforeTheWeather() {
        assertEquals(listOf(music, island(8), island(7), weather), CapsulePolicy.order(listOf(usb, charging), 1, hasWeather = true))
        assertEquals(listOf(island(8), weather), CapsulePolicy.order(listOf(charging), null, hasWeather = true))
    }

    @Test
    fun whatArrivesLeadsForAMomentAndThenWaitsAsTheBubble() {
        assertEquals(listOf(island(2), music), frontAt(10, chat))
        assertEquals(listOf(island(2), music), frontAt(5_009, chat))
        assertEquals(listOf(music, island(2)), frontAt(5_010, chat))
        assertEquals("the charger too", listOf(island(8), music), frontAt(10, charging))
        assertEquals("the newest of two", island(3), frontAt(30, chat, Island(3, since = 20, NoticeLevel.SYSTEM)).first())
    }

    @Test
    fun nothingThatArrivesCoversACallNorDoesAPermanentNotice() {
        assertEquals(island(5), frontAt(10, chat, Island(5, since = 1, NoticeLevel.CALL)).first())
        assertEquals(music, frontAt(10, usb).first())
    }

    @Test
    fun aSwipeEndsTheMomentOfWhatArrived() {
        assertEquals(music, frontAt(30, chat, chosen = music, chosenAt = 20).first())
        assertEquals("one that arrives later has its own", island(2), frontAt(30, chat, chosen = music, chosenAt = 5).first())
        assertEquals(music, frontAt(9_000, chat, chosen = music, chosenAt = 5).first())
    }

    @Test
    fun aWorkoutStaysBeforeTheMusicAndAMessageOnlyPassesBy() {
        val workout = Island(1, since = 0, NoticeLevel.WORKOUT)
        val message = Island(2, since = 100_000, NoticeLevel.SOCIAL)
        val musicRaised = NoticeLevel.decodeOrder("MUSIC,TRAVEL,WORK,SOCIAL,GOOGLE,SYSTEM,CHARGING,BACKGROUND")
        fun front(islands: List<Island>, now: Long) =
            CapsulePolicy.lead(islands, musicSince = 50_000, hasWeather = true, chosen = null, chosenAt = 0, levels = musicRaised, now = now).first().id
        assertEquals(1, front(listOf(workout), 60_000))
        assertEquals(2, front(listOf(workout, message), 101_000))
        assertEquals(1, front(listOf(workout, message), 107_000))
    }

    @Test
    fun aNoticeGetsShortWhenItsMomentEnds() {
        fun isShort(now: Long, level: NoticeLevel = NoticeLevel.SOCIAL) = CapsulePolicy.isShort(level, changedAt = 10_000, now = now)
        assertEquals(false, isShort(14_999))
        assertEquals(true, isShort(15_000))
        listOf(NoticeLevel.CALL, NoticeLevel.TRAVEL, NoticeLevel.WORKOUT).forEach { assertEquals(it.name, false, isShort(60_000, it)) }
        listOf(NoticeLevel.HOTSPOT, NoticeLevel.TRANSFER, NoticeLevel.GOOGLE, NoticeLevel.SYSTEM).forEach { assertEquals(it.name, true, isShort(60_000, it)) }
    }

    @Test
    fun countsTheMessagesOfOneApp() {
        val waiting = listOf("whatsapp" to 3, "telegram" to 4, "whatsapp" to 0, null to 9)
        assertEquals("a chat that does not tell counts as one", 4, CapsulePolicy.unread("whatsapp", waiting))
        assertEquals(4, CapsulePolicy.unread("telegram", waiting))
    }

    @Test
    fun aSideSwipeOnlyTakesAwayWhatIsOver() {
        fun stays(level: NoticeLevel, isRunning: Boolean = false) = CapsulePolicy.stays(level, isRunning)
        listOf(NoticeLevel.HOTSPOT, NoticeLevel.CHARGING, NoticeLevel.WORKOUT, NoticeLevel.CALL, NoticeLevel.TRAVEL).forEach { assertEquals(it.name, true, stays(it)) }
        assertEquals("a file on its way", true, stays(NoticeLevel.TRANSFER, isRunning = true))
        listOf(NoticeLevel.TRANSFER, NoticeLevel.SOCIAL, NoticeLevel.GOOGLE, NoticeLevel.SYSTEM, NoticeLevel.BACKGROUND).forEach { assertEquals(it.name, false, stays(it)) }
    }
}
