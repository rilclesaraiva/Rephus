package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DayTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun ms(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()
    private fun event(type: EventType, day: Int, hour: Int = 9, id: Int = 1, value: String = "") =
        Event(ms(day, hour), -3 * 3600, type, id, value = value)
    private val task = Task(1, "A", "B", "", 18, 0, (1..7).toSet(), nextAt = ms(5, 18))

    @Test fun hoursLaterCountFromItsTime() = assertEquals(ms(5, 19), task.putOff(ms(5, 12), 1, zone)?.nextAt)

    @Test fun tomorrowKeepsTheUsualTime() = assertEquals(ms(6, 18), task.putOff(ms(5, 12), 0, zone)?.nextAt)

    @Test fun otherDaysAndBedtimeStay() {
        assertNull(task.copy(nextAt = ms(6, 18)).putOff(ms(5, 12), 1, zone))
        assertNull(task.copy(area = "sleep").putOff(ms(5, 12), 1, zone))
    }

    @Test fun aChangedDayIsNotABadDay() {
        val events = listOf(event(EventType.RING, 4), event(EventType.CHANGED, 4, 10), event(EventType.RING, 3))
        assertEquals(listOf(false), answeredDays(task, events, ms(5, 12)))
        assertFalse(needsRestart(events.take(2), ms(8, 12)))
    }

    @Test fun threeStopsInARowSuggestASmallerStep() {
        val stops = (1..3).map { event(EventType.FINISH, it, value = "stopped") }
        assertEquals(task, tooBig(listOf(task), stops))
        assertNull(tooBig(listOf(task), stops.drop(1)))
    }

    @Test fun heavyDayComparesWithTheUsualOne() {
        val starts = (1..3).map { event(EventType.START, it) }
        val four = (1..4).map { task.copy(id = it) }
        assertEquals(4 to 1, heavyDay(four, starts, ms(5, 12), LocalDate.of(2026, 12, 5), zone))
        assertNull(heavyDay(four.take(3), starts, ms(5, 12), LocalDate.of(2026, 12, 5), zone))
    }
}
