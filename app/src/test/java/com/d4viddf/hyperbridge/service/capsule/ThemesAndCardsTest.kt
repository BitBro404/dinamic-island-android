package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.service.capsule.OwnCard.Piece
import com.d4viddf.hyperbridge.ui.screens.settings.moved
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemesAndCardsTest {

    @Test
    fun everyThemeIsTheSameAfterSavingIt() = CapsuleTheme.entries.forEach {
        assertEquals(it.name, it.style, CapsuleStyle.decode(it.style.encode()))
    }

    @Test
    fun aThemeKeepsThePlaceAndTheColorsOfTheApps() {
        val mine = CapsuleStyle(width = 40, height = 110, offsetX = 5, offsetY = 3, wavy = true, contracts = false, notices = NoticeStyle(appColors = mapOf("a" to "#FF00FF00")))
        val new = CapsuleTheme.RETRO.on(mine)
        assertEquals(listOf(40, 110, 5, 3), listOf(new.width, new.height, new.offsetX, new.offsetY))
        assertEquals(mine.notices.appColors, new.notices.appColors)
        assertEquals(CapsuleTheme.RETRO.style.corners, new.corners)
        assertEquals(false, new.wavy)
        assertEquals(false, new.contracts)
    }

    @Test
    fun savedThemesComeBackAndBrokenOnesDoNot() {
        val saved = SavedThemes(listOf(SavedTheme("Mío", CapsuleTheme.NEON.style)), previous = CapsuleStyle(wavy = true))
        assertEquals(saved, SavedThemes.decode(saved.encode()))
        assertEquals(SavedThemes(), SavedThemes.decode("{"))
        assertEquals(SavedThemes(), SavedThemes.decode(null))
    }

    @Test
    fun cardsStayInsideTheirLimits() {
        val card = OwnCard("a".repeat(40), pieces = Piece.entries + Piece.entries, apps = List(9) { "app$it" }, note = "n".repeat(900))
        val read = OwnCard.decode(OwnCard.encode(List(8) { card }))
        assertEquals(OwnCard.MAX_CARDS, read.size)
        assertEquals(listOf(OwnCard.MAX_NAME, OwnCard.MAX_PIECES, OwnCard.MAX_APPS, OwnCard.MAX_NOTE), read[0].run { listOf(name.length, pieces.size, apps.size, note.length) })
        assertEquals(1, OwnCard.decode("""[{"name":"b","pieces":[]}]""")[0].pieces.size)
        assertEquals(emptyList<OwnCard>(), OwnCard.decode("no"))
    }

    @Test
    fun aPieceMovesOnePlaceAndStopsAtTheEnds() {
        assertEquals(listOf("b", "a", "c"), listOf("a", "b", "c").moved("b", -1))
        assertEquals(listOf("a", "c", "b"), listOf("a", "b", "c").moved("b", 1))
        assertEquals(listOf("a", "b"), listOf("a", "b").moved("a", -1))
        assertEquals(listOf("a", "b"), listOf("a", "b").moved("b", 1))
    }
}
