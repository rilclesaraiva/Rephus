package com.rephus.app.data

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** [days] uses ISO numbers (1 = Monday); empty means the task happens once. */
data class Task(
    val id: Int,
    val title: String,
    val firstStep: String,
    val note: String,
    val hour: Int,
    val minute: Int,
    val days: Set<Int>,
    val nextAt: Long = 0,
    val pending: Boolean = false,
    val postponed: Int = 0,
    val lastReason: String = "",
    val area: String = "",
    val important: Boolean = false,
    val obstacle: String = "",
    val plan: String = "",
    val startedAt: Long = 0, // not zero while the task is being done
    val flexible: Boolean = false, // the app may change the time
    val movedFrom: Int = -1, // minute of the day before the app moved it; -1 if it never did
    val movedSeen: Boolean = false,
    val since: Long = 0, // history before this moment is about another time or task
)

const val POSTPONE_MINUTES = 15L
private const val MINUTE = 60_000L

/** First moment strictly after [after] that matches the time and one of the days. */
fun nextOccurrence(after: ZonedDateTime, hour: Int, minute: Int, days: Set<Int>): ZonedDateTime =
    (0L..7L).asSequence()
        .map { after.toLocalDate().plusDays(it).atTime(hour, minute).atZone(after.zone) }
        .first { it.isAfter(after) && (days.isEmpty() || it.dayOfWeek.value in days) }

fun Task.scheduled(now: Long, zone: ZoneId): Task = copy(
    nextAt = nextOccurrence(Instant.ofEpochMilli(now).atZone(zone), hour, minute, days).toInstant().toEpochMilli(),
    pending = false,
    postponed = 0,
)

/** The alarm fired: wait for an answer and ring again soon. Firmer after two postponements. */
fun Task.rung(now: Long): Task =
    copy(pending = true, startedAt = 0, nextAt = now + (if (postponed >= 2) 2 else 5) * MINUTE)

/**
 * The person started. Calling it again changes nothing, so a double tap is harmless.
 * A one-off task stops ringing (nextAt = 0); a repeating one is already set for next time.
 */
fun Task.begin(now: Long, zone: ZoneId): Task = when {
    startedAt != 0L -> this
    days.isEmpty() -> copy(startedAt = now, pending = false, postponed = 0, nextAt = 0)
    else -> scheduled(if (pending) now else maxOf(now, nextAt), zone).copy(startedAt = now)
}

/** Done: null when a one-off task is over. */
fun Task.finish(): Task? = if (days.isEmpty()) null else copy(startedAt = 0)

fun Task.postpone(now: Long, reason: String): Task = copy(
    pending = false,
    postponed = postponed + 1,
    lastReason = reason,
    nextAt = now + POSTPONE_MINUTES * MINUTE,
)
