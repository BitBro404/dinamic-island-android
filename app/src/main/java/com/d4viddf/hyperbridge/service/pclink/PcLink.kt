package com.d4viddf.hyperbridge.service.pclink

/** Reads the computers named in the status notification of the apps that link a phone to a PC. */
object PcLinkNotice {
    /** Their "persistent" channel says "Connected to: a, b", with a colon in every language. */
    private val KDE_FAMILY = setOf("org.kde.kdeconnect_tp", "com.zorinos.zorin_connect")
    private const val KDE_CHANNEL = "persistent"

    // shortcut: wording not documented by these apps, English and Spanish only; adjust once seen on a phone.
    private val BY_TEXT = setOf("com.microsoft.appmanager", "com.xiaomi.mirror", "com.sand.airdroid")
    private val connectedTo = Regex(
        """(?<!\p{L})(?<!\bno )(?<!\bnot )(?<!\bno está )(?:connected to|(?:conectado|vinculado) (?:a|con))\s*:?\s*(\S.*)""",
        RegexOption.IGNORE_CASE
    )

    /** Null when this is not a status notification; empty when it says that nothing is connected. */
    fun computers(packageName: String, channelId: String?, title: String, text: String): Set<String>? = when (packageName) {
        in KDE_FAMILY -> if (channelId != KDE_CHANNEL) null else {
            val colon = text.indexOfFirst { it == ':' || it == '：' }
            if (colon < 0) emptySet() else names(text.substring(colon + 1))
        }
        in BY_TEXT -> listOf(title, text).firstNotNullOfOrNull { connectedTo.find(it) }?.let { names(it.groupValues[1]) }
        else -> null
    }

    private fun names(list: String) = list.split(", ").map { it.trim().trimEnd('.') }.filter { it.isNotEmpty() }.toSet()
}

/** Which computers are new. Links drop and return with the Wi-Fi, so each one is named once per half hour. */
class PcLinkAnnouncements {
    private val connected = HashMap<String, Set<String>>()
    private val lastShown = HashMap<String, Long>()

    fun onStatus(app: String, computers: Set<String>, now: Long): List<String> {
        val previous = connected.put(app, computers).orEmpty()
        return (computers - previous)
            .filter { name -> lastShown[name]?.let { now - it >= REPEAT_MS } ?: true }
            .onEach { lastShown[it] = now }
    }

    private companion object {
        const val REPEAT_MS = 30 * 60_000L
    }
}
