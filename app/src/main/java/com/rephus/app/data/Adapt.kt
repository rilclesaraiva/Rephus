package com.rephus.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** Time the person said they are usually free, in minutes of the day, on some weekdays (1 = Monday). */
data class FreeWindow(val days: Set<Int>, val from: Int, val to: Int)

// First values, to be tuned with use.
private const val BAD_DAYS = 3
private const val ON_TIME = 30 * 60_000L

/**
 * One value per day on which this task rang, oldest first: was it started within half an hour
 * of the first alarm? A day that still has time to go well is left out.
 */
fun answeredDays(task: Task, events: List<Event>, now: Long): List<Boolean> {
    val mine = events.filter { it.taskId == task.id && it.at >= task.since }
    val starts = mine.filter { it.type == EventType.START }
    // Days that changed for outside reasons do not count against anything.
    val changed = events.filter { it.type == EventType.CHANGED }.map { it.local.toLocalDate() }.toSet()
    return mine.filter { it.type == EventType.RING && it.local.toLocalDate() !in changed }
        .groupBy { it.local.toLocalDate() }
        .toSortedMap()
        .values.mapNotNull { rings ->
            val first = rings.minOf { it.at }
            when {
                starts.any { it.at >= first && it.at - first <= ON_TIME } -> true
                now - first < ON_TIME -> null
                else -> false
            }
        }
}

/**
 * A new minute of the day for a flexible task that did not happen on its last three alarm days,
 * or null to leave it. Only free windows that cover all its days count; the hour in which the
 * person starts things most often wins, then the one that comes soonest after the current time.
 */
fun newTimeFor(
    task: Task, tasks: List<Task>, windows: List<FreeWindow>, events: List<Event>, now: Long, zone: ZoneId,
): Int? {
    // The "get ready" task has its own rule: it follows the departure, not free time.
    if (!task.flexible || task.days.isEmpty() || task.pending || task.area == "commute") return null
    val days = answeredDays(task, events, now)
    if (days.size < BAD_DAYS || days.takeLast(BAD_DAYS).any { it }) return null

    val current = task.hour * 60 + task.minute
    val taken = tasks.filter { it.id != task.id && it.days.any { day -> day in task.days } }
        .map { it.hour * 60 + it.minute }
    // Hours with more starts win; finishing well weighs as much as starting.
    val startsPerHour = events
        .filter { it.type == EventType.START || it.type == EventType.FINISH && it.value == "good" }
        .groupingBy { it.local.hour }.eachCount()
    return windows.filter { it.days.containsAll(task.days) }
        .flatMap { (it.from..it.to - 30 step 30).toList() }
        .filter { time ->
            abs(time - current) >= 60 &&
                (task.movedFrom < 0 || abs(time - task.movedFrom) >= 60) &&
                taken.none { abs(time - it) < 30 }
        }
        .minWithOrNull(
            compareByDescending<Int> { startsPerHour[it / 60] ?: 0 }.thenBy { (it - current + 1440) % 1440 },
        )
}

/**
 * A new, earlier minute for the "get ready" task when the last three departures were late,
 * or null. It moves by the average delay, in steps of 5, at most 30 minutes.
 */
fun leaveEarlier(task: Task, departureMinute: Int, events: List<Event>): Int? {
    if (!task.flexible || task.pending) return null
    val changed = events.filter { it.type == EventType.CHANGED }.map { it.local.toLocalDate() }.toSet()
    val late = events
        .filter { it.type == EventType.LEFT && it.at >= task.since }
        .groupBy { it.local.toLocalDate() }
        .filterKeys { it.dayOfWeek.value in task.days && it !in changed }
        .toSortedMap()
        .values.map { day -> day.minOf { it.local.hour * 60 + it.local.minute } - departureMinute }
        .takeLast(BAD_DAYS)
    // Hours late is another trip or a forgotten tap, not a habit to learn from.
    if (late.size < BAD_DAYS || late.any { it !in 6..180 }) return null
    val delay = minOf((late.sum() / late.size + 4) / 5 * 5, 30)
    return (task.hour * 60 + task.minute - delay).takeIf { it >= 0 }
}

/** The task at its new time. If it was already started today, it only rings again from tomorrow. */
fun Task.movedTo(minute: Int, events: List<Event>, now: Long, zone: ZoneId): Task {
    val today: LocalDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val doneToday = events.any { it.type == EventType.START && it.taskId == id && it.local.toLocalDate() == today }
    val after = if (doneToday) today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1 else now
    return copy(
        hour = minute / 60, minute = minute % 60,
        movedFrom = hour * 60 + this.minute, movedSeen = false, since = now,
    ).scheduled(after, zone)
}
