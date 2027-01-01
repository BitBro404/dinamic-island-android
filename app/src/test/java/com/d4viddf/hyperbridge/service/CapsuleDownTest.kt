package com.d4viddf.hyperbridge.service

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CapsuleDownTest {
    @Test
    fun warnsOnlyWhenTheCapsuleStaysDown() = runBlocking {
        val wanted = MutableStateFlow(true)
        val running = MutableStateFlow(false)
        val seen = mutableListOf<Boolean>()
        val job = launch { capsuleDown(wanted, running, graceMs = 300L).collect { seen += it } }

        delay(50)
        running.value = true // bound within the grace time
        delay(500)
        assertEquals(listOf(false), seen)

        running.value = false
        delay(600)
        assertEquals(listOf(false, true), seen)

        wanted.value = false // the user turned the capsule off
        delay(100)
        assertEquals(listOf(false, true, false), seen)
        job.cancel()
    }
}
