package com.d4viddf.hyperbridge.service.transfer

/**
 * Files sent or received with Bluetooth, Quick Share or Xiaomi Share. They come from parts of the system, most of them
 * without an icon in the launcher, so they are told by their channel: its name depends on the language, its id does not.
 */
object FileTransfer {
    enum class State { WAITING, RUNNING, DONE, FAILED }

    private val CHANNELS = mapOf(
        "com.android.bluetooth" to setOf("opp_notification_channel"),
        "com.miui.mishare.connectivity" to setOf("mishare_files_notification", "mishare_files_notification_low_priority"),
        "com.google.android.gms" to setOf("nearby_sharing_file", "nearby_sharing_alert")
    )
    // shortcut: only Spanish and English, so in another language it shows the text of the notice without its end.
    /** Bluetooth counts both ends in one text: "1 successful, 0 unsuccessful". */
    private val FAILED = Regex("""(?<!\b0 )\b(unsuccessful|fail|error|fallid|cancel|declin|rechaz|interrump)|\b(not|no se (ha |han |pudo |pudieron )?)\s*(sent|received|env|recib)""", RegexOption.IGNORE_CASE)
    private val DONE = Regex("""\b(sent|received|complete|successful|finished|enviad|recibid|complet|correct|finaliz)""", RegexOption.IGNORE_CASE)
    private val INCOMING = Regex("""\b(receiv|recib|recep|incoming|entrante|wants to|quiere)""", RegexOption.IGNORE_CASE)
    private val OUTGOING = Regex("""\b(send|sent|env[ií])""", RegexOption.IGNORE_CASE)

    fun isTransfer(packageName: String, channelId: String?): Boolean = channelId != null && channelId in CHANNELS[packageName].orEmpty()

    /** [isMoving] when it has a progress that is not at its end. */
    fun state(text: String, isMoving: Boolean): State = when {
        isMoving -> State.RUNNING
        FAILED.containsMatchIn(text) -> State.FAILED
        DONE.containsMatchIn(text) -> State.DONE
        else -> State.WAITING
    }

    /** The name of the icon of the capsule that tells where it goes. */
    fun icon(text: String): String = when {
        INCOMING.containsMatchIn(text) -> "Download"
        OUTGOING.containsMatchIn(text) -> "Upload"
        else -> "Share"
    }
}
