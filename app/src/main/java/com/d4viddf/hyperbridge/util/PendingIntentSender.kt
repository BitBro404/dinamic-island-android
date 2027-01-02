package com.d4viddf.hyperbridge.util

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.d4viddf.hyperbridge.service.NotificationReaderService
import com.d4viddf.hyperbridge.service.capsule.packageOf

/**
 * Sends another app's PendingIntent with our background-activity-launch privilege lent to it.
 *
 * Whenever *we* are the sender (a tap that reaches us as a broadcast, a VPN disconnect button),
 * an activity PendingIntent is silently dropped on API 34+ unless the sender opts in, and since
 * API 35 creators deny it by default (#359). Harmless for broadcast/service PendingIntents.
 *
 * @throws PendingIntent.CanceledException like [PendingIntent.send].
 */
fun PendingIntent.sendAllowingBackgroundLaunch() {
    val mode = if (Build.VERSION.SDK_INT >= 36) {
        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
    } else {
        @Suppress("DEPRECATION")
        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
    }
    val options = ActivityOptions.makeBasic()
        .setPendingIntentBackgroundActivityStartMode(mode)
    send(options.toBundle())
}

/**
 * For when the intent an island was made with is gone: an app that updates its notification cancels the one before
 * (Instagram does so a second after each message). Opens what the notification points to now, or else the app.
 */
fun Context.openSource(sourceKey: String?): Boolean {
    val current = sourceKey?.let { NotificationReaderService.instance?.currentSource(it) }?.contentIntent
    if (current != null && runCatching { current.sendAllowingBackgroundLaunch() }.isSuccess) return true
    val launch = packageOf(sourceKey)?.let(packageManager::getLaunchIntentForPackage) ?: return false
    return runCatching { startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
}
