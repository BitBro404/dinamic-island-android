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
    fun theNewestThingLeads() {
        assertEquals(
            listOf(island(2), music, island(1), weather),
            CapsulePolicy.order(listOf(Island(1, since = 10), Island(2, since = 30)), 20, hasWeather = true)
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
    fun theChosenBubbleLeadsUntilSomethingNewerArrives() {
        val slots = listOf(music, island(1), weather)
        assertEquals(listOf(island(1), music, weather), CapsulePolicy.lead(slots, newest = 10, island(1), chosenAt = 20))
        assertEquals(slots, CapsulePolicy.lead(slots, newest = 10, island(1), chosenAt = 5))
        assertEquals(slots, CapsulePolicy.lead(slots, newest = 10, island(9), chosenAt = 20))
        assertEquals(slots, CapsulePolicy.lead(slots, newest = 10, null, chosenAt = 20))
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
}
