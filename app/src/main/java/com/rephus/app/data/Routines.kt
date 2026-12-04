package com.rephus.app.data

import android.content.Context
import java.time.ZonedDateTime

private const val WAKE = "wake"
private const val LEAVE = "leave"
private const val SLEEP = "sleep"

/** The three anchors of the day. Each one is an ordinary task marked by its area. */
class Routines(context: Context) {
    private val prefs = context.getSharedPreferences("routines", Context.MODE_PRIVATE)
    private val tasks = TaskStore(context)

    val wakeStep: String get() = prefs.getString("wakeStep", "") ?: ""
    val bedtimeStep: String get() = tasks.all().firstOrNull { it.area == SLEEP }?.firstStep ?: ""

    fun saveWakeStep(step: String) = prefs.edit().putString("wakeStep", step).apply()

    /** "I woke up": the one thing to do first is waiting right away. */
    fun wokeUp(title: String) {
        if (wakeStep.isBlank()) return
        val now = ZonedDateTime.now()
        val id = save(Task(0, title, wakeStep, "", now.hour, now.minute, emptySet(), important = true, area = WAKE))
        tasks.ring(id)
    }

    /** Today's departure; rings at once when it is already time to get ready. */
    fun leaveAt(title: String, step: String, hour: Int, minute: Int, prepMinutes: Int) {
        val now = ZonedDateTime.now()
        val ready = getReadyAt(now, hour, minute, prepMinutes)
        val id = save(Task(0, title, step, "", ready.hour, ready.minute, emptySet(), important = true, area = LEAVE))
        if (!ready.isAfter(now)) tasks.ring(id)
    }

    fun bedtime(title: String, step: String, hour: Int, minute: Int) {
        save(Task(0, title, step, "", hour, minute, (1..7).toSet(), area = SLEEP))
    }

    /** One task per anchor: saving again replaces it. */
    private fun save(task: Task): Int =
        tasks.add(task.copy(id = tasks.all().firstOrNull { it.area == task.area }?.id ?: 0))
}
