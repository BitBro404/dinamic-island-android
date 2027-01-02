package com.d4viddf.hyperbridge.service.gesture

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Path
import android.graphics.PixelFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.NotificationReaderService
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.capsule.CapsulePolicy
import com.d4viddf.hyperbridge.service.capsule.CapsuleWindow
import com.d4viddf.hyperbridge.service.capsule.NowPlayingSource
import com.d4viddf.hyperbridge.ui.panel.PanelActivity
import com.d4viddf.hyperbridge.ui.panel.WeatherActivity
import com.d4viddf.hyperbridge.util.ShizukuManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * HyperOS draws the island and never tells the app about swipes, so a transparent strip on top of it
 * reads them. It has to be an accessibility overlay: any other window sits below the island. The
 * service does not receive events or read the screen.
 */
class IslandGestureService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = MainScope()
    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private val camera by lazy { getSystemService(CameraManager::class.java) }
    private lateinit var params: WindowManager.LayoutParams
    private var strip: View? = null
    private var barHeight = 0
    private val nowPlaying by lazy { NowPlayingSource(this) }
    private val capsule by lazy { CapsuleWindow(this, nowPlaying, onExpanded = { isCardOpen = it; updateTouchable() }) }
    private var isCapsuleShown = false
    private var isCardOpen = false
    /** An app in full screen: the island would cover it and take its touches. */
    private var isBarHidden = false
    private var barProbe: View? = null
    private var passingThrough = false
    private var started = false
    private var torchId: String? = null
    private var torchOn = false
    private var tapsEnabled = true
    private val actions = IslandTrigger.entries.associateWithTo(mutableMapOf()) { it.default }
    /** A tap that waits in case a second one comes. */
    private var pendingTap: Runnable? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = updateStrip()
    }
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torchOn = enabled
        }
    }

    override fun onServiceConnected() {
        if (started) return
        started = true
        isRunning.value = true
        torchId = runCatching {
            camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
        camera.registerTorchCallback(torchCallback, handler)
        registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        val preferences = AppPreferences(this)
        scope.launch {
            preferences.capsuleStyleFlow.collect {
                capsule.style = it
                updatePlace()
            }
        }
        scope.launch { preferences.noticeOrderFlow.collect { capsule.order = it } }
        scope.launch { preferences.ownCardsFlow.collect { capsule.cards = it } }
        scope.launch { preferences.islandTapsFlow.collect { tapsEnabled = it } }
        IslandTrigger.entries.forEach { trigger ->
            scope.launch { preferences.gestureFlow(trigger).collect { actions[trigger] = it } }
        }
        scope.launch { IslandFront.state.collect { updateStrip() } }
        scope.launch { CapsuleIslands.state.map { it.hasOnHyperOs }.distinctUntilChanged().collect { updateStrip() } }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateStrip()
    }

    /** Only where the island is and the user can act on it: unlocked, upright and with something shown. */
    private fun updateStrip() {
        val front = IslandFront.state.value
        val isUpright = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        val isUnlocked = !getSystemService(KeyguardManager::class.java).isKeyguardLocked
        val wanted = (front.pill || front.other || front.capsule) && isUpright && isUnlocked
        val isAwake = getSystemService(PowerManager::class.java).isInteractive
        // Before the strip: the latest window is on top, and the strip has to get the touches.
        updateCapsule(front.capsule, CapsulePolicy.isShown(front.capsule, CapsuleIslands.state.value.hasOnHyperOs, isUpright, isUnlocked && isAwake && !isBarHidden))
        if (wanted) addStrip() else removeStrip()
    }

    private fun updateCapsule(enabled: Boolean, shown: Boolean) {
        if (enabled) nowPlaying.start() else nowPlaying.stop()
        if (isCapsuleShown == shown) return
        isCapsuleShown = shown
        if (shown) capsule.show() else capsule.hide()
        if (hasNotificationPermission()) ShizukuManager.setCapsule(this, shown)
        updatePlace()
    }

    private fun updatePlace() {
        val view = strip ?: return
        place()
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun hasNotificationPermission() =
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Centered on the island. When the app draws it, wherever the user put it, with room for the bubble. */
    private fun place() {
        val screen = resources.displayMetrics.widthPixels
        if (!isCapsuleShown) {
            params.width = (screen * STRIP_WIDTH).toInt()
            params.height = barHeight
            params.x = 0
            params.y = 0
            return
        }
        val style = capsule.style
        val density = resources.displayMetrics.density
        val (left, right) = style.touchEdges(screen / density, capsule.bubbleRoom)
        params.width = ((right - left) * density).toInt()
        params.x = ((left + right) / 2 * density - screen / 2f).toInt()
        val bar = barHeight / density
        val top = style.top(bar)
        // Moved down, it leaves the touches above it to what is there.
        val start = if (top > bar / 4) top else 0f
        params.y = (start * density).toInt()
        params.height = ((maxOf(if (start > 0) 0f else bar, top + style.restHeight(bar)) - start) * density).toInt()
    }

    private fun addStrip() {
        if (strip != null) return
        val metrics = windowManager.maximumWindowMetrics
        val height = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()
        ).top
        if (height <= 0) return
        barHeight = height
        params = WindowManager.LayoutParams(
            0,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = "IslandGestures"
        }
        place()
        val view = View(this)
        view.setOnTouchListener(touchListener)
        runCatching { windowManager.addView(view, params) }
            .onSuccess {
                strip = view
                addBarProbe()
            }
            .onFailure { Log.e(TAG, "Could not add the strip: ${it.javaClass.simpleName}") }
    }

    /**
     * Android only tells a window about the bars drawn above it, and the strip is above the status bar.
     * This 1 px window is below it. Without the overlay permission the bar counts as always visible.
     */
    private fun addBarProbe() {
        val view = View(this)
        view.setOnApplyWindowInsetsListener { _, insets ->
            val hidden = !insets.isVisible(WindowInsets.Type.statusBars())
            if (isBarHidden != hidden) {
                isBarHidden = hidden
                updateTouchable()
                handler.post(::updateStrip)
            }
            insets
        }
        val probe = WindowManager.LayoutParams(
            1, 1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSPARENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            title = "IslandBarProbe"
        }
        // The window manager of this service would add it to its own layer, above the bar.
        val manager = applicationContext.getSystemService(WindowManager::class.java)
        runCatching { manager.addView(view, probe) }
            .onSuccess { barProbe = view }
            .onFailure { Log.w(TAG, "Full screen cannot be seen: ${it.javaClass.simpleName}") }
    }

    private fun removeStrip() {
        handler.removeCallbacksAndMessages(null)
        pendingTap = null
        passingThrough = false
        isBarHidden = false
        barProbe?.let { runCatching { applicationContext.getSystemService(WindowManager::class.java).removeView(it) } }
        barProbe = null
        strip?.let { runCatching { windowManager.removeView(it) } }
        strip = null
    }

    private val touchListener = @SuppressLint("ClickableViewAccessibility") object : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var longPressed = false
        private val longPress = Runnable {
            longPressed = true
            if (tapsEnabled && (isCapsuleShown || !IslandFront.state.value.other)) {
                strip?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                run(if (isLeft(downX)) IslandTrigger.LONG_PRESS_LEFT else IslandTrigger.LONG_PRESS_RIGHT, downX)
            }
        }

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val slop = ViewConfiguration.get(view.context).scaledTouchSlop.toFloat()
            val gesture = IslandGestureClassifier.classify(event.rawX - downX, event.rawY - downY, slop)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    longPressed = false
                    handler.postDelayed(longPress, ViewConfiguration.getLongPressTimeout().toLong())
                }
                MotionEvent.ACTION_MOVE -> if (gesture != IslandGesture.TAP) handler.removeCallbacks(longPress)
                MotionEvent.ACTION_CANCEL -> handler.removeCallbacks(longPress)
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPress)
                    if (!longPressed) {
                        onGesture(gesture, downX, downY)
                    } else if (leavesTapsToIsland()) {
                        passThrough(downX, downY, LONG_PRESS_MS)
                    }
                }
            }
            return true
        }
    }

    /** Of the capsule, which may be away from the middle. */
    private fun isLeft(x: Float): Boolean {
        val metrics = resources.displayMetrics
        val shift = if (isCapsuleShown) capsule.style.restShift(metrics.widthPixels / metrics.density, isWide = false) else 0f
        return x < metrics.widthPixels / 2f + shift * metrics.density
    }

    /** With another island in front, taps belong to it: it opens the alert or shows its buttons. */
    private fun leavesTapsToIsland() = !isCapsuleShown && (IslandFront.state.value.other || !tapsEnabled)

    private fun onGesture(gesture: IslandGesture, x: Float, y: Float) {
        if (isCapsuleShown) {
            when (gesture) {
                IslandGesture.TAP -> onCapsuleTap(x)
                IslandGesture.SWIPE_LEFT -> run(IslandTrigger.SWIPE_LEFT, x)
                IslandGesture.SWIPE_RIGHT -> run(IslandTrigger.SWIPE_RIGHT, x)
                IslandGesture.SWIPE_UP -> run(IslandTrigger.SWIPE_UP, x)
                IslandGesture.SWIPE_DOWN -> run(IslandTrigger.SWIPE_DOWN, x)
            }
            return
        }
        when (gesture) {
            IslandGesture.TAP -> if (leavesTapsToIsland()) passThrough(x, y, TAP_MS) else openShade(isLeft(x))
            // The strip covers this part of the status bar, so it has to open the shade itself.
            IslandGesture.SWIPE_DOWN -> openShade(isLeft(x))
            IslandGesture.SWIPE_LEFT, IslandGesture.SWIPE_RIGHT, IslandGesture.SWIPE_UP -> {
                val listener = NotificationReaderService.instance
                if (listener == null) return
                if (listener.hasOwnIsland()) {
                    listener.dismissIsland(deleteSource = gesture != IslandGesture.SWIPE_UP)
                } else {
                    listener.swapWithNativeIsland()
                }
            }
        }
    }

    private fun openShade(notifications: Boolean) {
        performGlobalAction(if (notifications) GLOBAL_ACTION_NOTIFICATIONS else GLOBAL_ACTION_QUICK_SETTINGS)
    }

    private fun onCapsuleTap(x: Float) {
        if (capsule.tapBubble(x)) return
        if (!tapsEnabled) {
            capsule.expand()
            return
        }
        val first = pendingTap
        if (first != null) {
            handler.removeCallbacks(first)
            pendingTap = null
            run(IslandTrigger.DOUBLE_TAP, x)
        } else if (actions[IslandTrigger.DOUBLE_TAP]?.kind == IslandAction.Kind.NONE) {
            run(IslandTrigger.TAP, x)
        } else {
            pendingTap = Runnable {
                pendingTap = null
                run(IslandTrigger.TAP, x)
            }.also { handler.postDelayed(it, ViewConfiguration.getDoubleTapTimeout().toLong()) }
        }
    }

    private fun run(trigger: IslandTrigger, x: Float) {
        val action = actions[trigger] ?: return
        if (action.kind.needsCapsule && !isCapsuleShown) return
        when (action.kind) {
            // Weather has no card, so the tap opens the shade, as on the resting pill.
            IslandAction.Kind.OPEN_CARD -> if (!capsule.expand()) openShade(isLeft(x))
            IslandAction.Kind.OWN_CARDS -> if (!capsule.openOwnCards()) Toast.makeText(this, R.string.own_cards_none, Toast.LENGTH_LONG).show()
            IslandAction.Kind.OPEN_SOURCE -> capsule.openSource()
            IslandAction.Kind.DELETE -> capsule.dismissFront(delete = true)
            IslandAction.Kind.HIDE -> capsule.dismissFront(delete = false)
            IslandAction.Kind.SWITCH -> capsule.switch()
            IslandAction.Kind.BROWSE -> if (!capsule.switch(if (trigger == IslandTrigger.SWIPE_RIGHT) -1 else 1)) capsule.dismissFront(delete = true)
            IslandAction.Kind.SHADE -> openShade(isLeft(x))
            IslandAction.Kind.PLAY_PAUSE -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            IslandAction.Kind.NEXT -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            IslandAction.Kind.PREVIOUS -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            IslandAction.Kind.SCREENSHOT -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            IslandAction.Kind.LOCK -> performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            IslandAction.Kind.WEATHER -> open(Intent(this, WeatherActivity::class.java))
            IslandAction.Kind.PANEL -> open(Intent(this, PanelActivity::class.java))
            IslandAction.Kind.APP -> action.app?.let(packageManager::getLaunchIntentForPackage)?.let(::open)
            // Fails while the camera app holds the flash; the callback keeps the real state.
            IslandAction.Kind.TORCH -> torchId?.let { runCatching { camera.setTorchMode(it, !torchOn) } }
            IslandAction.Kind.NOTIFICATIONS -> openShade(notifications = true)
            IslandAction.Kind.QUICK_SETTINGS -> openShade(notifications = false)
            IslandAction.Kind.NONE -> Unit
        }
    }

    private fun mediaKey(code: Int) {
        val audio = getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Log.e(TAG, "Could not open: ${it.javaClass.simpleName}") }
    }

    /** Repeats the touch on the island underneath, with the strip out of the way for that moment. */
    private fun passThrough(x: Float, y: Float, durationMs: Long) {
        if (passingThrough) return
        passingThrough = true
        updateTouchable()
        handler.postDelayed({
            val stroke = GestureDescription.StrokeDescription(Path().apply { moveTo(x, y) }, 0, durationMs)
            val callback = object : GestureResultCallback() {
                override fun onCompleted(description: GestureDescription?) = endPassThrough()
                override fun onCancelled(description: GestureDescription?) {
                    Log.w(TAG, "The island did not get the touch")
                    endPassThrough()
                }
            }
            if (!dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), callback, handler)) endPassThrough()
        }, WINDOW_UPDATE_MS)
    }

    private fun endPassThrough() {
        passingThrough = false
        updateTouchable()
    }

    private fun updateTouchable() {
        val view = strip ?: return
        val touchable = !passingThrough && !isCardOpen && !isBarHidden
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        params.flags = if (touchable) params.flags and flag.inv() else params.flags or flag
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    override fun onDestroy() {
        isRunning.value = false
        scope.cancel()
        if (started) {
            unregisterReceiver(screenReceiver)
            camera.unregisterTorchCallback(torchCallback)
        }
        updateCapsule(enabled = false, shown = false)
        removeStrip()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        private const val TAG = "IslandGestures"
        private const val STRIP_WIDTH = 0.35f
        private const val TAP_MS = 50L
        private const val LONG_PRESS_MS = 700L
        private const val WINDOW_UPDATE_MS = 60L

        val isRunning = MutableStateFlow(false)

        fun isEnabled(context: Context): Boolean {
            val own = ComponentName(context, IslandGestureService::class.java)
            return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == own }
        }
    }
}
