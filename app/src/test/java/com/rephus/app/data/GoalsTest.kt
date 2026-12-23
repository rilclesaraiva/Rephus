package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class GoalsTest {
    private val day = LocalDate.of(2026, 12, 20)
    private fun at(h: Int, m: Int) = day.atTime(h, m).toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun ev(type: EventType, h: Int, m: Int, id: Int = 1, area: String = "home") =
        Event(at(h, m), 0, type, id, "t", area)

    private val log = listOf(
        ev(EventType.START, 9, 0), ev(EventType.FINISH, 9, 40),
        ev(EventType.START, 11, 0, id = 2, area = "work"), ev(EventType.FINISH, 11, 20, id = 2, area = "work"),
    )

    @Test fun minutesAreFromStartToFinishOfTheSameTask() {
        assertEquals(60, minutesDone(log, "", day, day))
        assertEquals(40, minutesDone(log, "home", day, day))
    }

    @Test fun finishedTasksAreCountedPerAreaAndPeriod() {
        assertEquals(2, tasksFinished(log, "", day, day))
        assertEquals(1, tasksFinished(log, "work", day, day))
        assertEquals(0, tasksFinished(log, "", day.plusDays(1), day.plusDays(2)))
    }

    @Test fun aStartThatWasNeverClosedIsCapped() {
        val open = listOf(ev(EventType.START, 1, 0), Event(at(23, 0), 0, EventType.FINISH, 1, "t", "home"))
        assertEquals(480, minutesDone(open, "", day, day))
    }

    @Test fun aMinimumIsReachedAtTheTargetAndAMaximumBelowIt() {
        val min = Goal(1, "g", true, 60, "", false, day.toEpochDay() + 5, day.toEpochDay())
        assertTrue(min.reached(60)); assertFalse(min.reached(59))
        val max = min.copy(max = true)
        assertTrue(max.reached(60)); assertFalse(max.reached(61))
        assertEquals(0.5f, min.fraction(30), 0.001f)
    }

    @Test fun anExpiredMinimumKeepsCountingThroughToday() {
        val g = Goal(1, "g", false, 5, "", false, day.toEpochDay() - 2, day.toEpochDay() - 3)
        assertEquals(2, g.progress(log, day))
        val limit = g.copy(max = true)
        assertEquals(0, limit.progress(log, day)) // a limit stops at its deadline
    }

    @Test fun startsAreGroupedByHour() {
        val hours = startsByHour(log)
        assertEquals(1, hours[9]); assertEquals(1, hours[11]); assertEquals(0, hours[10])
    }

    @Test fun areasAreSortedByTime() {
        assertEquals(listOf("home" to 40, "work" to 20), minutesByArea(log, day, day))
    }
}
