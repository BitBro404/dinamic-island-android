package com.d4viddf.hyperbridge.service

import android.util.Log
import com.d4viddf.hyperbridge.service.diagnostics.DiagnosticsStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/** One failing task must not close the app or stop the others. Only the error type is kept: messages can quote a notification. */
internal fun islandServiceScope(dispatcher: CoroutineDispatcher): CoroutineScope =
    CoroutineScope(dispatcher + SupervisorJob() + CoroutineExceptionHandler { _, error ->
        val at = error.stackTrace.firstOrNull()
        Log.e("HyperBridgeDebug", "Service task failed: ${error.javaClass.name} at $at")
        DiagnosticsStore.record("SERVICE", "task-failed", reason = error.javaClass.simpleName)
    })
