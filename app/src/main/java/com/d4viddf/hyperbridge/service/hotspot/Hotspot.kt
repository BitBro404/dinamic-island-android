package com.d4viddf.hyperbridge.service.hotspot

import android.net.TrafficStats
import java.net.NetworkInterface
import java.util.Locale
import kotlin.math.roundToLong

/** The Wi-Fi hotspot, told by the notice Android keeps while it is on: an app cannot ask for the devices by itself. */
object Hotspot {
    /** Bytes of the mobile data since the phone started. */
    data class Traffic(val downloaded: Long, val uploaded: Long) {
        val total get() = downloaded + uploaded
    }

    /** It is only there while the hotspot is on. */
    private val INTERFACE = Regex("""(ap|softap|swlan|ap_br_ap)\d+""")
    private const val SHORT_RATE = 4
    private val NUMBER = Regex("""\d+""")

    fun isHotspot(packageName: String, channelId: String?): Boolean = packageName == "android" && channelId == "HOTSPOT_NOTIFICATION"

    /** Null when [text] has no number. */
    fun devices(text: String?): Int? = NUMBER.find(text.orEmpty())?.value?.toIntOrNull()

    fun isInterface(name: String): Boolean = INTERFACE.matches(name)

    fun findInterface(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence().map { it.name }.firstOrNull(::isInterface)
    }.getOrNull()

    /**
     * The mobile data of the phone and the devices together. The system sends the data of the devices through a shortcut
     * that skips the counters of the hotspot itself, so those stay almost still.
     */
    fun traffic() = Traffic(downloaded = TrafficStats.getMobileRxBytes(), uploaded = TrafficStats.getMobileTxBytes())

    /** Next to the camera there is no room for the unit, nor for five digits. */
    fun shortRateText(bits: Long?, isMbps: Boolean, locale: Locale): String {
        val amount = rateText(bits, isMbps, locale).substringBefore(' ')
        return when {
            bits == null || amount.length <= SHORT_RATE -> amount
            isMbps -> "${(bits / 1_000_000.0).roundToLong()}"
            else -> "${(bits / 1_000_000.0).roundToLong()}k"
        }
    }

    fun rateText(bits: Long?, isMbps: Boolean, locale: Locale): String = when {
        bits == null -> "–"
        isMbps -> "%.1f Mbps".format(locale, bits / 1_000_000.0)
        else -> "${(bits / 1_000.0).roundToLong()} kbps"
    }
}
