package com.rephus.app.data

import java.time.LocalDate
import java.time.ZoneId

private const val STOPPED_IN_A_ROW = 3
private const val EXTRA_TASKS = 3

/** The first task whose last three finishes were "stopped halfway": its first step may be too big. */
fun tooBig(tasks: List<Task>, events: List<Event>): Task? = tasks.firstOrNull { task ->
    val last = events.filter { it.type == EventType.FINISH && it.taskId == task.id && it.at >= task.since }
        .takeLast(STOPPED_IN_A_ROW)
    last.size == STOPPED_IN_A_ROW && last.all { it.value == "stopped" }
}

/**
 * (tasks due today, what the person usually starts) when today asks for much more than usual.
 * Needs at least three days with starts in the last two weeks.
 */
fun heavyDay(tasks: List<Task>, events: List<Event>, now: Long, today: LocalDate, zone: ZoneId): Pair<Int, Int>? {
    val perDay = startsPerDay(events).filterKeys { it.isBefore(today) && !it.isBefore(today.minusDays(14)) }
    if (perDay.size < 3) return null
    val usual = (perDay.values.sum() + perDay.size / 2) / perDay.size
    val due = tasks.filter { it.dueToday(now, zone) }
    return if (due.size >= usual + EXTRA_TASKS && due.any { !it.important }) due.size to usual else null
}
