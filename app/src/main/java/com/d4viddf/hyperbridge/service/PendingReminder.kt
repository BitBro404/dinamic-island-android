package com.d4viddf.hyperbridge.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** A message or a missed call nobody has opened. [stamp] changes when there is something new in it. */
data class PendingNotice(val key: String, val packageName: String, val name: String, val since: Long, val stamp: Long, val open: PendingIntent? = null)

/** Which pending notices to remind of, and when. Each one is told [MAX_TIMES] times at most. */
class ReminderPolicy {
    private class Told(val stamp: Long, val last: Long, val times: Int)

    private val told = HashMap<String, Told>()

    /** When to look again, or null when there is nothing left to remind of. */
    fun nextAt(pending: List<PendingNotice>, intervalMs: Long): Long? = left(pending).minOfOrNull { told.getValue(it.key).last + intervalMs }

    /** What to remind of now, the newest first. Empty while none has waited long enough. */
    fun take(pending: List<PendingNotice>, intervalMs: Long, now: Long): List<PendingNotice> {
        val at = nextAt(pending, intervalMs)
        if (at == null || at > now) return emptyList()
        return left(pending).sortedByDescending { it.since }.onEach {
            told[it.key] = Told(it.stamp, now, told.getValue(it.key).times + 1)
        }
    }

    private fun left(pending: List<PendingNotice>): List<PendingNotice> {
        told.keys.retainAll(pending.map { it.key }.toSet())
        pending.forEach { if (told[it.key]?.stamp != it.stamp) told[it.key] = Told(it.stamp, it.since, 0) }
        return pending.filter { told.getValue(it.key).times < MAX_TIMES }
    }

    companion object {
        const val MAX_TIMES = 3
        /** In minutes. */
        val INTERVALS = listOf(5, 15, 30)

        /** 0 is off. */
        fun minutes(saved: String?): Int = saved?.toIntOrNull()?.takeIf { it in INTERVALS } ?: 0
    }
}

/** Brings the pending notices back to the island for a moment, in silence. It only waits while the screen is on. */
class PendingReminder(
    private val context: Context,
    private val scope: CoroutineScope,
    private val minutesFlow: Flow<Int>,
    private val pending: () -> List<PendingNotice>,
    /** Whether the user can see it and does not mind. */
    private val canShow: () -> Boolean,
    onActiveChanged: (Boolean) -> Unit
) {
    private val policy = ReminderPolicy()
    private val island = BriefIsland(context, scope, BUSINESS, onActiveChanged = onActiveChanged)
    @Volatile private var minutes = 0
    private var job: Job? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = if (intent.action == Intent.ACTION_SCREEN_OFF) cancel() else restart()
    }

    fun start() {
        context.registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        scope.launch { minutesFlow.collect { minutes = it; restart() } }
    }

    fun stop() {
        runCatching { context.unregisterReceiver(screenReceiver) }
        cancel()
        island.hide()
    }

    /** [isPending] is only asked when it matters: this runs for every notice of the phone. */
    fun onPosted(isPending: () -> Boolean) {
        if (minutes > 0 && job?.isActive != true && isPending()) restart()
    }

    @Synchronized
    private fun cancel() {
        job?.cancel()
    }

    @Synchronized
    private fun restart() {
        job?.cancel()
        if (minutes == 0) return
        job = scope.launch {
            val interval = minutes * 60_000L
            // After unlocking, the capsule needs a moment to be there.
            delay(SETTLE_MS)
            while (true) {
                val now = System.currentTimeMillis()
                val at = policy.nextAt(pending(), interval) ?: break
                if (at > now) delay(at - now)
                else if (!canShow()) delay(RETRY_MS)
                else show(policy.take(pending(), interval, now))
            }
        }
    }

    private fun show(notices: List<PendingNotice>) {
        val newest = notices.firstOrNull() ?: return
        val open = newest.open?.let {
            val tap = Intent(context, IslandTapActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
                putExtra(IslandTapActivity.EXTRA_SBN_KEY, newest.key)
                putExtra(IslandTapActivity.EXTRA_BRIDGE_ID, NOTIFICATION_ID)
                putExtra(IslandTapActivity.EXTRA_ORIGINAL_INTENT, it)
            }
            PendingIntent.getActivity(context, NOTIFICATION_ID, tap, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        if (notices.size == 1) {
            val icon: Bitmap? = CapsuleIslands.app(context, newest.packageName).icon
            island.show("🔔", newest.name, context.getString(R.string.reminder_one), null, pill = newest.name, picture = icon, open = open)
        } else {
            val title = context.getString(R.string.reminder_many, notices.size)
            island.show("🔔", title, notices.joinToString(", ") { it.name }, null, pill = title, open = open)
        }
    }

    companion object {
        private const val BUSINESS = "hyperbridge_reminder"
        val NOTIFICATION_ID = BUSINESS.hashCode()
        private const val SETTLE_MS = 2_000L
        private const val RETRY_MS = 60_000L
    }
}
