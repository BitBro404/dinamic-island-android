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
        assertEquals(CapsuleStyle(width = CapsuleStyle.WIDTH.last, speed = 50, border = 1), odd)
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
        val screen = 375f
        for (width in listOf(20, 36, 60, 100)) for (x in listOf(-150, -40, 0, 40, 150)) for (isWide in listOf(false, true)) {
            val style = CapsuleStyle(width = width, offsetX = x)
            val (left, right) = style.edges(screen, isWide)
            assertTrue("$width $x $isWide", left >= -0.01f && right <= screen + 0.01f)
            val (from, to) = style.touchEdges(screen, 46f)
            assertTrue(from <= left + 0.01f && to >= right - 0.01f && from >= 0f && to <= screen)
        }
        assertTrue(CapsuleStyle(width = 60).restWidth(isWide = true) >= 0.6f)
        assertEquals(0f, CapsuleStyle(offsetY = -20).top(40f))
        assertEquals(0f, CapsuleStyle(openY = -60).openTop(40f))
    }

    @Test
    fun theBubbleGoesWhereItFits() {
        assertTrue(!CapsuleStyle().isBubbleLeft(375f, isWide = false, room = 46f))
        assertTrue(CapsuleStyle(offsetX = 150).isBubbleLeft(375f, isWide = false, room = 46f))
        assertTrue(!CapsuleStyle(width = 100).isBubbleLeft(375f, isWide = false, room = 46f))
    }

    @Test
    fun theCardAndTheCapsuleStayAsTheyWere() {
        val style = CapsuleStyle()
        assertEquals(351f, style.openWidth(375f))
        assertEquals(style.restTop(40f), style.top(40f))
        assertEquals(style.top(40f), style.openTop(40f))
        assertEquals(0.36f, style.restWidth(isWide = false))
        assertEquals(0.5f, style.restWidth(isWide = true))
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
        assertTrue("the short pill is for everyone", old.contracts)
        assertTrue(!old.wavy && !old.eventIcons && old.halo == CapsuleStyle.Halo.OFF && old.accentFrom == CapsuleStyle.AccentFrom.CONTENT)
        assertEquals(CapsuleStyle.HALO.last, CapsuleStyle.decode("""{"haloStrength":900}""").haloStrength)
    }
}
