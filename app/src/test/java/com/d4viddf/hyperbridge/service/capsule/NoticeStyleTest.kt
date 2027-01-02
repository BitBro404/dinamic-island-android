package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeStyleTest {
    @Test
    fun aStyleSavedBeforeNoticesHadTheirOwnKeepsItsValues() {
        assertEquals(CapsuleStyle(width = 40, border = 2), CapsuleStyle.decode("""{"width":40,"border":2}"""))
        val style = CapsuleStyle(notices = NoticeStyle(lines = 6, closedShows = NoticeStyle.Shows.ICON, appColors = mapOf("a.b" to "#FF00FF00")))
        assertEquals(style, CapsuleStyle.decode(style.encode()))
        assertEquals(NoticeStyle(lines = 6, glow = 0), CapsuleStyle.decode("""{"notices":{"lines":99,"glow":-5,"buttons":"PLAID"}}""").notices)
    }

    @Test
    fun aNoticeStaysClosedUnlessTheUserGaveItATime() {
        assertEquals(0, NoticeStyle().openSeconds(5, isCall = false))
        assertEquals(9, NoticeStyle(seconds = 9).openSeconds(5, isCall = false))
        assertEquals(0, NoticeStyle(seconds = 9).openSeconds(0, isCall = false))
    }

    @Test
    fun aCallStillOpensToBeAnswered() {
        assertEquals(5, NoticeStyle().openSeconds(5, isCall = true))
        assertEquals(9, NoticeStyle(seconds = 9).openSeconds(5, isCall = true))
        assertEquals(0, NoticeStyle().openSeconds(0, isCall = true))
    }

    @Test
    fun theColorComesFromTheNoticeOrTheIconOfItsApp() {
        val byApp = NoticeStyle(color = NoticeStyle.ColorFrom.APP)
        assertEquals(Color.Red, NoticeStyle().accent("a.b", Color.Red, Color.Blue))
        assertEquals(Color.Blue, byApp.accent("a.b", Color.Red, Color.Blue))
        assertEquals("a grey icon has no color", Color.Red, byApp.accent("a.b", Color.Red, null))
        assertNull(NoticeStyle().accent(null, null, Color.Blue))
    }

    @Test
    fun theCardGrowsWithItsText() {
        assertEquals(112.dp, cardHeight(52.dp, hasProgress = false, hasActions = false))
        assertEquals(188.dp, cardHeight(52.dp, hasProgress = true, hasActions = true))
        assertEquals(240.dp, cardHeight(200.dp, hasProgress = false, hasActions = false))
    }

    @Test
    fun textCanBeReadWithTheMostColor() {
        for (accent in listOf(Color.White, Color.Yellow, Color.Cyan, Color.Red, Color.Blue)) {
            val brightest = capsuleGlow(CapsuleStyle(), null, accent, NoticeStyle.GLOW.last).compositeOver(Color.Black)
            val soft = Ink.on(brightest).soft.compositeOver(brightest)
            assertEquals("$accent", Color.White, Ink.on(brightest).main)
            assertTrue("$accent", Ink.contrast(soft, brightest) >= 4.5f)
        }
        assertEquals(Color.Transparent, capsuleGlow(CapsuleStyle(), null, Color.Red, 0))
    }

    @Test
    fun findsTheAppBehindANotice() {
        assertEquals("a.b", packageOf("0|a.b|7|tag|10123"))
        listOf(null, "", "odd", "0||7").forEach { assertNull(packageOf(it)) }
    }
}
