package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

class EventsTest {
    private val brazil = ZoneOffset.ofHours(-3)
    private fun event(type: EventType, day: Int, hour: Int, minute: Int = 0) = Event(
        OffsetDateTime.of(2026, 12, day, hour, minute, 0, 0, brazil).toInstant().toEpochMilli(),
        brazil.totalSeconds,
        type,
    )

    @Test fun sixUnansweredAlarmsStartRestartMode() {
        val rings = List(6) { event(EventType.RING, 4, 8, it * 5) }
        val now = rings.last().at
        assertEquals(false, needsRestart(rings.take(5), now))
        assertEquals(true, needsRestart(rings, now))
        assertEquals(false, needsRestart(rings + event(EventType.START, 4, 9), now))
    }

    @Test fun twoDaysWithoutAnswerStartRestartMode() {
        val ring = listOf(event(EventType.RING, 1, 8))
        assertEquals(true, needsRestart(ring, event(EventType.OPEN, 3, 8).at))
        assertEquals(false, needsRestart(emptyList(), 0))
    }

    @Test fun getReadyCountsBackFromDeparture() {
        val now = java.time.ZonedDateTime.of(2026, 12, 4, 14, 30, 0, 0, brazil)
        assertEquals(now.withHour(14).withMinute(0), getReadyAt(now, 14, 45, 45))
        assertEquals(now.plusDays(1).withHour(7).withMinute(15), getReadyAt(now, 8, 0, 45))
    }

    @Test fun lineKeepsEverything() {
        val original = event(EventType.POSTPONE, 4, 23, 30).copy(taskId = 3, title = "A \"b\"", value = "rain\nlate")
        assertEquals(original, eventFromLine(original.toLine()))
        assertNull(eventFromLine("half a li"))
    }

    @Test fun dayFollowsTheLocalTimeOfTheMoment() = assertEquals(
        mapOf(LocalDate.of(2026, 12, 4) to 1),
        startsPerDay(listOf(event(EventType.START, 4, 23, 30), event(EventType.RING, 5, 8))),
    )

    @Test fun averageUsesTheFirstOfEachDay() = assertEquals(
        14 * 60 + 15,
        averageMinute(
            listOf(event(EventType.LEFT, 1, 14), event(EventType.LEFT, 1, 18), event(EventType.LEFT, 2, 14, 30)),
            EventType.LEFT,
            LocalDate.of(2026, 12, 1),
        ),
    )

    @Test fun weeklyAverageSpreadsOneDay() = assertEquals(
        listOf(1f, 1f),
        weeklyAverage(mapOf(LocalDate.of(2026, 12, 3) to 7), LocalDate.of(2026, 12, 4), 2),
    )
}
