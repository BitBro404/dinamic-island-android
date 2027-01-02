package com.d4viddf.hyperbridge.service.capsule

import androidx.compose.runtime.mutableLongStateOf
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.d4viddf.hyperbridge.service.NotificationReaderService
import com.d4viddf.hyperbridge.service.weather.WeatherSource

/**
 * Capsule drawn by the app over the island of HyperOS. At rest it lets touches through to the gesture
 * strip and its window is as tall as the status bar; it only grows while the card is open.
 */
class CapsuleWindow(
    private val context: Context,
    private val nowPlaying: NowPlayingSource,
    /** The card has buttons under the gesture strip, so the strip has to step aside while it is open. */
    private val onExpanded: (Boolean) -> Unit
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var view: ComposeView? = null
    private var owner: Owner? = null
    private lateinit var params: WindowManager.LayoutParams

    var style by mutableStateOf(CapsuleStyle())
    var cards by mutableStateOf(emptyList<OwnCard>())
    /** The card of the user that is open. */
    private var ownCard by mutableStateOf<Int?>(null)
    private var lastOwnCard = 0
    private var isExpanded by mutableStateOf(false)
    /** The card opened by itself and closes by itself, so touches elsewhere leave it alone. */
    private var isAnnouncing = false
    private var chosen by mutableStateOf<CapsulePolicy.Slot?>(null)
    private var chosenAt = 0L
    /** 1 when the user swiped to the next one, -1 to the one before, 0 for the rest. */
    private var chosenStep = 0
    private var barHeight = 0
    /** Who goes first, as the user wants it. */
    var order by mutableStateOf<List<NoticeLevel>>(NoticeLevel.entries)
    /** Only moves on when something new has had its moment, so a card that is open is not taken away meanwhile. */
    private var now by mutableLongStateOf(SystemClock.elapsedRealtime())

    private fun List<CapsuleIsland>.forPolicy() = map { CapsulePolicy.Island(it.id, it.since, it.level) }

    /** What there is to show, the one in front first. */
    private fun slots(music: NowPlaying?, islands: List<CapsuleIsland>, hasWeather: Boolean): List<CapsulePolicy.Slot> =
        CapsulePolicy.lead(islands.forPolicy(), music?.since, hasWeather, chosen, chosenAt, order, now)

    private fun slots() = slots(nowPlaying.current.value, CapsuleIslands.state.value.islands, WeatherSource.latest.value != null)

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (view != null) return
        val metrics = windowManager.maximumWindowMetrics
        barHeight = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout()
        ).top
        if (barHeight <= 0) return
        collapse()
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            barHeight,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            title = "IslandCapsule"
        }
        val newOwner = Owner()
        val newView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE && !isAnnouncing) collapse()
                false
            }
            setContent {
                Capsule(
                    nowPlaying = nowPlaying,
                    style = style,
                    cards = cards,
                    ownCard = ownCard,
                    onOwnCard = ::showOwnCard,
                    barHeightPx = barHeight,
                    slotsOf = ::slots,
                    swipeOf = ::swipeOf,
                    isExpanded = isExpanded,
                    onCollapse = ::collapse,
                    onResize = ::resize,
                    onAnnounce = ::announce,
                    onAnnounceEnd = { if (isAnnouncing) collapse() },
                    onDismiss = ::dismiss,
                    onSettled = { now = SystemClock.elapsedRealtime() }
                )
            }
        }
        runCatching { windowManager.addView(newView, params) }
            .onSuccess {
                view = newView
                owner = newOwner
            }
            .onFailure {
                newOwner.destroy()
                Log.e(TAG, "Could not add the capsule: ${it.javaClass.simpleName}")
            }
    }

    fun hide() {
        view?.let { runCatching { windowManager.removeView(it) } }
        owner?.destroy()
        view = null
        owner = null
        onExpanded(false)
    }

    /** @return false when there is nothing to open, so the caller can use the tap for something else. */
    fun expand(): Boolean {
        val front = slots().firstOrNull()
        if (view == null || front == null || front.kind == CapsulePolicy.Kind.WEATHER) return false
        isAnnouncing = false
        isExpanded = true
        return true
    }

    /** The one the user saw last. @return false when there are none. */
    fun openOwnCards(): Boolean {
        if (view == null || cards.isEmpty()) return false
        showOwnCard(lastOwnCard.coerceAtMost(cards.lastIndex))
        isAnnouncing = false
        isExpanded = true
        return true
    }

    private fun showOwnCard(index: Int) {
        lastOwnCard = index
        ownCard = index
    }

    /** @return true when [x], in pixels, is on the bubble: what it shows goes to the front. */
    fun tapBubble(x: Float): Boolean {
        val slots = slots()
        val bubble = CapsulePolicy.bubble(slots) ?: return false
        val metrics = context.resources.displayMetrics
        val screen = metrics.widthPixels / metrics.density
        val isWide = when (slots.first().kind) {
            CapsulePolicy.Kind.MUSIC -> nowPlaying.current.value?.isWide(style) == true
            CapsulePolicy.Kind.WEATHER -> isWeatherWide(style)
            CapsulePolicy.Kind.ISLAND -> CapsuleIslands.state.value.islands.let { all ->
                all.firstOrNull { it.id == slots.first().id }?.atRest(style, all)?.isWide(style) == true
            }
        }
        val (left, right) = style.edges(screen, isWide)
        val at = x / metrics.density
        if (if (style.isBubbleLeft(screen, isWide, bubbleRoom)) at > left else at < right) return false
        choose(bubble)
        return true
    }

    /** What the bubble takes next to the capsule, in dp. */
    val bubbleRoom: Float get() {
        val density = context.resources.displayMetrics.density
        return style.restHeight(barHeight / density) + BUBBLE_GAP.value
    }

    /** [delete] also removes the notification behind an island. Music and weather only give way to the next one. */
    fun dismissFront(delete: Boolean) {
        val front = slots().firstOrNull() ?: return
        if (front.kind == CapsulePolicy.Kind.ISLAND) dismiss(front.id, delete) else switch()
    }

    /** A swipe to a side: goes to the next one, or takes away the only one there is unless it is still going on. */
    fun browse(step: Int) {
        if (switch(step)) return
        val front = slots().firstOrNull() ?: return
        if (CapsuleIslands.state.value.islands.none { it.id == front.id && it.stays }) dismissFront(delete = true)
    }

    /** [step] is 1 for the next one and -1 for the one before. @return false when there is nothing else. */
    fun switch(step: Int = 1): Boolean {
        val order = CapsulePolicy.order(CapsuleIslands.state.value.islands.forPolicy(), nowPlaying.current.value?.since, WeatherSource.latest.value != null, order)
        choose(CapsulePolicy.next(order, slots().firstOrNull(), step) ?: return false, step)
        return true
    }

    /** Where [slot] comes from: only a swipe that just happened moves what is shown to a side. */
    private fun swipeOf(slot: CapsulePolicy.Slot?): Int =
        if (slot == chosen && SystemClock.elapsedRealtime() - chosenAt < SWIPE_MS) chosenStep else 0

    /** Opens the app behind what is shown. */
    fun openSource() {
        val front = slots().firstOrNull() ?: return
        when (front.kind) {
            CapsulePolicy.Kind.WEATHER -> Unit
            CapsulePolicy.Kind.MUSIC -> send(context, nowPlaying.current.value?.controller?.sessionActivity)
            CapsulePolicy.Kind.ISLAND -> CapsuleIslands.state.value.islands.firstOrNull { it.id == front.id }
                ?.let { island -> openIsland(context, island) { dismiss(island.id, delete = false) } }
        }
    }

    private fun choose(slot: CapsulePolicy.Slot, step: Int = 0) {
        chosenStep = step
        chosenAt = SystemClock.elapsedRealtime()
        chosen = slot
    }

    private fun dismiss(id: Int, delete: Boolean) {
        NotificationReaderService.instance?.dismissIsland(delete, id) ?: CapsuleIslands.drop(id)
    }

    private fun collapse() {
        ownCard = null
        isAnnouncing = false
        isExpanded = false
    }

    /** @return false when the user already has a card open, which stays as it is. */
    private fun announce(): Boolean {
        if (isExpanded && !isAnnouncing) return false
        isAnnouncing = true
        isExpanded = true
        return true
    }

    private fun resize(height: Int, touchable: Boolean) {
        val current = view ?: return
        val flag = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        onExpanded(touchable)
        params.height = height
        params.flags = if (touchable) params.flags and flag.inv() else params.flags or flag
        runCatching { windowManager.updateViewLayout(current, params) }
    }

    /** Compose needs an owner, and a window outside an activity has none. */
    private class Owner : SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry get() = controller.savedStateRegistry

        init {
            controller.performRestore(null)
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private companion object {
        const val TAG = "IslandCapsule"
        const val SWIPE_MS = 300L
    }
}
