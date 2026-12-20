package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TodayTest {
    private val today = LocalDate.of(2026, 12, 21) // a Monday
    private val zone = ZoneOffset.UTC

    private fun task(days: Set<Int> = emptySet(), nextAt: Long = 0, pending: Boolean = false, due: Long = 0) =
        Task(1, "t", "s", "", 9, 0, days, nextAt = nextAt, pending = pending, due = due)

    @Test fun lateWhenPendingOrDeadlinePassed() {
        assertTrue(task(pending = true).isLate(today))
        assertTrue(task(due = today.minusDays(1).toEpochDay()).isLate(today))
        assertFalse(task(due = today.toEpochDay()).isLate(today))
    }

    @Test fun weekdayTaskOccursOnItsDaysFromTodayOn() {
        val monday = task(days = setOf(1))
        assertTrue(monday.occursOn(today, today, zone))
        assertTrue(monday.occursOn(today.plusDays(7), today, zone))
        assertFalse(monday.occursOn(today.plusDays(1), today, zone))
        assertFalse(monday.occursOn(today.minusDays(7), today, zone))
    }

    @Test fun oneOffTaskOccursOnTheDayOfNextAt() {
        val at = today.plusDays(2).atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        assertTrue(task(nextAt = at).occursOn(today.plusDays(2), today, zone))
        assertFalse(task(nextAt = at).occursOn(today, today, zone))
    }

    @Test fun lateTaskIsNotOnAnyDay() {
        assertFalse(task(pending = true, days = setOf(1)).occursOn(today, today, zone))
    }

    @Test fun weekStartsOnMonday() {
        val week = weekOf(today.plusDays(3))
        assertEquals(today, week.first())
        assertEquals(today.plusDays(6), week.last())
    }

    @Test fun doneListsEachTaskOnce() {
        fun finish(id: Int, at: Long) = Event(at, 0, EventType.FINISH, id, "t$id")
        val noon = today.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val done = doneOn(listOf(finish(1, noon), finish(1, noon + 1000), finish(2, noon + 2000), finish(3, noon - 86_400_000)), today)
        assertEquals(listOf(2, 1), done.map { it.taskId })
    }
}
