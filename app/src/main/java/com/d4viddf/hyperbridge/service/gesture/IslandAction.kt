package com.d4viddf.hyperbridge.service.gesture

import com.d4viddf.hyperbridge.R

/** What a gesture on the island does. [app] is only used by [Kind.APP]. */
data class IslandAction(val kind: Kind, val app: String? = null) {
    /** [needsCapsule]: it acts on what the capsule of the app shows. */
    enum class Kind(val labelRes: Int, val needsCapsule: Boolean = false) {
        OPEN_CARD(R.string.island_action_card, needsCapsule = true),
        OWN_CARDS(R.string.island_action_own_cards, needsCapsule = true),
        OPEN_SOURCE(R.string.island_action_source, needsCapsule = true),
        DELETE(R.string.island_action_delete, needsCapsule = true),
        HIDE(R.string.island_action_hide, needsCapsule = true),
        SWITCH(R.string.island_action_switch, needsCapsule = true),
        /** To the side of the swipe. With nothing else to show, it deletes the alert. */
        BROWSE(R.string.island_action_browse, needsCapsule = true),
        SHADE(R.string.island_action_shade),
        WEATHER(R.string.island_action_weather),
        PANEL(R.string.island_action_panel),
        TORCH(R.string.panel_torch),
        NOTIFICATIONS(R.string.island_action_notifications),
        QUICK_SETTINGS(R.string.island_action_quick_settings),
        PLAY_PAUSE(R.string.island_action_play_pause),
        NEXT(R.string.panel_music_next),
        PREVIOUS(R.string.panel_music_previous),
        SCREENSHOT(R.string.island_action_screenshot),
        LOCK(R.string.island_action_lock),
        APP(R.string.island_action_app),
        NONE(R.string.island_action_none)
    }

    fun encode(): String = if (kind == Kind.APP) "${kind.name}:${app.orEmpty()}" else kind.name

    companion object {
        /** Null for a value that cannot be used, so the caller falls back to its default. */
        fun decode(saved: String?): IslandAction? {
            val kind = Kind.entries.find { it.name == saved?.substringBefore(':') } ?: return null
            if (kind != Kind.APP) return IslandAction(kind)
            return saved?.substringAfter(':', "")?.takeIf { it.isNotBlank() }?.let { IslandAction(kind, it) }
        }
    }
}
