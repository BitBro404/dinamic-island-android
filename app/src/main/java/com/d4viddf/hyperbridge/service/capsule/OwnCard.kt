package com.d4viddf.hyperbridge.service.capsule

import com.d4viddf.hyperbridge.R
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

/** A card the user puts together. All of them are kept as one setting. */
@Serializable
data class OwnCard(
    val name: String,
    val color: String = "#FF0A84FF",
    val pieces: List<Piece> = listOf(Piece.TOOLS, Piece.VOLUME),
    /** Package names, for [Piece.APPS]. */
    val apps: List<String> = emptyList(),
    /** For [Piece.NOTE]. */
    val note: String = ""
) {
    enum class Piece(val labelRes: Int) {
        APPS(R.string.piece_apps),
        TOOLS(R.string.piece_tools),
        BRIGHTNESS(R.string.panel_brightness),
        VOLUME(R.string.panel_volume),
        WEATHER(R.string.island_action_weather),
        STATUS(R.string.piece_status),
        NOTE(R.string.piece_note)
    }

    private fun inRange() = copy(
        name = name.take(MAX_NAME), pieces = pieces.distinct().take(MAX_PIECES).ifEmpty { listOf(Piece.TOOLS) },
        apps = apps.distinct().take(MAX_APPS), note = note.take(MAX_NOTE)
    )

    companion object {
        const val MAX_CARDS = 5
        const val MAX_PIECES = 4
        const val MAX_APPS = 5
        const val MAX_NAME = 16
        const val MAX_NOTE = 500

        fun encode(cards: List<OwnCard>): String = CapsuleStyle.json.encodeToString(cards.take(MAX_CARDS).map { it.inRange() })

        fun decode(saved: String?): List<OwnCard> =
            saved?.let { runCatching { CapsuleStyle.json.decodeFromString<List<OwnCard>>(it) }.getOrNull() }.orEmpty().take(MAX_CARDS).map { it.inRange() }
    }
}
