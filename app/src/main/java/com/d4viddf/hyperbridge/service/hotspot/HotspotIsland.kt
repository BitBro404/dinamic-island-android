package com.d4viddf.hyperbridge.service.hotspot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.BridgeNotificationChannels
import com.d4viddf.hyperbridge.service.capsule.CapsuleEvent
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import java.util.Date

/** Only for the capsule: HyperOS already has an island of its own for the hotspot. The capsule reads the speed while it shows it. */
class HotspotIsland(private val context: Context) {
    private var text: String? = null
    private var shown: String? = null
    var isEnabled = false
        private set

    /** [noticeText] is null when the hotspot is off. */
    @Synchronized
    fun update(noticeText: String?) {
        if (noticeText == null) isDismissed = false
        text = noticeText
        refresh()
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        refresh()
    }

    private fun refresh() {
        val wanted = text.takeIf { isEnabled && !isDismissed }
        // The same notice again would bring back an island the user took away.
        if (wanted == shown) return
        if (shown == null) start = Start(Date(), Hotspot.traffic())
        shown = wanted
        if (wanted == null) CapsuleIslands.drop(NOTIFICATION_ID) else CapsuleIslands.take(context, NOTIFICATION_ID, build(Hotspot.devices(wanted)))
    }

    private fun build(devices: Int?): Notification {
        val settings = Intent("android.settings.TETHER_SETTINGS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val icon = ContextCompat.getDrawable(context, R.drawable.ic_toggle_hotspot)?.mutate()?.apply { setTint(GREEN) }?.toBitmap(ICON_PX, ICON_PX)
        return NotificationCompat.Builder(context, BridgeNotificationChannels.ACTIVE)
            .setSmallIcon(R.drawable.ic_toggle_hotspot)
            .setLargeIcon(icon)
            .setContentTitle(context.getString(R.string.panel_hotspot))
            .setContentText(devices?.let { context.resources.getQuantityString(R.plurals.hotspot_devices, it, it) })
            .setContentIntent(PendingIntent.getActivity(context, NOTIFICATION_ID, settings, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            // One more device is not a new notice.
            .setOnlyAlertOnce(true)
            .build().apply {
                extras.putString(CapsuleIslands.EXTRA_TYPE, CapsuleEvent.TYPE_HOTSPOT)
                devices?.let { extras.putInt(EXTRA_DEVICES, it) }
            }
    }

    class Start(val at: Date, val traffic: Hotspot.Traffic)

    companion object {
        val NOTIFICATION_ID = "hyperbridge_hotspot".hashCode()
        const val EXTRA_DEVICES = "hyper_hotspot_devices"
        private const val ICON_PX = 96
        private val GREEN = Color.parseColor("#34C759")

        /** Since when the card counts: the hotspot was turned on, or the app started with it on. */
        @Volatile var start: Start? = null
            private set

        /** The user took it away, so it stays away until the hotspot is turned off. */
        @Volatile private var isDismissed = false

        fun dismiss() {
            isDismissed = true
            CapsuleIslands.drop(NOTIFICATION_ID)
        }

        /** The unit the user chose. */
        var isMbps by mutableStateOf(true)

        /** The card with two blocks instead of the graph. */
        var isBlocks by mutableStateOf(false)
    }
}
