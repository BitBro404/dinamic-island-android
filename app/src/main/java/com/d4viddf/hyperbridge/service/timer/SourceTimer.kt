package com.d4viddf.hyperbridge.service.timer

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Locale
import kotlin.math.abs

/**
 * A timer or stopwatch as the clock app reports it. [at] is when a countdown ends or a stopwatch
 * started. [total] is the countdown's full length, null when the app does not tell.
 */
data class SourceTimer(
    val isCountdown: Boolean,
    val isPaused: Boolean,
    val at: Long,
    val total: Long?,
    private val pausedAt: Long
) {
    /** Remaining time of a countdown, elapsed time of a stopwatch. */
    fun shownMillis(now: Long): Long {
        val current = if (isPaused) pausedAt else now
        return (if (isCountdown) at - current else current - at).coerceAtLeast(0)
    }

    /** Elapsed share of a countdown. */
    fun percent(now: Long): Int? {
        if (!isCountdown || total == null) return null
        return (100 - shownMillis(now) * 100 / total).toInt().coerceIn(0, 100)
    }

    companion object {
        /** [focusParam] is Xiaomi's `miui.focus.param`; type 1/2 is a stopwatch running/paused, -1/-2 a countdown. */
        fun resolve(focusParam: String?, notificationWhen: Long, isRunning: Boolean, now: Long): SourceTimer =
            focusParam?.let(::parse) ?: SourceTimer(notificationWhen > now, !isRunning, notificationWhen, null, now)

        /**
         * The full length of a countdown whose progress bar counts its seconds, or null when the bar
         * measures something else, such as the sets done. [leftMillis] is as of when it was posted.
         */
        fun totalFromProgress(max: Int, progress: Int, leftMillis: Long): Long? =
            (max * 1000L).takeIf { max > 0 && abs((max - progress) * 1000L - leftMillis) <= 2_500 }

        /** Xiaomi's clock drops the standard chronometer flag while paused, but keeps its own timer data. */
        fun isClockTimer(packageName: String, focusParam: String?): Boolean =
            packageName == "com.android.deskclock" && focusParam?.let(::parse) != null

        private fun parse(focusParam: String): SourceTimer? = runCatching {
            val root = Json.parseToJsonElement(focusParam).jsonObject
            fun number(key: String) = root[key]?.jsonPrimitive?.longOrNull
            val type = number("timerType")?.takeIf { abs(it) in 1..2 } ?: return null
            SourceTimer(
                isCountdown = type < 0,
                isPaused = abs(type) == 2L,
                at = number("timerWhen") ?: return null,
                total = number("timerTotal")?.takeIf { type < 0 && it > 0 },
                pausedAt = number("timerSystemCurrent") ?: return null
            )
        }.getOrNull()
    }
}

fun formatClock(millis: Long): String {
    val seconds = millis.coerceAtLeast(0) / 1000
    val hours = seconds / 3600
    val rest = String.format(Locale.US, "%02d:%02d", seconds / 60 % 60, seconds % 60)
    return if (hours > 0) "$hours:$rest" else rest
}
