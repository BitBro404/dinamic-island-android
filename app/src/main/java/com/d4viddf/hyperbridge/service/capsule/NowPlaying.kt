package com.d4viddf.hyperbridge.service.capsule

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.scale
import com.d4viddf.hyperbridge.service.NotificationReaderService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class NowPlaying(
    val controller: MediaController,
    val title: String,
    val artist: String?,
    val cover: Bitmap?,
    /** From the [cover]. */
    val accent: Color?,
    /** In milliseconds; 0 when the player does not say, as with a live stream. */
    val duration: Long,
    val isPlaying: Boolean,
    /** When the music started, so a newer island can go before it. */
    val since: Long
)

/** Where the song is at [now]. Players only say it when something changes, so the time since then is added. */
internal fun songPosition(position: Long, updatedAt: Long, speed: Float, isPlaying: Boolean, now: Long, duration: Long): Long {
    val moved = if (isPlaying) ((now - updatedAt) * speed).toLong() else 0L
    return (position + moved).coerceIn(0L, duration)
}

/** The song that is playing. A paused one stays for a moment, so it can be resumed from the capsule. */
class NowPlayingSource(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val state = MutableStateFlow<NowPlaying?>(null)
    val current: StateFlow<NowPlaying?> = state

    private var controllers = emptyList<MediaController>()
    private var started = false
    private val forgetPaused = Runnable { state.value = null }
    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(playback: PlaybackState?) = update()
        override fun onMetadataChanged(metadata: MediaMetadata?) = update()
        override fun onSessionDestroyed() = update()
    }
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

    /** Does nothing without notification access; the caller tries again later. */
    fun start() {
        if (started) return
        val listener = ComponentName(context, NotificationReaderService::class.java)
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsListener, listener, handler)
            started = true
            follow(manager.getActiveSessions(listener))
        }.onFailure { Log.w(TAG, "No access to the players: ${it.javaClass.simpleName}") }
    }

    fun stop() {
        if (!started) return
        started = false
        manager.removeOnActiveSessionsChangedListener(sessionsListener)
        follow(emptyList())
        handler.removeCallbacks(forgetPaused)
        state.value = null
    }

    private fun follow(active: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = active
        controllers.forEach { it.registerCallback(callback, handler) }
        update()
    }

    private fun update() {
        val playing = controllers.firstOrNull { it.playbackState?.isActive == true }
        val previous = state.value
        val controller = playing
            ?: controllers.firstOrNull { previous != null && it.sessionToken == previous.controller.sessionToken }
        val metadata = controller?.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        handler.removeCallbacks(forgetPaused)
        if (controller == null || title == null) {
            state.value = null
            return
        }
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val isSameSong = previous?.title == title && previous.artist == artist
        // Players repeat the metadata often, so the cover is only scaled once per song.
        val isSameCover = isSameSong && previous.cover != null
        val cover = if (isSameCover) previous.cover else art?.let(::squareCover)
        state.value = NowPlaying(
            controller, title, artist,
            cover = cover,
            accent = if (isSameCover) previous.accent else cover?.let(::vividColor),
            duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L),
            isPlaying = playing != null,
            since = previous?.since ?: SystemClock.elapsedRealtime()
        )
        if (playing == null) handler.postDelayed(forgetPaused, PAUSED_MS)
    }

    /** Video thumbnails are wide, so the middle is cut out before scaling. */
    private fun squareCover(art: Bitmap): Bitmap {
        val side = minOf(art.width, art.height)
        return Bitmap.createBitmap(art, (art.width - side) / 2, (art.height - side) / 2, side, side).scale(COVER_PX, COVER_PX)
    }

    private companion object {
        const val TAG = "NowPlaying"
        const val COVER_PX = 256
        const val PAUSED_MS = 30_000L
    }
}
