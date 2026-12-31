package com.d4viddf.hyperbridge.service.gesture

import kotlin.math.abs

enum class IslandGesture { TAP, SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN }

object IslandGestureClassifier {
    /**
     * [slop] is how far a finger may drift and still tap. The island touches the top edge, so an
     * upward swipe has little room: it needs the same distance as a tap's limit and no more.
     */
    fun classify(dx: Float, dy: Float, slop: Float): IslandGesture = when {
        abs(dx) <= slop && abs(dy) <= slop -> IslandGesture.TAP
        abs(dx) > abs(dy) -> if (dx < 0) IslandGesture.SWIPE_LEFT else IslandGesture.SWIPE_RIGHT
        dy < 0 -> IslandGesture.SWIPE_UP
        else -> IslandGesture.SWIPE_DOWN
    }
}
