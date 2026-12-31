package com.d4viddf.hyperbridge.service.gesture

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * What is at the cutout. Written by the listener service, read by the gesture strip in the same process.
 * [capsule]: the pill is replaced by the capsule of the app.
 */
data class IslandFront(val pill: Boolean = false, val other: Boolean = false, val capsule: Boolean = false) {
    companion object {
        val state = MutableStateFlow(IslandFront())
    }
}
