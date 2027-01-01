package com.d4viddf.hyperbridge.service

import com.d4viddf.hyperbridge.ui.panel.WeatherActivity
import com.d4viddf.hyperbridge.service.gesture.IslandFront
import com.d4viddf.hyperbridge.service.gesture.IslandGestureService
import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.graphics.createBitmap
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.integration.xiaomi.HyperIslandProtocolOptions
import com.d4viddf.hyperbridge.integration.xiaomi.KEYGUARD_ISLAND_PROPERTY
import com.d4viddf.hyperbridge.integration.xiaomi.buildJsonParam
import com.d4viddf.hyperbridge.models.HyperIslandData
import com.d4viddf.hyperbridge.service.weather.Weather
import com.d4viddf.hyperbridge.service.weather.WeatherSource
import com.d4viddf.hyperbridge.ui.panel.PanelActivity
import com.d4viddf.hyperbridge.util.ShizukuManager
import com.d4viddf.hyperbridge.util.emojiBitmap
import io.github.d4viddf.hyperisland_kit.HyperAction
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.HyperPicture
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds


/** True once the capsule is wanted but its service has stayed down for [graceMs]; binding takes a moment at startup. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun capsuleDown(wanted: Flow<Boolean>, running: Flow<Boolean>, graceMs: Long = 10_000L): Flow<Boolean> =
    wanted.combine(running) { want, up -> want && !up }
        .distinctUntilChanged()
        .transformLatest { down ->
            if (down) delay(graceMs)
            emit(down)
        }

class PermanentIslandManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val preferences: AppPreferences
) {
    private val TAG = "HyperBridgeDebug"

    companion object {
        const val PERMANENT_BRIDGE_ID = 9999
        // The dismiss path posts 9999 right after cancelling the previous focus
        // island. Delaying the post lets HyperOS finish tearing that island down,
        // otherwise it can swallow the re-post and leave 9999 posted but hidden.
        private const val DISPATCH_DELAY_MS = 700L
        private const val ACTION_PANEL = "open_panel"
        private const val PIC_WEATHER = "weather_icon"
        private const val PIC_BADGE_BLANK = "weather_badge_blank"
    }

    private var isWeatherEnabled = false
    private val weatherSource = WeatherSource(context, scope) {
        synchronized(this) { if (isIslandActive && pendingDispatchJob == null && mayRefresh()) dispatchPermanentIsland() }
    }
    private var isPermanentIslandEnabled = false
    private var isIslandActive = false
    private var currentRealNotifications = 0

    fun isIslandActive(): Boolean = isIslandActive
    private var hasNativeIsland = false
    /** The user swiped the pill in front of an island that HyperOS draws. */
    private var isRaised = false
    private var currentWidth = 0
    private var isHideInLandscapeEnabled = false
    private var showOnLockscreen = false
    private var isKeyguardLocked = false
    private var isOwnCapsule = false
    private var pendingDispatchJob: Job? = null
    // Whether 9999 is posted right now, so a dispatch can tell a fresh add from an in-place update.
    private var isPosted = false
    // A fresh add that came up while the screen was off, held until SCREEN_ON.
    private var addOnScreenOn = false

    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)

    // KeyguardLockedStateListener needs the privileged SUBSCRIBE_TO_KEYGUARD_LOCKED_STATE, so lock
    // state is re-queried on SCREEN_ON / USER_PRESENT instead. SCREEN_OFF is deliberately ignored:
    // an island added while the screen is off keeps a hidden view after wake (neither an in-place
    // update nor leaving it alone brings it back), so the keyguard pill is posted on SCREEN_ON.
    // The same holds for every other fresh add (e.g. the re-post after a WhatsApp island ends with
    // the screen off), so dispatchPermanentIsland holds those and they are posted here too.
    private val screenReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(context: Context, intent: Intent) {
            val locked = keyguardManager?.isKeyguardLocked == true
            synchronized(this@PermanentIslandManager) {
                if (addOnScreenOn && intent.action == Intent.ACTION_SCREEN_ON) {
                    isKeyguardLocked = locked
                    addOnScreenOn = false
                    if (isIslandActive && desiredActive()) {
                        // Nothing was cancelled just before, so post without the anti-swallow delay.
                        val jobToCancel = pendingDispatchJob
                        pendingDispatchJob = null
                        jobToCancel?.cancel()
                        dispatchPermanentIsland()
                    } else {
                        updateStateLocked()
                    }
                    return
                }
                if (isKeyguardLocked == locked) return
                isKeyguardLocked = locked
                if (locked && !isIslandActive && desiredActive()) {
                    // Nothing was cancelled just before, so skip the anti-swallow delay: the pill
                    // should be there as the keyguard fades in, not 0.7 s later.
                    val jobToCancel = pendingDispatchJob
                    pendingDispatchJob = null
                    jobToCancel?.cancel()
                    isIslandActive = true
                    dispatchPermanentIsland()
                } else {
                    updateStateLocked()
                    // The property only counts when the island is added, so switch it with a re-post.
                    if (showOnLockscreen && isIslandActive && isPosted) {
                        removePermanentIsland()
                        scheduleDispatchLocked()
                    }
                }
            }
        }
    }

    init {
        isKeyguardLocked = keyguardManager?.isKeyguardLocked == true
        context.registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        scope.launch {
            preferences.isPermanentIslandEnabledFlow.collectLatest { enabled ->
                synchronized(this@PermanentIslandManager) {
                    if (isPermanentIslandEnabled != enabled) {
                        isPermanentIslandEnabled = enabled
                        updateStateLocked()
                    }
                }
            }
        }
        scope.launch {
            // Without the accessibility service nobody draws the capsule, so the pill has to come back.
            preferences.ownCapsuleFlow.combine(IslandGestureService.isRunning, Boolean::and).collectLatest { enabled ->
                synchronized(this@PermanentIslandManager) {
                    if (isOwnCapsule != enabled) {
                        isOwnCapsule = enabled
                        updateStateLocked()
                    }
                }
            }
        }
        scope.launch {
            capsuleDown(preferences.ownCapsuleFlow, IslandGestureService.isRunning).collect { down ->
                if (down) ServiceHealthNotifier.showCapsuleDown(context)
                else ServiceHealthNotifier.cancel(context, ServiceHealthNotifier.CAPSULE_DOWN_ID)
            }
        }
        scope.launch {
            preferences.weatherIslandFlow.collectLatest { enabled ->
                synchronized(this@PermanentIslandManager) {
                    if (isWeatherEnabled != enabled) {
                        isWeatherEnabled = enabled
                        if (enabled) weatherSource.refreshIfStale() else weatherSource.clear()
                        if (isIslandActive) dispatchPermanentIsland()
                    }
                }
            }
        }
        scope.launch {
            preferences.hidePermanentIslandLandscapeFlow.collectLatest { hide ->
                synchronized(this@PermanentIslandManager) {
                    if (isHideInLandscapeEnabled != hide) {
                        isHideInLandscapeEnabled = hide
                        updateStateLocked()
                    }
                }
            }
        }
        scope.launch {
            preferences.permanentIslandWidthFlow.collectLatest { width ->
                synchronized(this@PermanentIslandManager) {
                    if (currentWidth != width) {
                        currentWidth = width
                        if (isIslandActive) {
                            dispatchPermanentIsland()
                        }
                    }
                }
            }
        }
        scope.launch {
            preferences.permanentIslandOnLockscreenFlow.collectLatest { show ->
                synchronized(this@PermanentIslandManager) {
                    if (showOnLockscreen != show) {
                        showOnLockscreen = show
                        // HyperOS only gives property-0 islands the keyguard-surviving "show once"
                        // slot when they are added; an in-place update keeps the old slot, so
                        // re-post from scratch.
                        if (isIslandActive) {
                            removePermanentIsland()
                            scheduleDispatchLocked()
                        }
                        updateStateLocked()
                    }
                }
            }
        }
    }

    @Synchronized
    fun onActiveNotificationsChanged(count: Int, hasNative: Boolean, raised: Boolean) {
        val couldRefresh = mayRefresh()
        currentRealNotifications = count
        hasNativeIsland = hasNative
        setRaised(raised)
        updateStateLocked()
        // HyperOS can hide the pill behind other islands without telling: assert it again when they end.
        if (!couldRefresh && mayRefresh() && isIslandActive && isPosted) scheduleDispatchLocked()
    }

    @Synchronized
    fun onOrientationChanged() {
        updateStateLocked()
    }

    // isIslandPresent reflects whether PERMANENT_BRIDGE_ID is actually posted right now.
    // Presence only proves the notification exists, NOT that its island is visible:
    // HyperOS can keep 9999 posted while hiding its island (e.g. a bridged focus island
    // superseded it, a re-post landed too soon after a cancel, or the user swiped the pill
    // left, which drops the island with no listener callback). So callers pass refresh=true to
    // re-assert the island even when present: on screen on / unlock / (re)connect, and on the
    // 1-minute tick so a swiped pill comes back. Re-asserting a visible pill is an in-place
    // update HyperOS draws identically (checked frame by frame on HyperOS 4).
    // The pill stays posted while other islands run. HyperOS 3 draws two, by priority: one big and the
    // other as a bubble with its small picture, here the weather. Removing it instead (#335) left the
    // cutout empty for ~1 s after every island, and for good when HyperOS had hidden the music player,
    // which this app cannot see. Its property and priority leave both places to whatever is going on.
    // The capsule of the app takes its place while unlocked: next to music it would peek out as a bubble.
    private fun desiredActive(): Boolean = wantsIsland() && (!isOwnCapsule || isKeyguardLocked)

    private fun wantsIsland(): Boolean {
        val isLandscape = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        return PermanentIslandVisibilityPolicy.desiredActive(
            enabled = isPermanentIslandEnabled,
            hideInLandscape = isHideInLandscapeEnabled,
            isLandscape = isLandscape
        )
    }

    /**
     * HyperOS orders islands when they are added, so a new priority needs a new post.
     * @return true when the pill was removed and its new post is on the way.
     */
    private fun setRaised(raised: Boolean): Boolean {
        if (isRaised == raised) return false
        isRaised = raised
        if (!isIslandActive || !isPosted) return false
        removePermanentIsland()
        scheduleDispatchLocked()
        return true
    }

    private fun mayRefresh() = PermanentIslandVisibilityPolicy.mayRefresh(currentRealNotifications, hasNativeIsland)

    fun stop() {
        IslandFront.state.value = IslandFront()
        runCatching { context.unregisterReceiver(screenReceiver) }
    }

    @Synchronized
    fun reconcile(count: Int, hasNative: Boolean, raised: Boolean, isIslandPresent: Boolean, refresh: Boolean) {
        currentRealNotifications = count
        hasNativeIsland = hasNative
        val isReposting = setRaised(raised)
        if (refresh && isWeatherEnabled && powerManager?.isInteractive == true) weatherSource.refreshIfStale()
        if (isReposting) {
            // isIslandPresent was read before the removal, and posting now would be swallowed.
            updateStateLocked()
            return
        }
        val shouldShow = desiredActive()
        val isLandscape = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (shouldShow && isIslandPresent && refresh) {
            // Present but maybe not visible: re-assert in place (no remove first, so no
            // rapid cancel->post to swallow). Same id + content updates the residual island.
            val jobToCancel = pendingDispatchJob
            pendingDispatchJob = null
            jobToCancel?.cancel()
            isIslandActive = true
            isPosted = true
            if (mayRefresh()) dispatchPermanentIsland()
            publishFront()
            return
        }
        isIslandActive = isIslandPresent
        isPosted = isIslandPresent
        Log.d(TAG, "updateState: shouldShow=$shouldShow, isLandscape=$isLandscape, isHideInLandscapeEnabled=$isHideInLandscapeEnabled")
        updateStateLocked()
    }

    private fun updateStateLocked() {
        if (desiredActive()) {
            if (!isIslandActive) {
                isIslandActive = true
                scheduleDispatchLocked()
            }
        } else {
            if (isIslandActive) {
                isIslandActive = false
                val jobToCancel = pendingDispatchJob
                pendingDispatchJob = null
                jobToCancel?.cancel()
                removePermanentIsland()
            }
        }
        publishFront()
    }

    private fun publishFront() {
        IslandFront.state.value = IslandFront(
            pill = isIslandActive,
            other = !mayRefresh(),
            capsule = isOwnCapsule && wantsIsland()
        )
    }

    private fun scheduleDispatchLocked() {
        val jobToCancel = pendingDispatchJob
        pendingDispatchJob = null
        jobToCancel?.cancel()
        pendingDispatchJob = scope.launch {
            delay(DISPATCH_DELAY_MS.milliseconds)
            synchronized(this@PermanentIslandManager) {
                pendingDispatchJob = null
                // Re-check under the lock: the desired state may have flipped during the delay.
                // A posted pill waits for the other islands to end; one that is missing is always added.
                if (desiredActive() && (!isPosted || mayRefresh())) {
                    dispatchPermanentIsland()
                }
            }
        }
    }
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun dispatchPermanentIsland() {
        if (!isPosted && powerManager?.isInteractive == false) {
            Log.d(TAG, "Screen off: holding the permanent island until SCREEN_ON")
            addOnScreenOn = true
            return
        }
        try {
            Log.d(TAG, "Dispatching permanent island")
            
            val builder = HyperIslandNotification.Builder(context, "permanent_island", "Permanent Island")
            
            // Should not be dismissible and shouldn't show in shade
            builder.setEnableFloat(false)
            builder.setIslandConfig(timeout = 86400000, dismissible = false, highlightColor = "#FFFFFF", expandedTimeMs = 0)
            builder.setShowNotification(false)
            builder.setReopen(true)
            builder.setIslandFirstFloat(false)

            // Only big paramislands with empty values for textonleft and picKey = null
            // Use width spaces to change width
            val emptyString = "\u00A0".repeat(currentWidth)
            val weather = if (isWeatherEnabled) weatherSource.current() else null
            if (weather != null) {
                addWeather(builder, weather)
            } else {
                builder.setBigIslandInfo(
                    left = ImageTextInfoLeft(1, null, TextInfo(emptyString, emptyString)),
                    right = null
                )
                builder.setSmallIsland("")
            }

            val resourceBundle = builder.buildResourceBundle()
            // Property 0 keeps HyperOS drawing the pill over the keyguard, but such an island ignores
            // taps, so it is only used while locked.
            val islandProperty = if (showOnLockscreen && isKeyguardLocked) KEYGUARD_ISLAND_PROPERTY
                else PermanentIslandVisibilityPolicy.property(isRaised)
            val data = HyperIslandData(
                resourceBundle,
                builder.buildJsonParam(HyperIslandProtocolOptions(islandProperty, islandPriority = PermanentIslandVisibilityPolicy.priority(isRaised)))
            )

            val notifBuilder = NotificationCompat.Builder(context, "hyper_bridge_notification_channel")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Permanent Island")
                .setContentText("Empty Island")
                .setContentIntent(if (weather != null) activityIntent(WeatherActivity::class.java) else panelIntent())
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)

            notifBuilder.addExtras(data.resources)

            val notification = notifBuilder.build()
            notification.extras.putString("miui.focus.param", data.jsonParam)

            ShizukuManager.notify(context, PERMANENT_BRIDGE_ID, notification)
            isPosted = true
        } catch (e: Exception) {
            Log.e(TAG, "Error dispatching permanent island", e)
        }
    }

    private fun panelIntent() = activityIntent(PanelActivity::class.java)

    private fun activityIntent(activity: Class<*>): PendingIntent = PendingIntent.getActivity(
        context,
        PERMANENT_BRIDGE_ID,
        Intent(context, activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun addWeather(builder: HyperIslandNotification, weather: Weather) {
        builder.addPicture(HyperPicture(PIC_WEATHER, emojiBitmap(weather.emoji)))
        builder.addPicture(HyperPicture(PIC_BADGE_BLANK, createBitmap(96, 96)))
        builder.setBackground(picKey = null, color = "#000000", type = 1)
        builder.setChatInfo(
            title = listOfNotNull(weather.city, "${weather.temperature}°").joinToString(" · "),
            content = listOfNotNull(
                context.getString(weather.kind.labelRes),
                context.getString(R.string.weather_island_range, weather.max, weather.min),
                weather.rainPercent?.let { context.getString(R.string.weather_island_rain, it) }
            ).joinToString(" · "),
            pictureKey = PIC_WEATHER,
            appPkg = PIC_BADGE_BLANK,
            titleColor = "#FFFFFF",
            titleColorDark = "#FFFFFF",
            contentColor = "#8E8E93",
            contentColorDark = "#8E8E93"
        )
        val openPanel = HyperAction(
            key = ACTION_PANEL,
            title = context.getString(R.string.panel_open),
            icon = null,
            pendingIntent = panelIntent(),
            actionIntentType = 1,
            actionBgColor = "#2C2C2E",
            titleColor = "#FFFFFF"
        )
        builder.setTextButtons(openPanel)
        builder.addHiddenAction(openPanel)
        builder.setBigIslandInfo(
            left = ImageTextInfoLeft(1, PicInfo(1, PIC_WEATHER), TextInfo("", "")),
            right = ImageTextInfoRight(type = 2, textInfo = TextInfo("${weather.temperature}°", ""))
        )
        builder.setSmallIsland(PIC_WEATHER)
    }

    private fun removePermanentIsland() {
        isPosted = false
        addOnScreenOn = false
        try {
            Log.d(TAG, "Removing permanent island")
            ShizukuManager.cancel(context, PERMANENT_BRIDGE_ID)
        } catch (e: Exception) {
            Log.e(TAG, "Error removing permanent island", e)
        }
    }
}
