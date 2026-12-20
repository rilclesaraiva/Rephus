package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskLookTest {
    private val task = Task(1, "t", "s", "", 9, 0, emptySet(), icon = "moon", color = "purple")

    @Test fun iconAndColorSurviveStorage() =
        assertEquals(task, taskFromJson(JSONObject(task.toJson().toString())))

    @Test fun tasksSavedBeforeTheLookStillLoad() {
        val old = JSONObject(task.toJson().toString()).apply { remove("icon"); remove("color") }
        val loaded = taskFromJson(old)
        assertEquals("", loaded.icon)
        assertEquals("", loaded.color)
    }
}
