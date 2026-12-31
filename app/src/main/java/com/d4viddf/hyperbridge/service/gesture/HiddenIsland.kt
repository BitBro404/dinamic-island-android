package com.d4viddf.hyperbridge.service.gesture

import com.d4viddf.hyperbridge.models.NotificationType

/** An island the user swiped away while its notification stays. */
data class HiddenIsland(val type: NotificationType, val title: String, val text: String) {
    /** Messages return with something new to say, music with another song, and running tasks not at all. */
    fun staysHidden(type: NotificationType, title: String, text: String): Boolean = when {
        type != this.type -> false
        type == NotificationType.MESSAGE || type == NotificationType.STANDARD -> title == this.title && text == this.text
        type == NotificationType.MEDIA -> title == this.title
        else -> true
    }
}
