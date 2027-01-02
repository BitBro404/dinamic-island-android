package com.d4viddf.hyperbridge.service.message

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyDraftsTest {
    private val drafts = ReplyDrafts()

    @Test
    fun eachConversationKeepsItsDraft() {
        drafts.keep("ana", "voy")
        drafts.keep("luis", "no")
        drafts.keep("luis", " ")
        assertEquals("voy", drafts.of("ana"))
        assertEquals("", drafts.of("luis"))
    }

    @Test
    fun aFailedSendKeepsTheText() {
        assertFalse(drafts.submit("ana", "voy") { false })
        assertEquals("voy", drafts.of("ana"))
        assertTrue(drafts.submit("ana", "voy") { true })
        assertEquals("", drafts.of("ana"))
    }

    @Test
    fun anEmptyReplyIsNeverSent() {
        assertFalse(drafts.submit("ana", " ") { error("sent") })
    }

    @Test
    fun onlyTheLastDraftsStay() {
        repeat(ReplyDrafts.MAX + 1) { drafts.keep("$it", "x") }
        assertEquals("", drafts.of("0"))
        assertEquals("x", drafts.of("${ReplyDrafts.MAX}"))
    }
}
