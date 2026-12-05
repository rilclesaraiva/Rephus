package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AdaptTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private fun ms(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()
    private fun event(type: EventType, at: Long, id: Int = 1) = Event(at, -3 * 3600, type, id)

    private val walk = Task(1, "Walk", "Shoes", "", 8, 0, (1..7).toSet(), flexible = true)
    private val evening = FreeWindow((1..7).toSet(), 18 * 60, 20 * 60)
    private val ignored = (1..3).map { event(EventType.RING, ms(it, 8)) }
    private val now = ms(4, 12)

    private fun newTime(task: Task = walk, events: List<Event> = ignored, tasks: List<Task> = listOf(task)) =
        newTimeFor(task, tasks, listOf(evening), events, now, zone)

    @Test fun movesAfterThreeBadDays() = assertEquals(18 * 60, newTime())

    @Test fun twoBadDaysAreNotEnough() = assertNull(newTime(events = ignored.drop(1)))

    @Test fun aStartOnTimeBreaksTheSequence() =
        assertNull(newTime(events = ignored + event(EventType.START, ms(3, 8, 20))))

    @Test fun aLateStartStillCountsAsBad() =
        assertEquals(10 * 60, newTimeFor(
            walk, listOf(walk), listOf(FreeWindow((1..7).toSet(), 10 * 60, 11 * 60)),
            ignored + event(EventType.START, ms(3, 10)), now, zone,
        ))

    @Test fun prefersTheHourWithMoreStarts() =
        assertEquals(19 * 60, newTime(events = ignored + event(EventType.START, ms(2, 19, 10), id = 9)))

    @Test fun fixedPendingAndOneOffTasksStay() {
        assertNull(newTime(walk.copy(flexible = false)))
        assertNull(newTime(walk.copy(pending = true)))
        assertNull(newTime(walk.copy(days = emptySet())))
    }

    @Test fun historyBeforeTheLastChangeIsIgnored() = assertNull(newTime(walk.copy(since = ms(2, 12))))

    @Test fun avoidsOtherTasksAndThePreviousTime() {
        val other = walk.copy(id = 2, hour = 18)
        assertEquals(18 * 60 + 30, newTime(tasks = listOf(walk, other)))
        assertEquals(19 * 60, newTime(walk.copy(movedFrom = 18 * 60)))
    }

    @Test fun theWindowMustCoverAllDays() =
        assertNull(newTimeFor(walk, listOf(walk), listOf(FreeWindow(setOf(1), 600, 700)), ignored, now, zone))

    @Test fun movedTaskRemembersWhereItCameFrom() {
        val moved = walk.movedTo(18 * 60, ignored, now, zone)
        assertEquals(8 * 60, moved.movedFrom)
        assertEquals(ms(4, 18), moved.nextAt)
        assertEquals(moved, taskFromJson(JSONObject(moved.toJson().toString())))
    }

    @Test fun alreadyStartedTodayRingsOnlyTomorrow() =
        assertEquals(ms(5, 18), walk.movedTo(18 * 60, listOf(event(EventType.START, ms(4, 11))), now, zone).nextAt)

    private val ready = Task(1, "Get ready", "Shower", "", 14, 0, (1..7).toSet(), flexible = true, area = "commute")
    private fun left(day: Int, hour: Int, minute: Int) = event(EventType.LEFT, ms(day, hour, minute))

    @Test fun threeLateDeparturesMeanGettingReadyEarlier() {
        val late = listOf(left(1, 15, 10), left(2, 15, 12), left(3, 15, 14))
        assertEquals(13 * 60 + 45, leaveEarlier(ready, 15 * 60, late))
        assertNull(leaveEarlier(ready, 15 * 60, late.drop(1)))
        assertNull(leaveEarlier(ready, 15 * 60, late.drop(1) + left(4, 14, 59)))
    }

    @Test fun freeWindowSurvivesStorage() =
        assertEquals(evening, freeWindowFromJson(JSONObject(evening.toJson().toString())))
}
