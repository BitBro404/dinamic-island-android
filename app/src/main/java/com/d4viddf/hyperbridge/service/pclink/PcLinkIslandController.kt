package com.d4viddf.hyperbridge.service.pclink

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.BriefIsland
import kotlinx.coroutines.CoroutineScope

/** Short island when KDE Connect, Link to Windows or a similar app connects to a computer. */
class PcLinkIslandController(
    private val context: Context,
    scope: CoroutineScope,
    onIslandActiveChanged: (Boolean) -> Unit
) {
    private val island = BriefIsland(context, scope, BUSINESS, onActiveChanged = onIslandActiveChanged)
    private val announcements = PcLinkAnnouncements()
    private var pending = emptySet<String>()

    // HyperOS keeps an island added with the screen off hidden, so it waits for SCREEN_ON.
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context, intent: Intent) = showPending()
    }

    fun start() {
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_SCREEN_ON))
    }

    @Synchronized
    fun onSourceNotificationPosted(sbn: StatusBarNotification) {
        val computers = computers(sbn) ?: return
        val new = announcements.onStatus(sbn.packageName, computers, SystemClock.elapsedRealtime())
        pending = if (computers.isEmpty()) emptySet() else pending + new
        showPending()
    }

    @Synchronized
    fun onSourceNotificationRemoved(sbn: StatusBarNotification) {
        if (computers(sbn) == null) return
        announcements.onStatus(sbn.packageName, emptySet(), SystemClock.elapsedRealtime())
        pending = emptySet()
    }

    @Synchronized
    private fun showPending() {
        if (pending.isEmpty() || context.getSystemService(PowerManager::class.java)?.isInteractive != true) return
        island.show("💻", context.getString(R.string.pc_link_title), pending.joinToString(", "), null)
        pending = emptySet()
    }

    fun stop() {
        runCatching { context.unregisterReceiver(receiver) }
        island.hide()
    }

    companion object {
        private const val BUSINESS = "hyperbridge_pc_link"
        val NOTIFICATION_ID = BUSINESS.hashCode()

        fun computers(sbn: StatusBarNotification): Set<String>? {
            val extras = sbn.notification.extras
            return PcLinkNotice.computers(
                sbn.packageName, sbn.notification.channelId,
                extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            )
        }
    }
}
