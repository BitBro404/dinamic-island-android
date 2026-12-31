package com.d4viddf.hyperbridge.service.capsule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapsuleStyleTest {
    private fun content(progress: Int? = null) = IslandContent(
        leftPic = null, leftText = null, rightPic = null, rightText = null, clock = null, progress = progress,
        smallPic = null, title = null, detail = null, cardPic = null, actions = emptyList(), color = null, opensFor = 0
    )

    @Test
    fun survivesBeingSaved() {
        val style = CapsuleStyle(
            width = 40, height = 120, offsetX = -5, offsetY = 3, corners = 20, border = 2, opacity = 70,
            background = CapsuleStyle.Background.COVER, tints = mapOf(CapsuleTint.CALL.name to "#FF00FF00"),
            cover = CapsuleStyle.CoverShape.CIRCLE, spins = true, speed = 150
        )
        assertEquals(style, CapsuleStyle.decode(style.encode()))
        assertEquals(CapsuleStyle(), CapsuleStyle.decode(CapsuleStyle().encode()))
    }

    @Test
    fun savedValuesThatCannotBeUsedDoNotBreakTheCapsule() {
        listOf(null, "", "{", "[]").forEach { assertEquals(CapsuleStyle(), CapsuleStyle.decode(it)) }
        val odd = CapsuleStyle.decode("""{"width":900,"speed":0,"background":"PLAID","later":1,"border":1}""")
        assertEquals(CapsuleStyle(width = 46, speed = 50, border = 1), odd)
    }

    @Test
    fun theDefaultCoversTheIslandOfHyperOs() {
        // Measured on a 130 px bar: its outline goes from 5 to 118.
        val style = CapsuleStyle()
        assertTrue(style.restTop(130f) < 5f)
        assertTrue(style.restTop(130f) + style.restHeight(130f) > 119f)
    }

    @Test
    fun everySizeStaysOnTheScreen() {
        listOf(CapsuleStyle.HEIGHT.first, CapsuleStyle.HEIGHT.last).forEach {
            assertTrue(CapsuleStyle(height = it).restTop(130f) >= 0f)
        }
        val widest = CapsuleStyle(width = CapsuleStyle.WIDTH.last)
        // On a screen of 375 dp with a bubble of 46 dp and its gap, moved to the right as far as it goes.
        assertTrue(375 * (1 + widest.restWidth(isWide = true)) / 2 + CapsuleStyle.OFFSET_X.last + 46 <= 375)
        assertTrue(widest.restWidth(isWide = true) > widest.restWidth(isWide = false))
    }

    @Test
    fun everyIslandGetsTheColorOfItsKind() {
        assertEquals(CapsuleTint.CALL, CapsuleTint.of("CALL", isCharging = false, content()))
        assertEquals(CapsuleTint.CHARGING, CapsuleTint.of(null, isCharging = true, content(progress = 50)))
        assertEquals(CapsuleTint.PROGRESS, CapsuleTint.of(null, isCharging = false, content(progress = 50)))
        assertEquals(null, CapsuleTint.of("STANDARD", isCharging = false, content()))
    }

    @Test
    fun onlyChangesTwoIconsCanTellAreEvents() {
        assertEquals(CapsuleEvent.ON, CapsuleEvent.of(CapsuleEvent.TYPE_ON, isCharging = false))
        assertEquals(CapsuleEvent.OFF, CapsuleEvent.of(CapsuleEvent.TYPE_OFF, isCharging = false))
        assertEquals(CapsuleEvent.CHARGING, CapsuleEvent.of(null, isCharging = true))
        listOf(null, "MESSAGE").forEach { assertEquals(null, CapsuleEvent.of(it, isCharging = false)) }
    }

    @Test
    fun aStyleSavedBeforeTheNewOptionsLooksTheSame() {
        val old = CapsuleStyle.decode("""{"cover":"CIRCLE","spins":true}""")
        assertEquals(CapsuleStyle(cover = CapsuleStyle.CoverShape.CIRCLE, spins = true), old)
        assertTrue(!old.wavy && !old.eventIcons && old.halo == CapsuleStyle.Halo.OFF && old.accentFrom == CapsuleStyle.AccentFrom.CONTENT)
        assertEquals(CapsuleStyle.HALO.last, CapsuleStyle.decode("""{"haloStrength":900}""").haloStrength)
    }
}
