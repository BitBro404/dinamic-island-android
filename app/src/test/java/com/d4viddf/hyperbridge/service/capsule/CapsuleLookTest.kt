package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleLookTest {
    private val covers = listOf(Color.Red, Color.Blue, Color.Yellow, Color.White, Color.Black, Color(0xFF123456), Color(0xFF2E7D32))

    @Test
    fun theAccentStandsOutOnEveryBackground() {
        for (background in covers + Color.Gray) for (accent in covers) {
            val shown = Ink.on(background).accent(accent)
            assertTrue("$accent on $background", Ink.contrast(shown, background) >= 3f)
        }
        assertEquals("a readable color stays as it is", Color.Yellow, Ink.on(Color.Black).accent(Color.Yellow))
        assertEquals("a grey cover has no accent", Color.White, Ink.on(Color.Black).accent(null))
    }

    @Test
    fun textCanBeReadOverTheBrightestPartOfTheCard() {
        for (accent in covers) {
            val brightest = capsuleGlow(CapsuleStyle(), CapsuleTint.MUSIC, accent).compositeOver(Color.Black)
            val ink = Ink.on(brightest)
            assertTrue("$accent", Ink.contrast(ink.main, brightest) >= 4.5f)
            assertTrue("$accent", Ink.contrast(ink.soft.compositeOver(brightest), brightest) >= 4.5f)
        }
    }

    @Test
    fun aColorTheUserChoseHasNoGlow() {
        val chosen = CapsuleStyle(tints = mapOf(CapsuleTint.MUSIC.name to "#FF00FF00"))
        assertEquals(Color.Transparent, capsuleGlow(chosen, CapsuleTint.MUSIC, Color.Red))
        assertEquals(Color.Transparent, capsuleGlow(CapsuleStyle(background = CapsuleStyle.Background.CUSTOM), null, Color.Red))
        assertTrue(capsuleGlow(chosen, CapsuleTint.CALL, Color.Red).alpha > 0f)
    }

    @Test
    fun theSongMovesOnlyWhilePlayingAndNeverPastItsEnd() {
        fun at(isPlaying: Boolean, now: Long, speed: Float = 1f) = songPosition(10_000, updatedAt = 1_000, speed, isPlaying, now, duration = 60_000)
        assertEquals(15_000, at(isPlaying = true, now = 6_000))
        assertEquals(20_000, at(isPlaying = true, now = 6_000, speed = 2f))
        assertEquals(10_000, at(isPlaying = false, now = 6_000))
        assertEquals(60_000, at(isPlaying = true, now = 900_000))
        assertEquals("1:05", clockTime(65))
        assertEquals("1:00:00", clockTime(3600))
    }
}
