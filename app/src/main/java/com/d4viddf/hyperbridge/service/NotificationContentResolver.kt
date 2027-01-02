package com.d4viddf.hyperbridge.service

data class MessageContentCandidate(
    val sender: String?,
    val text: String?,
    val timestamp: Long? = null,
    /** Written by the user of the phone, or by nobody in particular. */
    val isOwn: Boolean = false
)

data class ResolvedNotificationContent(
    val title: String,
    val text: String,
    val hasMessageContent: Boolean,
    val latestMessageTimestamp: Long?,
    val messageCount: Int
)

/** Resolves display content without depending on any app-specific notification shape. */
object NotificationContentResolver {
    /**
     * The app shows the conversation again with what the user just answered at the end. Without the messages,
     * [hasReplyHistory] is all there is to tell.
     */
    fun isOwnReply(messages: List<MessageContentCandidate>, hasReplyHistory: Boolean): Boolean =
        if (messages.isEmpty()) hasReplyHistory
        else messages.last().isOwn && (hasReplyHistory || messages.any { !it.isOwn })

    /** How many messages of the others came after the last one of the user. */
    fun unread(messages: List<MessageContentCandidate>): Int = messages.takeLastWhile { !it.isOwn }.size

    fun resolve(
        title: CharSequence?,
        text: CharSequence?,
        bigTitle: CharSequence?,
        bigText: CharSequence?,
        messages: List<MessageContentCandidate>,
        isMessageStyle: Boolean,
        textLines: List<CharSequence?> = emptyList()
    ): ResolvedNotificationContent {
        val latestMessage = messages.lastOrNull { it.text.clean().isNotEmpty() }
        val latestTextLine = textLines.asReversed().firstOrNull { it.clean().isNotEmpty() }
        val resolvedTitle = title.clean()
            .ifEmpty { bigTitle.clean() }
            .ifEmpty { latestMessage?.sender.clean() }
        val resolvedText = text.clean()
            .ifEmpty { bigText.clean() }
            .ifEmpty { latestTextLine.clean() }
            .ifEmpty { latestMessage?.text.clean() }
        return ResolvedNotificationContent(
            title = resolvedTitle,
            text = resolvedText,
            hasMessageContent = isMessageStyle && latestMessage != null,
            latestMessageTimestamp = latestMessage?.timestamp?.takeIf { it > 0L },
            messageCount = messages.size
        )
    }

    private fun Any?.clean(): String = this?.toString()?.trim().orEmpty()
}
