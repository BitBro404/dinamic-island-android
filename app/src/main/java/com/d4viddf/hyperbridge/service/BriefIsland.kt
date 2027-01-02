package com.d4viddf.hyperbridge.service

import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.service.capsule.CapsuleEvent
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.translators.BaseTranslator
import com.d4viddf.hyperbridge.util.ShizukuManager
import com.d4viddf.hyperbridge.util.emojiBitmap
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.HyperPicture
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** An island that shows an emoji and a battery ring for a few seconds and removes itself. */
class BriefIsland(
    context: Context,
    private val scope: CoroutineScope,
    private val business: String,
    /** For the capsule: a [CapsuleEvent] type, when two icons say it all. */
    private val type: String? = null,
    private val onActiveChanged: (Boolean) -> Unit
) : BaseTranslator(context) {
    private val id = business.hashCode()
    private var hideJob: Job? = null
    private var shown = false

    /**
     * [percent] draws a ring, red from 20 % down; without it [pill] takes its place. [picture] goes instead of the
     * emoji, and a tap sends [open].
     */
    fun show(
        emoji: String, title: String, detail: String, percent: Int?,
        pill: String = detail, picture: Bitmap? = null, open: PendingIntent? = null
    ) {
        val color = if (percent != null && percent <= LOW_BATTERY) RED else GREEN
        val builder = HyperIslandNotification.Builder(context, business, title)
        builder.setEnableFloat(false)
        builder.setIslandFirstFloat(false)
        builder.setShowNotification(false)
        builder.setIslandConfig(timeout = (VISIBLE_MS / 1000).toInt(), dismissible = true, highlightColor = color)
        builder.addPicture(HyperPicture(PIC, picture ?: emojiBitmap(emoji)))
        builder.addPicture(getTransparentPicture(PIC_BADGE_BLANK))
        builder.setBackground(picKey = null, color = BLACK, type = 1)
        builder.setChatInfo(
            title = title, content = detail, pictureKey = PIC, appPkg = PIC_BADGE_BLANK,
            titleColor = WHITE, titleColorDark = WHITE, contentColor = GREY, contentColorDark = GREY
        )
        if (percent != null) {
            builder.setBigIslandProgressCircle(PIC, "$percent%", percent, color, true)
        } else {
            builder.setBigIslandInfo(
                left = ImageTextInfoLeft(1, PicInfo(1, PIC), TextInfo("", "")),
                right = ImageTextInfoRight(type = 2, textInfo = TextInfo(pill, ""))
            )
        }
        builder.setSmallIsland(PIC)

        val notification = NotificationCompat.Builder(context, BridgeNotificationChannels.ACTIVE)
            .setSmallIcon(R.drawable.ic_charging_bolt)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(open)
            .setSilent(true)
            .setTimeoutAfter(VISIBLE_MS)
            .addExtras(builder.buildResourceBundle())
            .build()
        notification.extras.putString("miui.focus.param", builder.buildJsonParam())
        notification.extras.putString(CapsuleIslands.EXTRA_TYPE, type)
        shown = true
        onActiveChanged(true)
        ShizukuManager.notify(context, id, notification)
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(VISIBLE_MS)
            hide()
        }
    }

    fun hide() {
        if (!shown) return
        shown = false
        hideJob?.cancel()
        ShizukuManager.cancelPlain(context, id)
        onActiveChanged(false)
    }

    private companion object {
        const val PIC = "brief_icon"
        const val PIC_BADGE_BLANK = "brief_badge_blank"
        const val GREEN = "#34C759"
        const val RED = "#FF3B30"
        const val LOW_BATTERY = 20
        const val VISIBLE_MS = 6_000L
    }
}
