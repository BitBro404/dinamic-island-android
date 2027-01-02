package com.d4viddf.hyperbridge.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderPolicyTest {
    private val policy = ReminderPolicy()
    private fun notice(key: String, since: Long, stamp: Long = since) = PendingNotice(key, "com.example", key, since, stamp)
    private fun take(now: Long, vararg pending: PendingNotice) = policy.take(pending.toList(), 5, now).map { it.key }

    @Test
    fun remindsAfterTheIntervalAndThreeTimesAtMost() {
        val ana = notice("ana", since = 10)
        assertEquals(15L, policy.nextAt(listOf(ana), 5))
        assertEquals(emptyList<String>(), take(14, ana))
        assertEquals(listOf("ana"), take(15, ana))
        assertEquals(emptyList<String>(), take(19, ana))
        assertEquals(listOf("ana"), take(40, ana))
        assertEquals(listOf("ana"), take(45, ana))
        assertEquals(emptyList<String>(), take(100, ana))
        assertNull(policy.nextAt(listOf(ana), 5))
    }

    @Test
    fun aNewMessageStartsAgainAndTheSameOnePostedAgainDoesNot() {
        val ana = notice("ana", since = 0, stamp = 1)
        listOf(5L, 10L, 15L).forEach { assertEquals(listOf("ana"), take(it, ana)) }
        assertNull("the same message", policy.nextAt(listOf(ana.copy(since = 20)), 5))
        assertEquals("a new one", 25L, policy.nextAt(listOf(ana.copy(since = 20, stamp = 2)), 5))
    }

    @Test
    fun severalGoTogetherWithTheNewestFirst() {
        assertEquals(listOf("luis", "ana"), take(5, notice("ana", since = 0), notice("luis", since = 3)))
        assertEquals("told together, so they wait together", 10L, policy.nextAt(listOf(notice("ana", since = 0), notice("luis", since = 3)), 5))
    }

    @Test
    fun whatWasReadIsForgotten() {
        val ana = notice("ana", since = 0)
        take(5, ana)
        assertNull(policy.nextAt(emptyList(), 5))
        assertEquals(emptyList<String>(), take(50))
        assertEquals("back as a new one", 5L, policy.nextAt(listOf(ana), 5))
    }

    @Test
    fun itIsOffUntilTheUserChoosesAKnownInterval() {
        listOf(null, "", "0", "-5", "7", "abc").forEach { assertEquals("$it", 0, ReminderPolicy.minutes(it)) }
        ReminderPolicy.INTERVALS.forEach { assertEquals(it, ReminderPolicy.minutes("$it")) }
    }
}
