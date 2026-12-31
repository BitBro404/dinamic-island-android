package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.service.capsule.SideStyle.Shows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SideStyleTest {
    private val hour = SideStyle(Shows.HOUR)
    private val icon = SideStyle(Shows.ICON, icon = "Home")
    private val nothing = SideStyle(Shows.NOTHING)

    @Test
    fun eachSideTakesTheClosestOne() {
        val style = CapsuleStyle().withSide("ALL", true, hour).withSide("ALL", false, hour).withSide("MESSAGE", true, icon).withSide("com.a", false, nothing)
        assertEquals(SidesStyle(hour, hour), style.sidesOf(null, null))
        assertEquals(SidesStyle(hour, hour), style.sidesOf(SideScope.MUSIC, "com.b"))
        assertEquals(SidesStyle(icon, hour), style.sidesOf(SideScope.MESSAGE, "com.b"))
        assertEquals(SidesStyle(icon, nothing), style.sidesOf(SideScope.MESSAGE, "com.a"))
        assertEquals(SidesStyle(), CapsuleStyle().sidesOf(SideScope.CALL, "com.a"))
    }

    @Test
    fun aSideWithoutItsOwnLeavesNoTrace() {
        val style = CapsuleStyle().withSide("com.a", true, icon)
        assertEquals(CapsuleStyle(), style.withSide("com.a", true, null))
    }

    @Test
    fun everyTintHasAScope() = CapsuleTint.entries.forEach { SideScope.valueOf(it.name) }

    @Test
    fun savedSidesComeBackInsideTheirLimits() {
        val style = CapsuleStyle(wideWidth = 70).withSide("ALL", true, icon.copy(x = -12, y = 4, color = "#FFFF0000"))
        assertEquals(style, CapsuleStyle.decode(style.encode()))
        val read = CapsuleStyle.decode("""{"sides":{"ALL":{"left":{"shows":"LATER","icon":"Gone","x":900,"iconSize":1}}}}""").sides.getValue("ALL").left
        assertEquals(SideStyle(Shows.AUTO, CapsuleIcon.FIRST, x = SideStyle.X.last, iconSize = SideStyle.SIZE.first), read)
    }

    @Test
    fun onlyALongTextNeedsAWideCapsule() {
        val text = { shows: Shows -> if (shows == Shows.TITLE) "A long title" else null }
        assertTrue(SidesStyle().isWide(true, text))
        assertFalse(SidesStyle().isWide(false, text))
        assertFalse(SidesStyle(hour, nothing).isWide(true, text))
        assertTrue(SidesStyle(hour, SideStyle(Shows.TITLE)).isWide(false, text))
        assertTrue(SidesStyle(hour, null).isWide(true, text))
    }

    @Test
    fun iconsAreFoundInBothLanguagesAndWithoutAccents() {
        assertEquals(CapsuleIcon.all.size, CapsuleIcon.byName.size)
        assertTrue(CapsuleIcon.all.size >= 200)
        listOf("corazon", "Corazón", "heart").forEach { assertTrue(it, CapsuleIcon.byName.getValue("Favorite").matches(it)) }
        assertFalse(CapsuleIcon.byName.getValue("Home").matches("corazon"))
    }
}
