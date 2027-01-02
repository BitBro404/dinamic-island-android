package com.d4viddf.hyperbridge.service.payment

import android.app.KeyguardManager
import android.app.Notification
import android.content.Context
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.integration.xiaomi.HyperIslandProtocolOptions
import com.d4viddf.hyperbridge.integration.xiaomi.KEYGUARD_ISLAND_PROPERTY
import com.d4viddf.hyperbridge.integration.xiaomi.buildJsonParam
import com.d4viddf.hyperbridge.service.BridgeNotificationChannels
import com.d4viddf.hyperbridge.service.translators.BaseTranslator
import com.d4viddf.hyperbridge.util.ShizukuManager
import io.github.d4viddf.hyperisland_kit.HyperIslandNotification
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoLeft
import io.github.d4viddf.hyperisland_kit.models.ImageTextInfoRight
import io.github.d4viddf.hyperisland_kit.models.PicInfo
import io.github.d4viddf.hyperisland_kit.models.TextInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shows a short island when Google Wallet reports a purchase, including NFC ones. */
class PaymentIslandController(
    context: Context,
    private val scope: CoroutineScope,
    private val onIslandActiveChanged: (Boolean) -> Unit
) : BaseTranslator(context) {
    private var hideJob: Job? = null

    fun onSourceNotificationPosted(sbn: StatusBarNotification): Boolean {
        val source = sbn.notification
        val isSummary = source.flags and Notification.FLAG_GROUP_SUMMARY != 0
        val title = source.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = source.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (PaymentNotice.isPurchase(sbn.packageName, source.channelId, isSummary)) {
            show(PaymentNotice.parse(title, text), sbn, context.getString(R.string.payment_island_notice), isPurchase = true)
        } else if (PaymentNotice.isMovement(sbn.packageName, title, text, isSummary)) {
            val app = runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(sbn.packageName, 0)).toString() } }.getOrDefault("")
            val detail = listOf(title, text).filter { it.isNotBlank() }.joinToString(" · ")
            show(PaymentNotice.parse(app, detail), sbn, app, isPurchase = false)
        } else return false
        return true
    }

    /** [app] is all it says while the phone is locked, unless it is a purchase that went well. */
    private fun show(notice: PaymentNotice, source: StatusBarNotification, app: String, isPurchase: Boolean) {
        val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val status = if (notice.approved && isPurchase) context.getString(R.string.payment_island_done) else app
        // Merchant and amount stay hidden while the phone is locked.
        val title = if (locked) status else notice.merchant.ifBlank { status }
        val detail = if (locked) "" else notice.detail
        val right = if (locked) status else notice.amount ?: status

        val builder = HyperIslandNotification.Builder(context, BUSINESS, title)
        builder.setEnableFloat(!locked)
        builder.setIslandFirstFloat(!locked)
        builder.setShowNotification(false)
        builder.setIslandConfig(
            timeout = (VISIBLE_MS / 1000).toInt(),
            dismissible = true,
            highlightColor = if (notice.approved) GREEN else GREY,
            expandedTimeMs = 5
        )
        builder.addPicture(
            when {
                notice.approved -> getColoredPicture(PIC, R.drawable.rounded_check_circle_24, GREEN)
                notice.rejected -> getColoredPicture(PIC, R.drawable.rounded_cancel_24, RED)
                else -> getColoredPicture(PIC, R.drawable.ic_payment_card, "#FFFFFF")
            }
        )
        builder.addPicture(getTransparentPicture(PIC_BADGE_BLANK))
        builder.setBackground(picKey = null, color = "#000000", type = 1)
        builder.setChatInfo(
            title = title,
            content = detail,
            pictureKey = PIC,
            appPkg = PIC_BADGE_BLANK,
            titleColor = "#FFFFFF",
            titleColorDark = "#FFFFFF",
            contentColor = GREY,
            contentColorDark = GREY
        )
        builder.setBigIslandInfo(
            left = ImageTextInfoLeft(1, PicInfo(1, PIC), TextInfo("", "")),
            right = ImageTextInfoRight(type = 2, textInfo = TextInfo(title = right, content = ""))
        )
        builder.setSmallIsland(PIC)

        val notification = NotificationCompat.Builder(context, BridgeNotificationChannels.ACTIVE)
            .setSmallIcon(R.drawable.ic_payment_card)
            .setContentTitle(title)
            .setContentText(detail)
            .setContentIntent(source.notification.contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setSilent(true)
            .setTimeoutAfter(VISIBLE_MS)
            .addExtras(builder.buildResourceBundle())
            .build()
        notification.extras.putString(CapsuleIslands.EXTRA_SOURCE_KEY, source.key)
        notification.extras.putString(
            "miui.focus.param",
            builder.buildJsonParam(HyperIslandProtocolOptions(islandProperty = if (locked) KEYGUARD_ISLAND_PROPERTY else 1))
        )

        hideJob?.cancel()
        onIslandActiveChanged(true)
        ShizukuManager.notify(context, NOTIFICATION_ID, notification)
        hideJob = scope.launch {
            delay(VISIBLE_MS)
            ShizukuManager.cancelPlain(context, NOTIFICATION_ID)
            onIslandActiveChanged(false)
        }
    }

    fun stop() {
        hideJob?.cancel()
        ShizukuManager.cancelPlain(context, NOTIFICATION_ID)
    }

    companion object {
        private const val BUSINESS = "hyperbridge_payment"
        val NOTIFICATION_ID = BUSINESS.hashCode()
        private const val PIC = "payment_icon"
        private const val PIC_BADGE_BLANK = "payment_badge_blank"
        private const val GREEN = "#34C759"
        private const val RED = "#FF3B30"
        private const val GREY = "#8E8E93"
        private const val VISIBLE_MS = 8_000L
    }
}
