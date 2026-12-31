package com.d4viddf.hyperbridge.util

import android.util.Log
import android.content.Context
import android.app.Notification
import android.content.pm.PackageManager
import androidx.core.app.NotificationManagerCompat
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.integration.shizuku.XmsfNetworkHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object ShizukuManager {
    
    private val _isShizukuRunning = MutableStateFlow(false)
    val isShizukuRunning: StateFlow<Boolean> = _isShizukuRunning.asStateFlow()

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        _isShizukuRunning.value = true
        updatePermissionState()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _isShizukuRunning.value = false
        _isPermissionGranted.value = false
    }

    private val requestPermissionResultListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        _isPermissionGranted.value = grantResult == PackageManager.PERMISSION_GRANTED
    }

    init {
        Shizuku.addBinderReceivedListener(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(requestPermissionResultListener)
        
        // Initial state check
        try {
            if (Shizuku.pingBinder()) {
                _isShizukuRunning.value = true
                updatePermissionState()
            }
        } catch (_: Exception) {
            _isShizukuRunning.value = false
        }
    }

    fun isShizukuInstalled(context: Context): Boolean {
        if (rikka.sui.Sui.isSui()) return true
        return try {
            context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun updatePermissionState() {
        _isPermissionGranted.value = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    fun requestPermission(context: Context, requestCode: Int) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                com.d4viddf.hyperbridge.integration.shizuku.requireShizukuPermissionGranted {
                    _isPermissionGranted.value = true
                    android.widget.Toast.makeText(context, "Shizuku Permission Granted!", android.widget.Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Error: " + e.message, android.widget.Toast.LENGTH_LONG).show()
                e.printStackTrace()
            }
        }
    }

    private var restoreNetworkJob: Job? = null
    private val notifyMutex = Mutex()
    private val notificationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Posts and removals share one queue: a removal must never overtake the post it follows.
    private val queue = OrderedQueue(notificationScope) {
        Log.e("HyperBridgeDebug", "Island update failed: ${it.javaClass.simpleName}")
    }

    @androidx.annotation.RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun notify(context: Context, id: Int, notification: Notification) =
        queue.add { notifyInPlace(context, id, notification) }

    /** Ordered, same-ID dispatch used by the stateful island update pipeline. */
    @androidx.annotation.RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    suspend fun notifyInPlace(context: Context, id: Int, notification: Notification) {
        if (!CapsuleIslands.take(context, id, notification)) {
            withWorkaround(context) { NotificationManagerCompat.from(context).notify(id, notification) }
        }
    }

    fun cancel(context: Context, id: Int) =
        queue.add {
            CapsuleIslands.drop(id)
            withWorkaround(context) { NotificationManagerCompat.from(context).cancel(id) }
        }

    @androidx.annotation.RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun notifyWithCancel(context: Context, id: Int, notification: Notification) = queue.add {
        if (!CapsuleIslands.take(context, id, notification)) withWorkaround(context) {
            NotificationManagerCompat.from(context).cancel(id)
            delay(20) // Give it a moment to clear
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    /** Queued like the rest, without the network workaround. */
    @androidx.annotation.RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun notifyPlain(context: Context, id: Int, notification: Notification) =
        queue.add {
            if (!CapsuleIslands.take(context, id, notification)) NotificationManagerCompat.from(context).notify(id, notification)
        }

    /** Queued like the rest, without the network workaround. */
    fun cancelPlain(context: Context, id: Int) =
        queue.add { cancelInPlace(context, id) }

    fun cancelInPlace(context: Context, id: Int) {
        CapsuleIslands.drop(id)
        NotificationManagerCompat.from(context).cancel(id)
    }

    /** Moves the islands between HyperOS and the capsule of the app. */
    @androidx.annotation.RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun setCapsule(context: Context, active: Boolean) = queue.add {
        val manager = NotificationManagerCompat.from(context)
        CapsuleIslands.setActive(context, active).forEach { (id, notification) ->
            if (active) manager.cancel(id) else manager.notify(id, notification.withoutFloat())
        }
    }

    /** An island that only changes place has nothing new to say, so its card stays closed. */
    private fun Notification.withoutFloat(): Notification = clone().apply {
        extras.getString("miui.focus.param")?.let {
            extras.putString("miui.focus.param", it.replace("\"islandFirstFloat\":true", "\"islandFirstFloat\":false"))
        }
    }

    private suspend fun withWorkaround(context: Context, action: suspend () -> Unit) {
        val enabled = _isPermissionGranted.value && AppPreferences(context).isShizukuWorkaroundEnabled.first()
        notifyMutex.withLock {
            if (!enabled) return@withLock action()
            restoreNetworkJob?.cancel()
            XmsfNetworkHelper.setXmsfNetworkingEnabled(context, false)
            delay(50)
            action()
            restoreNetworkJob = notificationScope.launch {
                delay(1000)
                XmsfNetworkHelper.setXmsfNetworkingEnabled(context, true)
            }
        }
    }
}
