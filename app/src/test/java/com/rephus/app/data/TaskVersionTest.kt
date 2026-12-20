package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TaskVersionTest {
    private val task = Task(1, "t", "s", "", 9, 0, emptySet())

    @Test fun aNewTaskStartsAtVersionOne() {
        val s = task.stamped(null, 100)
        assertEquals(1, s.version)
        assertEquals(100L, s.updatedAt)
    }

    @Test fun aRealChangeRaisesTheVersionAndMovesTheTime() {
        val first = task.stamped(null, 100)
        val second = first.copy(title = "other").stamped(first, 200)
        assertEquals(2, second.version)
        assertEquals(200L, second.updatedAt)
    }

    @Test fun savingTheSameThingChangesNothing() {
        val first = task.stamped(null, 100)
        val again = first.copy().stamped(first, 999)
        assertEquals(first, again)
    }

    @Test fun theCounterFieldsDoNotCountAsAChange() {
        val first = task.stamped(null, 100)
        val noisy = first.copy(version = 77, updatedAt = 5)
        assertEquals(first, noisy.stamped(first, 300))
    }

    @Test fun idsAreNeverReused() {
        val tasks = listOf(task.copy(id = 1), task.copy(id = 2))
        assertEquals(3, nextTaskId(tasks, 1))
        // task 3 was deleted: the stored counter still says 4
        assertEquals(4, nextTaskId(tasks, 4))
        assertEquals(1, nextTaskId(emptyList(), 1))
    }

    @Test fun versionAndTimeSurviveStorage() {
        val s = task.copy(version = 5, updatedAt = 123)
        assertEquals(s, taskFromJson(JSONObject(s.toJson().toString())))
    }

    @Test fun tasksSavedBeforeVersionsStillLoad() {
        val old = JSONObject(task.copy(since = 777).toJson().toString()).apply { remove("version"); remove("updatedAt") }
        val loaded = taskFromJson(old)
        assertEquals(1, loaded.version)
        assertEquals(777L, loaded.updatedAt)
        assertNotEquals(0L, loaded.updatedAt)
    }
}
