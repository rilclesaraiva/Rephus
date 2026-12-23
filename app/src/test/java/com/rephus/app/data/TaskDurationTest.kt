package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class TaskDurationTest {
    private val task = Task(1, "t", "s", "", 9, 0, emptySet())

    @Test fun tasksSavedBeforeDurationLoadWithDefaults() {
        val old = JSONObject(task.toJson().toString()).apply { remove("durationMin"); remove("untimed") }
        val loaded = taskFromJson(old)
        assertEquals(0, loaded.durationMin)
        assertFalse(loaded.untimed)
        assertEquals(DEFAULT_MINUTES, loaded.minutes())
        assertEquals(task, loaded)
    }

    @Test fun durationAndUntimedSurviveStorage() {
        val t = task.copy(durationMin = 45, untimed = true)
        assertEquals(t, taskFromJson(JSONObject(t.toJson().toString())))
        assertEquals(45, t.minutes())
    }

    @Test fun anUntimedTaskNeverGetsAnAlarmMoment() {
        val s = task.copy(untimed = true, nextAt = 99, pending = true).scheduled(1_000L, ZoneId.of("UTC"))
        assertEquals(0L, s.nextAt)
        assertFalse(s.pending)
    }

    @Test fun aTimedTaskStillSchedules() {
        assertTrue(task.scheduled(1_000L, ZoneId.of("UTC")).nextAt > 0)
    }
}
