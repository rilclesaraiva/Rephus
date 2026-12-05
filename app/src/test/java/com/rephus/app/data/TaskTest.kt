package com.rephus.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TaskTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun at(day: Int, hour: Int, minute: Int = 0) = ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone)
    private fun ms(time: ZonedDateTime) = time.toInstant().toEpochMilli()
    private val lunch = Task(1, "Lunch", "Cook rice", "", 11, 0, setOf(1, 5)) // Monday and Friday

    @Test fun sameDayWhenTimeIsAhead() = assertEquals(at(4, 11), nextOccurrence(at(4, 9), 11, 0, setOf(5)))

    @Test fun skipsToNextSelectedDay() = assertEquals(at(7, 11), nextOccurrence(at(4, 11), 11, 0, setOf(1, 5)))

    @Test fun oneOffGoesToTomorrow() = assertEquals(at(5, 8), nextOccurrence(at(4, 9), 8, 0, emptySet()))

    @Test fun ringsAgainSoonerAfterTwoPostponements() {
        assertEquals(5 * 60_000L, lunch.rung(0).nextAt)
        assertEquals(2 * 60_000L, lunch.copy(postponed = 2).rung(0).nextAt)
        assertTrue(lunch.rung(0).pending)
    }

    @Test fun startingEarlySkipsThatOccurrence() {
        val next = lunch.copy(nextAt = ms(at(4, 11))).begin(ms(at(4, 10)), zone)
        assertEquals(ms(at(7, 11)), next.nextAt)
    }

    @Test fun tasksSavedByTheFirstFormatStillLoad() {
        val old = lunch.toJson().apply { listOf("area", "important", "obstacle", "plan", "startedAt", "flexible", "movedFrom", "movedSeen", "since", "every", "due", "voice", "early").forEach { remove(it) } }
        assertEquals(lunch, taskFromJson(org.json.JSONObject(old.toString())))
    }

    private val nails = Task(3, "Nails", "Get the clipper", "", 20, 0, emptySet(), every = 10)

    @Test fun intervalCountsFromTheDayItWasStarted() {
        val done = nails.copy(pending = true).begin(ms(at(4, 22)), zone)
        assertEquals(ms(at(14, 20)), done.nextAt)
        assertEquals(done.copy(startedAt = 0), done.finish())
    }

    @Test fun editingKeepsTheDayAnIntervalTaskIsWaitingFor() {
        val old = nails.copy(nextAt = ms(at(14, 20)))
        val edited = nails.copy(note = "new", nextAt = ms(at(4, 20)))
        assertEquals(ms(at(14, 20)), edited.keepingDayOf(old, ms(at(4, 9))).nextAt)
        assertEquals(ms(at(4, 20)), edited.copy(every = 5).keepingDayOf(old, ms(at(4, 9))).nextAt)
    }

    @Test fun aDeadlineTaskComesBackEveryDayUntilDone() {
        val essay = nails.copy(every = 0, due = 20_800, pending = true)
        val worked = essay.begin(ms(at(4, 22)), zone)
        assertEquals(ms(at(5, 20)), worked.nextAt)
        assertEquals(worked.copy(startedAt = 0), worked.finish())
    }

    @Test fun aBroughtForwardAlarmDoesNotRingAgainAtTheUsualTime() {
        val early = lunch.copy(nextAt = ms(at(4, 11))).advanced(ms(at(4, 8)), 20)
        assertEquals(ms(at(4, 10, 40)), early.nextAt)
        assertEquals(ms(at(7, 11)), early.begin(ms(at(4, 10, 41)), zone).nextAt)
    }

    @Test fun importantPendingTaskComesFirst() {
        val a = lunch.copy(pending = true, nextAt = 1)
        val b = lunch.copy(id = 2, pending = true, nextAt = 2, important = true)
        assertEquals(b, currentTask(listOf(a, b)))
    }

    @Test fun oneOffEndsOnlyWhenFinished() {
        val doing = lunch.copy(days = emptySet(), pending = true).begin(5, zone)
        assertEquals(0L, doing.nextAt)
        assertEquals(doing, currentTask(listOf(doing)))
        assertNull(doing.finish())
    }

    @Test fun startingTwiceChangesNothing() {
        val once = lunch.copy(pending = true, nextAt = ms(at(4, 11))).begin(ms(at(4, 11, 2)), zone)
        assertEquals(once, once.begin(ms(at(4, 11, 3)), zone))
    }

    @Test fun damagedTextIsReportedInsteadOfCrashing() =
        assertNull(parseList("[{oops") { array, i -> array.getString(i) })
}
