package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class StreakTest {
    private val today = LocalDate.of(2026, 12, 20)
    private fun at(day: LocalDate) = day.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    private fun ev(day: LocalDate, type: EventType, id: Int) = Event(at(day), 0, type, id)

    @Test fun allSomeMissedAndNone() {
        val d = today
        val events = listOf(
            ev(d, EventType.RING, 1), ev(d, EventType.START, 1),
            ev(d.minusDays(1), EventType.RING, 1), ev(d.minusDays(1), EventType.RING, 2), ev(d.minusDays(1), EventType.START, 1),
            ev(d.minusDays(2), EventType.RING, 1),
        )
        val s = dayStatuses(events)
        assertEquals(DayStatus.ALL, s[d])
        assertEquals(DayStatus.SOME, s[d.minusDays(1)])
        assertEquals(DayStatus.MISSED, s[d.minusDays(2)])
        assertEquals(null, s[d.minusDays(3)])
    }

    @Test fun aStartWithoutARingIsAPerfectDay() {
        assertEquals(DayStatus.ALL, dayStatuses(listOf(ev(today, EventType.START, 7)))[today])
    }

    @Test fun streakSkipsEmptyDaysAndBreaksOnAMiss() {
        fun all(day: LocalDate) = listOf(ev(day, EventType.RING, 1), ev(day, EventType.START, 1))
        val events = all(today.minusDays(5)) + all(today.minusDays(4)) +
            listOf(ev(today.minusDays(3), EventType.RING, 1)) + // missed: breaks
            all(today.minusDays(1)) // today empty so far, day 2 ago empty
        val result = streaks(dayStatuses(events), today)
        assertEquals(2, result.best)
        assertEquals(1, result.current)
    }

    @Test fun todayDoesNotBreakTheRunBeforeItIsOver() {
        val events = listOf(ev(today.minusDays(1), EventType.START, 1), ev(today, EventType.RING, 1))
        assertEquals(1, streaks(dayStatuses(events), today).current)
    }

    @Test fun noEventsMeansZero() {
        assertEquals(Streaks(0, 0), streaks(emptyMap(), today))
        val t = totals(emptyList(), emptyMap(), today)
        assertEquals(Totals(0, 0, 0, 0.0), t)
    }

    @Test fun totalsAndRate() {
        val events = listOf(
            ev(today, EventType.RING, 1), ev(today, EventType.START, 1),
            ev(today.minusDays(1), EventType.RING, 1),
        )
        val t = totals(events, dayStatuses(events), today)
        assertEquals(1, t.perfectDays)
        assertEquals(1, t.starts)
        assertEquals(50, t.ratePercent)
        assertEquals(0.5, t.perDay, 0.001)
    }
}
