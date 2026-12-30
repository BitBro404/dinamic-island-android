package com.d4viddf.hyperbridge.util

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Collections

class OrderedQueueTest {
    private val scope = CoroutineScope(Dispatchers.Default + Job())
    private val done = Collections.synchronizedList(mutableListOf<Int>())
    private val errors = Collections.synchronizedList(mutableListOf<Exception>())
    private val queue = OrderedQueue(scope) { errors += it }

    @After
    fun tearDown() = scope.cancel()

    private fun waitForAll() = runBlocking {
        val end = CompletableDeferred<Unit>()
        queue.add { end.complete(Unit) }
        withTimeout(5_000) { end.await() }
    }

    @Test
    fun aSlowTaskIsNotOvertaken() {
        queue.add { delay(50); done += 1 }
        queue.add { done += 2 }
        queue.add { delay(10); done += 3 }
        queue.add { done += 4 }
        waitForAll()
        assertEquals(listOf(1, 2, 3, 4), done.toList())
    }

    @Test
    fun aFailureDoesNotStopTheNextTask() {
        queue.add { error("boom") }
        queue.add { done += 1 }
        waitForAll()
        assertEquals(1, errors.size)
        assertEquals(listOf(1), done.toList())
    }
}
