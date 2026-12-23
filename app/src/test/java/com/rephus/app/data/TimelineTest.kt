package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineTest {
    private fun t(id: Int, h: Int, m: Int, d: Int) = Task(id, "t$id", "s", "", h, m, emptySet(), durationMin = d)

    @Test fun touchingTasksDoNotOverlapButCrossingOnesDo() {
        val a = t(1, 9, 0, 60)
        assertFalse(overlapsAny(listOf(a), 2, 10 * 60, 11 * 60))
        assertTrue(overlapsAny(listOf(a), 2, 9 * 60 + 30, 10 * 60 + 30))
    }

    @Test fun aTaskNeverOverlapsItselfOrAnUntimedOne() {
        val a = t(1, 9, 0, 60)
        assertFalse(overlapsAny(listOf(a), 1, 9 * 60, 10 * 60))
        assertFalse(overlapsAny(listOf(a.copy(untimed = true)), 2, 9 * 60, 10 * 60))
    }

    @Test fun overlappingTasksShareColumns() {
        val slots = layoutSlots(listOf(t(1, 9, 0, 60), t(2, 9, 30, 60), t(3, 12, 0, 30)))
        assertEquals(2, slots.first { it.task.id == 1 }.columns)
        assertEquals(1, slots.first { it.task.id == 2 }.column)
        assertEquals(1, slots.first { it.task.id == 3 }.columns)
    }

    @Test fun snappingKeepsTheBlockInsideTheDay() {
        assertEquals(1440 - 60, snapped(1430, 60))
        assertEquals(0, snapped(-20, 30))
        assertEquals(125, snapped(127, 30))
    }

    @Test fun defaultLengthIsUsedWhenNoneWasSaid() {
        assertEquals(9 * 60 + DEFAULT_MINUTES, t(1, 9, 0, 0).endMinute())
    }
}
