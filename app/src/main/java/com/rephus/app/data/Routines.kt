package com.rephus.app.data

import android.content.Context
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val WAKE = "wake"
private const val LEAVE = "leave"
private const val SLEEP = "sleep"
private const val COMMUTE = "commute"

/** When the person leaves home for [task], given the departure minute of the day. */
fun departureAt(task: Task, departureMinute: Int, zone: ZoneId): LocalDateTime {
    val ready = Instant.ofEpochMilli(if (task.early > 0) task.early else task.nextAt).atZone(zone).toLocalDateTime()
    val same = ready.toLocalDate().atTime(departureMinute / 60, departureMinute % 60)
    return if (same.isBefore(ready)) same.plusDays(1) else same
}

/** The three anchors of the day. Each one is an ordinary task marked by its area. */
class Routines(context: Context) {
    private val prefs = context.getSharedPreferences("routines", Context.MODE_PRIVATE)
    private val tasks = TaskStore(context)

    val wakeStep: String get() = prefs.getString("wakeStep", "") ?: ""
    val bedtimeStep: String get() = tasks.all().firstOrNull { it.area == SLEEP }?.firstStep ?: ""

    val commuteStep: String get() = tasks.all().firstOrNull { it.area == COMMUTE }?.firstStep ?: ""

    /** Departure minute of the day for a "get ready" task, or null for other tasks. */
    fun departureMinute(task: Task): Int? =
        prefs.getInt("departure_${task.area}", -1).takeIf { it >= 0 && (task.area == LEAVE || task.area == COMMUTE) }

    private fun saveDeparture(area: String, minute: Int) = prefs.edit().putInt("departure_$area", minute).apply()

    /**
     * The usual departure on [days]; rings [prepMinutes] before. Nothing is saved when that
     * would fall on the day before.
     */
    fun commute(title: String, step: String, hour: Int, minute: Int, prepMinutes: Int, days: Set<Int>) {
        val ready = hour * 60 + minute - prepMinutes
        if (ready < 0) return
        saveDeparture(COMMUTE, hour * 60 + minute)
        save(Task(0, title, step, "", ready / 60, ready % 60, days, important = true, area = COMMUTE, flexible = true))
    }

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
        saveDeparture(LEAVE, hour * 60 + minute)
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
