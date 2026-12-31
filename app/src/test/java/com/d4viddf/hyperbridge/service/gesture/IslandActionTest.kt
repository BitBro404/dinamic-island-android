package com.d4viddf.hyperbridge.service.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class IslandActionTest {
    @Test
    fun everyActionSurvivesBeingSaved() {
        IslandAction.Kind.entries.forEach { kind ->
            val action = IslandAction(kind, if (kind == IslandAction.Kind.APP) "com.example.app" else null)
            assertEquals(action, IslandAction.decode(action.encode()))
        }
    }

    @Test
    fun gesturesHaveTheirOwnSettingAndAnActionThatWorks() {
        assertEquals(IslandTrigger.entries.size, IslandTrigger.entries.map { it.key }.toSet().size)
        IslandTrigger.entries.filterNot { it.needsCapsule }.forEach { assertFalse(it.name, it.default.kind.needsCapsule) }
    }

    @Test
    fun unusableValuesAreRejected() {
        listOf(null, "", "OTHER", "APP", "APP:").forEach { assertNull(it, IslandAction.decode(it)) }
    }
}
