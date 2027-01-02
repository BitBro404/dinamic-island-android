package com.d4viddf.hyperbridge.service.capsule

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import com.d4viddf.hyperbridge.models.NotificationType
import com.d4viddf.hyperbridge.service.PermanentIslandManager
import com.d4viddf.hyperbridge.service.charging.ChargingIslandController
import com.d4viddf.hyperbridge.service.gym.OpenGym
import com.d4viddf.hyperbridge.service.hotspot.HotspotIsland
import com.d4viddf.hyperbridge.service.payment.PaymentIslandController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class CapsuleIsland(
    val id: Int,
    val content: IslandContent,
    val pictures: Map<String, Bitmap>,
    val actions: List<CapsuleAction>,
    /** When it arrived or last had something new to say. */
    val since: Long,
    val tint: CapsuleTint?,
    /** Null for the islands of this app itself, such as the one of charging. */
    val app: CapsuleApp?,
    val event: CapsuleEvent?,
    val level: NoticeLevel,
    val notification: Notification,
    /** Like [since], but also moves with what is worth reading again without going to the front. */
    val changedAt: Long = since,
    /** Its moment is over, so the closed capsule only shows what fits at the normal width. */
    val isShort: Boolean = false
) {
    /** The [content] of the card stays in the original one. [all] has the other chats of its app. */
    fun short(all: List<CapsuleIsland>): CapsuleIsland {
        val unread = app?.packageName?.takeIf { isChat }?.let { name ->
            CapsulePolicy.unread(name, all.filter { it.isChat }.map { it.app?.packageName to it.notification.extras.getInt(CapsuleIslands.EXTRA_UNREAD) })
        }
        return CapsuleIsland(id, content.short(unread), pictures, actions, since, tint, app, event, level, notification, changedAt, isShort = true)
    }

    val stays get() = CapsulePolicy.stays(level, isRunning = content.clock != null || content.progress != null)

    private val isChat get() = tint == CapsuleTint.MESSAGE || level == NoticeLevel.SOCIAL
}

/** The app behind a notice. [color] comes from its [icon]. */
class CapsuleApp(val packageName: String, val label: String, val icon: Bitmap?, val color: Color?)

/** [icon] is only there for the buttons without a [title], such as the ones of a call. */
class CapsuleAction(val title: String, val icon: Bitmap?, val action: Notification.Action)

/**
 * The islands of the app while its own capsule is on. Everything the app sends to HyperOS goes through
 * [take] first. Islands the capsule cannot draw still go to HyperOS, and then the capsule steps aside.
 */
object CapsuleIslands {
    data class State(val islands: List<CapsuleIsland> = emptyList(), val hasOnHyperOs: Boolean = false)

    /** In the notifications of the app: the kind of the one behind them. */
    const val EXTRA_TYPE = "hyper_island_type"
    internal const val APP_ICON = "app_icon"
    /** It stays for as long as something is on, so it has nothing new to tell. */
    const val EXTRA_PERMANENT = "hyper_island_permanent"
    /** How many messages wait in the chat. */
    const val EXTRA_UNREAD = "hyper_island_unread"
    /** The icon of what happened in a social app. */
    const val EXTRA_MARK = "hyper_island_mark"
    /** What the user gave to each app. It counts from the next notice. */
    @Volatile var levels: Map<String, NoticeLevel> = emptyMap()
    /** The key of the notification behind them, which carries the package of its app. */
    const val EXTRA_SOURCE_KEY = "hyper_original_key"
    private const val ICON_PX = 192
    private const val MAX_APPS = 12
    private const val LARGE_ICON = "large"
    private const val SMALL_ICON = "small"
    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState

