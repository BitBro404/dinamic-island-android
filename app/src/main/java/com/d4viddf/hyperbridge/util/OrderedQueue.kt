package com.d4viddf.hyperbridge.util

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Runs tasks one at a time, in the order they were added. A task that fails does not stop the next ones. */
internal class OrderedQueue(scope: CoroutineScope, private val onError: (Exception) -> Unit) {

    private val tasks = Channel<suspend () -> Unit>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (task in tasks) {
                try {
                    task()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    onError(e)
                }
            }
        }
    }

    fun add(task: suspend () -> Unit) {
        tasks.trySend(task)
    }
}
