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