    private val handler = Handler(Looper.getMainLooper())
    /** Every island alive, wherever it is drawn. The value is null for those only HyperOS can draw. */
    private val all = LinkedHashMap<Int, Pair<Notification, CapsuleIsland?>>()
    private val mutableActive = MutableStateFlow(false)
    /** Whether the capsule is there to draw them. */
    val active: StateFlow<Boolean> = mutableActive
    private val isActive get() = mutableActive.value
    /** Each icon takes 147 KB, so only the apps seen last stay. */
    private val apps = object : LinkedHashMap<String, CapsuleApp>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, CapsuleApp>) = size > MAX_APPS
    }

    /** @return true when the capsule shows it, so HyperOS must not get it. */
    @Synchronized
    fun take(context: Context, id: Int, notification: Notification): Boolean {
        if (id == PermanentIslandManager.PERMANENT_BRIDGE_ID) return false
        val previous = all[id]?.second
        // Drawing the icons is only worth it when the capsule shows them.
        val island = read(context, id, notification, previous, withPictures = isActive)
        all[id] = notification to island
        if (notification.timeoutAfter > 0) {
            // Android does this for posted notifications; this one never reaches it.
            handler.postDelayed({ expire(id, notification) }, notification.timeoutAfter)
        }
        publish()
        return isActive && island != null
    }

    @Synchronized
    fun drop(id: Int) {
        if (all.remove(id) != null) publish()
    }

    /** @return the islands that have to move: to the capsule when [active], back to HyperOS when not. */
    @Synchronized
    fun setActive(context: Context, active: Boolean): Map<Int, Notification> {
        if (isActive == active) return emptyMap()
        mutableActive.value = active
        if (active) all.replaceAll { id, (notification, island) ->
            notification to island?.let { read(context, id, notification, it, withPictures = true) }
        }
        publish()
        // Charging only stays on the capsule. Its controller decides when HyperOS gets it. The hotspot already has one there.
        val stays = setOf(ChargingIslandController.NOTIFICATION_ID, HotspotIsland.NOTIFICATION_ID)
        return all.filter { (id, it) -> it.second != null && (active || id !in stays) }.mapValues { it.value.first }
    }

    @Synchronized
    fun contains(id: Int): Boolean = id in all

    @Synchronized
    private fun expire(id: Int, notification: Notification) {
        if (all[id]?.first === notification) drop(id)
    }

    private fun publish() {
        mutableState.value = State(all.values.mapNotNull { it.second }, hasOnHyperOs = all.values.any { it.second == null })
    }

    private fun read(
        context: Context, id: Int, notification: Notification, previous: CapsuleIsland?, withPictures: Boolean
    ): CapsuleIsland? {
        val extras = notification.extras
        if (extras.containsKey("miui.focus.rv")) return null
        val focus = IslandContent.parse(extras.getString("miui.focus.param"))
        val type = extras.getString(EXTRA_TYPE)
        val source = packageOf(extras.getString(EXTRA_SOURCE_KEY))
        val app = if (withPictures) source?.let { app(context, it) } else null
        val isCharging = id == ChargingIslandController.NOTIFICATION_ID
        val mark = extras.getString(EXTRA_MARK)
        // Only transfers mark their downloads.
        val isTransfer = type == NotificationType.DOWNLOAD.name && mark != null
        val isWorkout = type == NotificationType.TIMER.name && source != null && OpenGym.isOpenGym(source)
        val isPayment = id == PaymentIslandController.NOTIFICATION_ID
        val isNotice = type == NotificationType.MESSAGE.name || type == NotificationType.STANDARD.name
        val content = (focus ?: standard(notification) ?: return null).let {
            when {
                isNotice && app?.icon != null -> it.named(APP_ICON, extras.getInt(EXTRA_UNREAD), mark)
                isCharging -> it.charging()
                isPayment && app?.icon != null -> it.copy(shortPic = APP_ICON)
                isWorkout -> it.workout()
                isTransfer -> it.copy(mark = mark)
                else -> it
            }
        }
        val focusPictures = extras.getBundle("miui.focus.pics")
        val focusActions = extras.getBundle("miui.focus.actions")
        fun picture(key: String): Icon? = when {
            focus != null -> focusPictures?.getParcelable(key, Icon::class.java)
            key == LARGE_ICON -> notification.getLargeIcon()
            else -> notification.smallIcon
        }
        fun action(key: String): Notification.Action? =
            if (focus != null) focusActions?.getParcelable(key, Notification.Action::class.java)
            else notification.actions?.getOrNull(key.toInt())
        val isRunning = content.clock != null || content.progress != null
        // A timer or a download that moves on has nothing new to say.
        val isRepeated = previous != null && (previous.notification === notification || isRunning ||
            notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0 || previous.content == content)
        val now = SystemClock.elapsedRealtime()
        return CapsuleIsland(
            id = id,
            content = content,
            pictures = if (!withPictures) emptyMap() else listOfNotNull(content.leftPic, content.rightPic, content.smallPic, content.cardPic, content.shortPic).distinct()
                .mapNotNull { key -> (if (key == APP_ICON) app?.icon else picture(key)?.let { bitmap(context, it) })?.let { key to it } }.toMap(),
            actions = content.actions.mapNotNull { (key, title) ->
                val action = action(key) ?: return@mapNotNull null
                val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: title.orEmpty()
                val icon = if (label.isEmpty() && withPictures) action.getIcon()?.let { bitmap(context, it) } else null
                CapsuleAction(label, icon, action)
            },
            since = if (isRepeated) previous.since else now,
            // One more device on the hotspot, or one less.
            changedAt = if (isRepeated && (id != HotspotIsland.NOTIFICATION_ID || previous.content == content)) previous.changedAt else now,
            tint = CapsuleTint.of(type, isCharging, content),
            event = CapsuleEvent.of(type, isCharging),
            level = when (id) {
                PaymentIslandController.NOTIFICATION_ID -> NoticeLevel.GOOGLE
                ChargingIslandController.NOTIFICATION_ID -> NoticeLevel.CHARGING
                HotspotIsland.NOTIFICATION_ID -> NoticeLevel.HOTSPOT
                else -> if (isTransfer) NoticeLevel.TRANSFER else NoticeLevel.of(type, source, extras.getBoolean(EXTRA_PERMANENT) && !isRunning, levels)
            },
            // A payment keeps its own colors: it only needs the icon.
            app = app.takeIf { !isPayment },
            notification = notification
        )
    }

    @Synchronized
    internal fun app(context: Context, packageName: String): CapsuleApp = apps.getOrPut(packageName) {
        val packages = context.packageManager
        val info = runCatching { packages.getApplicationInfo(packageName, 0) }.getOrNull()
        val icon = info?.let { runCatching { packages.getApplicationIcon(it).toBitmap(ICON_PX, ICON_PX) }.getOrNull() }
        CapsuleApp(packageName, info?.let { packages.getApplicationLabel(it).toString() } ?: packageName, icon, icon?.let(::vividColor))
    }

    /** For the apps the user set to the Live Updates of Android, which carry nothing for HyperOS. */
    private fun standard(notification: Notification): IslandContent? {
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() } ?: return null
        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX)
        val hasProgress = max > 0 && !extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)
        val hasClock = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && notification.`when` > 0
        val icon = if (notification.getLargeIcon() != null) LARGE_ICON else SMALL_ICON
        return IslandContent(
            leftPic = icon, leftText = null, rightPic = null,
            rightText = extras.getCharSequence("android.shortCriticalText")?.toString()?.takeIf { it.isNotBlank() } ?: title,
            clock = if (hasClock) IslandClock(notification.`when`, extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)) else null,
            progress = if (hasProgress) (extras.getInt(Notification.EXTRA_PROGRESS) * 100L / max).toInt().coerceIn(0, 100) else null,
            smallPic = icon, title = title,
            detail = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() },
            cardPic = icon,
            actions = notification.actions.orEmpty().indices.map { it.toString() to null },
            color = null, opensFor = 0
        )
    }

    private fun bitmap(context: Context, icon: Icon): Bitmap? =
        runCatching { icon.loadDrawable(context)?.toBitmap(ICON_PX, ICON_PX) }.getOrNull()
}

/** The app of the notification with this key, which looks like `user|package|id|tag|uid`. */
internal fun packageOf(key: String?): String? = key?.split('|')?.getOrNull(1)?.takeIf { it.isNotBlank() }
