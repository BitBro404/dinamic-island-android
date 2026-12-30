package com.d4viddf.hyperbridge.service.translators

import android.app.Notification
import android.content.Context
import android.service.notification.StatusBarNotification
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.theme.ThemeRepository
import com.d4viddf.hyperbridge.models.HyperIslandData
import com.d4viddf.hyperbridge.models.IslandConfig
import com.d4viddf.hyperbridge.models.NotificationType
import com.d4viddf.hyperbridge.models.theme.HyperTheme
import com.d4viddf.hyperbridge.service.timer.SourceTimer
import com.d4viddf.hyperbridge.service.timer.formatClock
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import io.github.d4viddf.hyperisland_kit.models.TimerInfo

class TimerTranslator(context: Context, repo: ThemeRepository) : BaseTranslator(context, repo) {

    fun translate(
        sbn: StatusBarNotification,
        picKey: String,
        config: IslandConfig,
        theme: HyperTheme?,
        isUpdate: Boolean
    ): HyperIslandData {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: context.getString(R.string.fallback_timer)

        // [FIX] Pass sbn.packageName to resolveColor
        val themeHighlight = resolveColor(theme, sbn.packageName, "#FF9500")

        val now = System.currentTimeMillis()
        val timer = sourceTimer(sbn, now)
        val percent = timer.percent(now)

        val builder = HyperIslandNotification.Builder(context, "bridge_${sbn.packageName}", title)
        builder.applyFloatingPresentation(config.isFloat ?: false, isUpdate)
        builder.setShowNotification(config.isShowShade ?: true)

        val hiddenKey = "hidden_pixel"
        builder.addPicture(resolveIcon(sbn, picKey))
        builder.addPicture(getTransparentPicture(hiddenKey))

        val actions = extractBridgeActions(
            sbn, config, theme,
            actions = sourceActions(sbn),
            plainButtonColor = BUTTON_GREY
        )

        builder.setChatInfo(
            title = title,
            content = if (timer.isPaused) formatClock(timer.shownMillis(now)) else null,
            timer = if (timer.isPaused) null else TimerInfo(if (timer.isCountdown) -1 else 1, timer.at, timer.shownMillis(now), now),
            pictureKey = picKey,
            actionKeys = actions.map { it.action.key },
            titleColor = if (theme == null) WHITE else null,
            titleColorDark = if (theme == null) WHITE else null,
            contentColor = if (theme == null) GREY else null,
            contentColorDark = if (theme == null) GREY else null
        )
        builder.blackCard(theme)

        when {
            // Digits only move by themselves while running.
            timer.isPaused -> builder.setBigIslandInfo(
                left = ImageTextInfoLeft(1, PicInfo(1, picKey), TextInfo("", "")),
                right = ImageTextInfoRight(type = 2, textInfo = TextInfo(formatClock(timer.shownMillis(now)), ""))
            )
            timer.isCountdown -> builder.setBigIslandCountdown(timer.at, picKey)
            else -> builder.setBigIslandCountUp(timer.at, picKey)
        }
        percent?.let { builder.setProgressBar(it, themeHighlight) }

        builder.setSmallIsland(picKey)

        actions.forEach {
            builder.addAction(it.action)
            it.actionImage?.let { pic -> builder.addPicture(pic) }
        }
        builder.setIslandConfig(timeout = IslandLifetimePolicy.sourceOwnedTimeout(NotificationType.TIMER), highlightColor = theme?.global?.highlightColor ?: "#FF9500", expandedTimeMs = config.floatTimeout)

        return HyperIslandData(builder.buildResourceBundle(), builder.buildJsonParam())
    }

    /** Xiaomi's clock keeps pause and resume out of the standard actions, in its own bundle. */
    @Suppress("DEPRECATION")
    private fun sourceActions(sbn: StatusBarNotification): Array<Notification.Action> {
        val own = sbn.notification.extras.getBundle("miui.focus.actions")
        val focus = own?.keySet()?.sorted()?.mapNotNull { own.getParcelable<Notification.Action>(it) }.orEmpty()
            .filter { it.actionIntent != null }
        return if (focus.isNotEmpty()) focus.toTypedArray() else sbn.notification.actions ?: emptyArray()
    }

    companion object {
        fun sourceTimer(sbn: StatusBarNotification, now: Long): SourceTimer = SourceTimer.resolve(
            focusParam = sbn.notification.extras.getString("miui.focus.param"),
            notificationWhen = sbn.notification.`when`,
            isRunning = sbn.notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),
            now = now
        )
    }
}