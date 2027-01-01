package com.d4viddf.hyperbridge.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.d4viddf.hyperbridge.MainActivity
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.receiver.ListenerReconnectReceiver

/**
 * The notifications HyperBridge posts about itself. Listener down and not reconnected: opens the
 * diagnostics screen and offers a one-tap reconnect (#330). Capsule down: opens the accessibility settings.
 */
object ServiceHealthNotifier {
    private const val TAG = "HyperBridgeDebug"

    /** Negative so it can never collide with hash-derived bridge ids or the widget id range. */
    const val LISTENER_DOWN_ID = -20301
    const val CAPSULE_DOWN_ID = -20302
    const val EXTRA_OPEN_DIAGNOSTICS = "open_diagnostics"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            BridgeNotificationChannels.SERVICE_HEALTH,
            context.getString(R.string.channel_service_health),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { setShowBadge(false) }
        manager.createNotificationChannel(channel)
    }

    fun showListenerDown(context: Context) {
        ensureChannel(context)
        val openDiagnostics = PendingIntent.getActivity(
            context,
            LISTENER_DOWN_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra(EXTRA_OPEN_DIAGNOSTICS, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val reconnect = PendingIntent.getBroadcast(
            context,
            LISTENER_DOWN_ID,
            Intent(context, ListenerReconnectReceiver::class.java).apply {
                action = ListenerReconnectReceiver.ACTION_RECONNECT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = context.getString(R.string.listener_down_text)
        val notification = NotificationCompat.Builder(context, BridgeNotificationChannels.SERVICE_HEALTH)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.listener_down_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setContentIntent(openDiagnostics)
            .addAction(0, context.getString(R.string.listener_down_action_reconnect), reconnect)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        post(context, LISTENER_DOWN_ID, notification)
    }

    /** HyperOS removes the accessibility permission when it force-stops the app, and only the user can give it back. */
    fun showCapsuleDown(context: Context) {
        ensureChannel(context)
        val openSettings = PendingIntent.getActivity(
            context,
            CAPSULE_DOWN_ID,
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = context.getString(R.string.capsule_down_text)
        val notification = NotificationCompat.Builder(context, BridgeNotificationChannels.SERVICE_HEALTH)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.capsule_down_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .setContentIntent(openSettings)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        post(context, CAPSULE_DOWN_ID, notification)
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Cannot post service health notification: ${e.message}")
        }
    }

    fun cancel(context: Context, id: Int = LISTENER_DOWN_ID) {
        try {
            NotificationManagerCompat.from(context).cancel(id)
        } catch (_: Exception) {
        }
    }
}
