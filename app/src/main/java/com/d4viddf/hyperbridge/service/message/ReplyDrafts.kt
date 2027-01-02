package com.d4viddf.hyperbridge.service.message

/** What the user wrote and has not sent, by conversation. In memory only: a message should not stay on disk. */
class ReplyDrafts {
    private val drafts = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: Map.Entry<String, String>) = size > MAX
    }

    fun of(key: String): String = drafts[key].orEmpty()

    fun keep(key: String, text: String) {
        if (text.isBlank()) drafts.remove(key) else drafts[key] = text
    }

    /** The draft only goes away once [send] worked. @return whether it did. */
    fun submit(key: String, text: String, send: () -> Boolean): Boolean {
        if (text.isBlank()) return false
        keep(key, text)
        return send().also { if (it) drafts.remove(key) }
    }

    companion object {
        const val MAX = 20
    }
}
