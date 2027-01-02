package com.d4viddf.hyperbridge.service.hotspot

import android.net.TrafficStats
import java.net.NetworkInterface
import java.util.Locale
import kotlin.math.roundToLong

/** The Wi-Fi hotspot, told by the notice Android keeps while it is on: an app cannot ask for the devices by itself. */
object Hotspot {
    /** Bytes since the hotspot is on, as its devices see them. */
    data class Traffic(val downloaded: Long, val uploaded: Long)

    /** Only for its own interface, so what the phone itself uses does not count. */
    private val INTERFACE = Regex("""(ap|softap|swlan|ap_br_ap)\d+""")
    private const val SHORT_RATE = 4
    private val NUMBER = Regex("""\d+""")

    fun isHotspot(packageName: String, channelId: String?): Boolean = packageName == "android" && channelId == "HOTSPOT_NOTIFICATION"

    /** Null when [text] has no number. */
    fun devices(text: String?): Int? = NUMBER.find(text.orEmpty())?.value?.toIntOrNull()

    fun isInterface(name: String): Boolean = INTERFACE.matches(name)

    /** Goes through every network of the phone, so it is not for each reading. */
    fun findInterface(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().asSequence().map { it.name }.firstOrNull(::isInterface)
    }.getOrNull()

    /** What goes out of the phone is what the devices download. Null when the phone does not tell. */
    fun traffic(name: String): Traffic? =
        Traffic(downloaded = TrafficStats.getTxBytes(name), uploaded = TrafficStats.getRxBytes(name)).takeIf { it.downloaded >= 0 && it.uploaded >= 0 }

    /** Bits per second, or null when two readings cannot be compared. */
    fun rate(before: Long, now: Long, ms: Long): Long? =
        if (before < 0 || now < before || ms <= 0) null else (now - before) * 8_000 / ms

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
