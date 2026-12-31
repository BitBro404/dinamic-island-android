package com.d4viddf.hyperbridge.service.gesture

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandGestureClassifierTest {
    private fun of(dx: Float, dy: Float) = IslandGestureClassifier.classify(dx, dy, slop = 20f)

    @Test
    fun aSmallDriftIsStillATap() = assertEquals(IslandGesture.TAP, of(20f, -20f))

    @Test
    fun sidewaysSwipesDependOnDirection() {
        assertEquals(IslandGesture.SWIPE_RIGHT, of(90f, 30f))
        assertEquals(IslandGesture.SWIPE_LEFT, of(-90f, -30f))
    }

    @Test
    fun verticalSwipesDependOnDirection() {
        assertEquals(IslandGesture.SWIPE_UP, of(10f, -40f))
        assertEquals(IslandGesture.SWIPE_DOWN, of(10f, 40f))
    }
}
