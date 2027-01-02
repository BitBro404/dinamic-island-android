package com.d4viddf.hyperbridge.service.capsule

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.os.SystemClock
import android.util.Log
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Turns what the output measures, in hundredths of a decibel, into 0..1. Songs are mixed so loud that they only move
 * a few decibels, and the volume of the phone counts too, so each moment is compared with the ones just before.
 */
internal class LoudnessScale {
    private var loudest = Float.NaN
    private var quietest = Float.NaN
    private var silentReads = 0

    /** False once the output has said nothing for a while: some apps do not let others measure theirs. */
    val hasSignal: Boolean get() = silentReads < SILENT_READS

    fun next(rms: Int): Float {
        if (rms <= SILENCE) {
            silentReads++
            return 0f
        }
        silentReads = 0
        val now = rms.toFloat()
        if (loudest.isNaN()) {
            loudest = now
            quietest = now
        }
        val drift = (loudest - quietest) * FORGETS
        loudest = maxOf(now, loudest - drift)
        quietest = minOf(now, quietest + drift)
        val range = maxOf(loudest - quietest, MIN_RANGE)
        return LOWEST + (1f - LOWEST) * (1f - (loudest - now) / range)
    }

    companion object {
        const val SILENCE = -9000
        const val SILENT_READS = 40
        /** Smaller changes than this are not a beat. */
        private const val MIN_RANGE = 200f
        private const val FORGETS = 0.01f
        /** The quiet parts of a song still move a little. */
        private const val LOWEST = 0.2f
    }
}

/** How loud the phone sounds right now. It only asks for the level: nothing is recorded, kept or sent. */
internal class SoundMeter(context: Context) : AutoCloseable {
    private val scale = LoudnessScale()
    private val measure = Visualizer.MeasurementPeakRms()
    /** Session 0 is everything the phone plays. */
    private val visualizer = if (!hasPermission(context)) null else runCatching {
        Visualizer(0).apply {
            measurementMode = Visualizer.MEASUREMENT_MODE_PEAK_RMS
            enabled = true
        }
    }.onFailure { Log.w("SoundMeter", "Cannot measure the sound: ${it.javaClass.simpleName}") }.getOrNull()

    fun read(): Float {
        if (visualizer?.getMeasurementPeakRms(measure) == Visualizer.SUCCESS) {
            val level = scale.next(measure.mRms)
            if (scale.hasSignal) return level
        }
        return madeUp(SystemClock.elapsedRealtime())
    }

    override fun close() {
        visualizer?.release()
    }

    companion object {
        fun hasPermission(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        /** Without the permission, or when the sound cannot be measured. */
        private fun madeUp(now: Long): Float = (0.35 + 0.45 * abs(sin(now / 240.0) * cos(now / 610.0))).toFloat()
    }
}
