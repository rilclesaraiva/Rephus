package com.rephus.app.data

import java.time.LocalDate

/** What happened to the things that were due on a day. NONE: nothing rang and nothing was started. */
enum class DayStatus { NONE, MISSED, SOME, ALL }

/** A task counts as due when it rang or was started; it counts as started when a START was logged. */
fun dayStatuses(events: List<Event>): Map<LocalDate, DayStatus> =
    events.filter { it.type == EventType.RING || it.type == EventType.START }
        .groupBy { it.local.toLocalDate() }
        .mapValues { (_, day) ->
            val started = day.filter { it.type == EventType.START }.map { it.taskId }.toSet()
            val rang = day.filter { it.type == EventType.RING }.map { it.taskId }.toSet()
            when {
                started.isEmpty() -> DayStatus.MISSED
                started.containsAll(rang) -> DayStatus.ALL
                else -> DayStatus.SOME
            }
        }

data class Streaks(val current: Int, val best: Int)

/**
 * Days in a row where everything due was started. A day with nothing due neither counts nor breaks
 * the run, and today does not break it before it is over.
 */
fun streaks(statuses: Map<LocalDate, DayStatus>, today: LocalDate): Streaks {
    val first = statuses.keys.minOrNull() ?: return Streaks(0, 0)
    var run = 0
    var best = 0
    var day = first
    var current = 0
    while (!day.isAfter(today)) {
        when (statuses[day] ?: DayStatus.NONE) {
            DayStatus.ALL -> { run++; best = maxOf(best, run) }
            DayStatus.NONE -> {}
            else -> if (day != today) run = 0
        }
        if (day == today) current = run
        day = day.plusDays(1)
    }
    return Streaks(current, best)
}

data class Totals(val perfectDays: Int, val starts: Int, val ratePercent: Int, val perDay: Double)

fun totals(events: List<Event>, statuses: Map<LocalDate, DayStatus>, today: LocalDate): Totals {
    val starts = events.count { it.type == EventType.START }
    val pairs = events.filter { it.type == EventType.RING || it.type == EventType.START }
        .map { it.local.toLocalDate() to it.taskId }.toSet()
    val started = events.filter { it.type == EventType.START }.map { it.local.toLocalDate() to it.taskId }.toSet()
    val first = statuses.keys.minOrNull()
    val days = if (first == null) 1 else (today.toEpochDay() - first.toEpochDay() + 1).toInt().coerceAtLeast(1)
    return Totals(
        statuses.values.count { it == DayStatus.ALL }, starts,
        if (pairs.isEmpty()) 0 else started.size * 100 / pairs.size,
        starts.toDouble() / days,
    )
}
