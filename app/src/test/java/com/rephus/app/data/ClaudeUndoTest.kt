package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClaudeUndoTest {
    private val before = Task(1, "t", "old step", "", 9, 0, emptySet())
    private val after = before.copy(hour = 10, minute = 30, firstStep = "new step")
    private val applied = Applied("p", 1, 1, "r", 1, "t", before.fields(), after.fields())

    @Test fun undoingPutsEveryFieldBack() {
        val (t, kept) = undo(after, applied)
        assertEquals(before, t)
        assertTrue(kept.isEmpty())
    }

    @Test fun aFieldChangedByHandAfterwardsStays() {
        val (t, kept) = undo(after.copy(hour = 12), applied)
        assertEquals(12, t.hour)
        assertEquals(30, t.minute)
        assertEquals("old step", t.firstStep)
        assertEquals(listOf("time"), kept)
    }

    @Test fun aChangeToAnotherFieldDoesNotGetInTheWay() {
        val (t, _) = undo(after.copy(title = "renamed"), applied)
        assertEquals("renamed", t.title)
        assertEquals(9, t.hour)
    }

    @Test fun aFieldTheChangeNeverTouchedIsLeftAlone() {
        val onlyStep = Applied("p", 1, 1, "r", 1, "t", before.fields(), before.copy(firstStep = "new step").fields())
        val (t, _) = undo(after.copy(hour = 15), onlyStep)
        assertEquals(15, t.hour)
        assertEquals("old step", t.firstStep)
    }

    @Test fun onlyMovesAndStepsCanBeAppliedDirectly() {
        val raw = """[{"id":"a","kind":"move","taskId":1,"baseVersion":1,"payload":{"hour":10,"auto":true},"reason":"r"},
            {"id":"b","kind":"create","taskId":0,"baseVersion":0,"payload":{"title":"x","hour":9,"auto":true},"reason":"r"}]"""
        val q = parseQueue(raw)
        assertTrue(q.first { it.id == "a" }.auto)
        assertTrue(!q.first { it.id == "b" }.auto)
    }
}
