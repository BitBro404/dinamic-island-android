package com.d4viddf.hyperbridge.service.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IslandContentTest {
    @Test
    fun readsAMessage() {
        val content = IslandContent.parse(
            """{"param_v2":{"enableFloat":true,"islandFirstFloat":true,
            "chatInfo":{"title":"Ana","content":"hola","picProfile":"miui.focus.pic_a",
              "actions":[{"action":"miui.focus.action_reply","actionTitle":"Responder"}]},
            "textButton":[{"action":"miui.focus.action_reply"},{"action":"miui.focus.action_read","actionTitle":"Leído"}],
            "param_island":{"expandedTime":4,"highlightColor":"#34C759",
              "bigIslandArea":{"imageTextInfoLeft":{"type":1,"picInfo":{"type":1,"pic":"miui.focus.pic_a"},"textInfo":{"title":" "}},
                "imageTextInfoRight":{"type":2,"textInfo":{"title":"Ana"}}},
              "smallIslandArea":{"picInfo":{"type":1,"pic":"miui.focus.pic_s"}}}}}"""
        )!!
        assertEquals("Ana", content.title)
        assertEquals("hola", content.detail)
        assertEquals("Ana", content.rightText)
        assertNull(content.leftText)
        assertEquals(listOf("miui.focus.pic_a", "miui.focus.pic_s", "miui.focus.pic_a"), listOf(content.leftPic, content.smallPic, content.cardPic))
        assertEquals(listOf("miui.focus.action_reply" to "Responder", "miui.focus.action_read" to "Leído"), content.actions)
        assertEquals(4, content.opensFor)
    }

    @Test
    fun readsATimerAndADownload() {
        val timer = IslandContent.parse(
            """{"param_v2":{"param_island":{"bigIslandArea":{"sameWidthDigitInfo":{"timerInfo":{"timerType":-1,"timerWhen":90000}}}}}}"""
        )!!
        assertEquals(IslandClock(90_000, isCountdown = true), timer.clock)
        assertEquals(0, timer.opensFor)
        val download = IslandContent.parse(
            """{"param_v2":{"param_island":{"bigIslandArea":{"progressTextInfo":{
            "progressInfo":{"progress":140,"colorReach":"#0A84FF"},"textInfo":{"title":"40%"}}}}}}"""
        )!!
        assertEquals(listOf(100, "40%", "#0A84FF"), listOf(download.progress, download.rightText, download.color))
    }

    @Test
    fun leavesOutWhatIsNotAnIsland() {
        assertNull(IslandContent.parse(null))
        assertNull(IslandContent.parse("{"))
        assertNull(IslandContent.parse("""{"param_v2":{"chatInfo":{"title":"x"}}}"""))
        assertNull(IslandContent.parse("""{"param_island":{}}"""))
    }

    @Test
    fun clocksCountBothWays() {
        assertEquals("1:05", IslandClock(0, isCountdown = false).text(65_900))
        assertEquals("1:00:01", IslandClock(0, isCountdown = false).text(3_601_000))
        assertEquals("0:10", IslandClock(10_000, isCountdown = true).text(1))
        assertEquals("0:00", IslandClock(10_000, isCountdown = true).text(12_000))
    }

    private val chat = IslandContent(
        leftPic = "photo", leftText = "WhatsApp", rightPic = null, rightText = "see you", clock = null, progress = null,
        smallPic = "small", title = "Ana", detail = "see you there", cardPic = null, actions = emptyList(), color = null, opensFor = 5
    )

    @Test
    fun aClosedNoticeIsTheIconOfTheAppAndWhoItIsFrom() {
        val closed = chat.named("app")
        assertEquals("app" to null, closed.leftPic to closed.leftText)
        assertEquals("Ana", closed.rightText)
        assertEquals("the card keeps the photo and the message", "photo" to "see you there", closed.cardPic to closed.detail)
    }

    @Test
    fun whatANoticeCountsIsNotReplacedByItsName() {
        val download = chat.copy(progress = 40)
        assertEquals(download, download.named("app"))
        val timer = chat.copy(clock = IslandClock(1, isCountdown = true))
        assertEquals(timer, timer.named("app"))
    }

    @Test
    fun onlySeveralMessagesAreCounted() {
        assertEquals("· 3", chat.named("app", unread = 3).count)
        assertEquals("Ana", chat.named("app", unread = 3).rightText)
        listOf(0, 1).forEach { assertEquals(null, chat.named("app", unread = it).count) }
        assertEquals(null, chat.copy(progress = 40).named("app", unread = 3).count)
    }

    @Test
    fun theChargeIsOnlyInTheCircle() {
        assertEquals(null, chat.copy(detail = "47%").charging().detail)
        assertEquals("18 W · 52 min", chat.copy(detail = "47% · 18 W · 52 min").charging().detail)
        assertEquals(null, chat.copy(detail = null).charging().detail)
    }

    @Test
    fun aLikeKeepsItsMarkNextToTheName() {
        assertEquals("Favorite", chat.named("app", mark = "Favorite").mark)
        assertEquals(null, chat.named("app").mark)
    }

    @Test
    fun aWorkoutSplitsTheExerciseFromItsSet() {
        val empty = IslandContent(null, null, null, null, null, null, null, "Press · Serie 2 · 80 kg × 8", null, null, emptyList(), null, 0)
        val running = empty.workout()
        assertEquals(listOf("Press", "Press", "Serie 2 · 80 kg × 8"), listOf(running.leftText, running.title, running.detail))
        assertEquals("the clock of a paused rest stays", "1:05 · Serie 2 · 80 kg × 8", empty.copy(detail = "1:05").workout().detail)
        assertNull(empty.copy(title = "Plancha").workout().detail)
    }

    private fun shortable(left: String? = null, right: String? = null, progress: Int? = null, clock: IslandClock? = null) = IslandContent(
        leftPic = "left", leftText = left, rightPic = null, rightText = right, clock = clock, progress = progress, smallPic = "small",
        title = null, detail = null, cardPic = null, actions = emptyList(), color = null, opensFor = 0
    )

    @Test
    fun aShortNoticeOnlyKeepsWhatFits() {
        val notice = shortable("Long text", "Another one").short(unread = null)
        assertEquals(listOf(null, null), listOf(notice.leftText, notice.rightText))
        assertEquals("the user may have asked for the text", "Another one", notice.detail)
        assertEquals("Long text", notice.title)
        assertEquals("15%", shortable("Battery", "15%").short(null).rightText)
        assertEquals("45%", shortable("Photo.jpg", null, progress = 45).short(null).rightText)
        val clock = IslandClock(1, isCountdown = true)
        assertEquals(clock, shortable("Pizza", clock = clock).short(null).clock)
    }

    @Test
    fun aShortChatTellsHowManyWait() {
        val chat = shortable(right = "Ana").short(unread = 5)
        assertEquals(null, chat.rightText)
        assertEquals("5", chat.count)
        assertEquals("99+", shortable(right = "Ana").short(unread = 120).count)
    }

    @Test
    fun aShortPaymentHasTheAppAndItsResult() {
        val payment = shortable(right = "$ 25.900").copy(shortPic = "app").short(null)
        assertEquals(listOf("app", null, "left"), listOf(payment.leftPic, payment.rightText, payment.rightPic))
    }

    @Test
    fun aNoticeWithoutPicturesKeepsItsText() {
        val bare = shortable("Long text").copy(leftPic = null, smallPic = null)
        assertEquals(bare, bare.short(null))
    }
}
