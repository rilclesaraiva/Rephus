package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CareTest {
    private val habit = Habit("x", since = 10, slips = setOf(12))

    @Test fun oneSlipDoesNotEraseTheTotal() {
        assertEquals(5L, habit.cleanDays(15))
        assertEquals(3L, habit.streak(15))
        assertEquals(0L, habit.streak(12))
        assertEquals(6L, habit.copy(slips = emptySet()).streak(15))
    }

    @Test fun habitSurvivesStorage() = assertEquals(habit, habitFromJson(JSONObject(habit.toJson().toString())))

    @Test fun amounts() {
        assertEquals(1250L, parseCents("12,50"))
        assertEquals(1200L, parseCents("12"))
        assertNull(parseCents("abc"))
        assertNull(parseCents("-3"))
    }

    @Test fun weekCountsSevenDays() {
        val day = LocalDate.of(2026, 12, 8)
        fun start(date: Int) = Event(LocalDate.of(2026, 12, date).toEpochDay() * 86_400_000 + 43_200_000, 0, EventType.START)
        val events = listOf(start(1), start(2), start(8))
        assertEquals(2, week(events, day).starts)
        assertEquals(1, week(events, day.minusDays(7)).starts)
    }
}
