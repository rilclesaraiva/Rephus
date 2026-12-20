package com.rephus.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Late: it rang and is still waiting for an answer, or its deadline has passed. */
fun Task.isLate(today: LocalDate): Boolean = pending || (due > 0 && due < today.toEpochDay())

/** Whether the task is expected on [date]. Late tasks are shown apart, not on a day. */
fun Task.occursOn(date: LocalDate, today: LocalDate, zone: ZoneId): Boolean = when {
    isLate(today) -> false
    due > 0 && due == date.toEpochDay() -> true
    days.isNotEmpty() -> !date.isBefore(today) && date.dayOfWeek.value in days
    nextAt > 0 -> Instant.ofEpochMilli(nextAt).atZone(zone).toLocalDate() == date
    else -> false
}

/** The seven days (Monday to Sunday) of the week that holds [date]. */
fun weekOf(date: LocalDate): List<LocalDate> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return List(7) { monday.plusDays(it.toLong()) }
}

/** What was finished on [date], once per task, newest first. */
fun doneOn(events: List<Event>, date: LocalDate): List<Event> =
    events.filter { it.type == EventType.FINISH && it.local.toLocalDate() == date }
        .sortedByDescending { it.at }.distinctBy { it.taskId }
