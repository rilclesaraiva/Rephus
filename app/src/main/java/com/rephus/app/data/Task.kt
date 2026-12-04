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
fun Task.rung(now: Long): Task = copy(pending = true, nextAt = now + (if (postponed >= 2) 2 else 5) * MINUTE)

/** Returns the next repetition, or null when a one-off task is over. */
fun Task.started(now: Long, zone: ZoneId): Task? =
    if (days.isEmpty()) null else scheduled(if (pending) now else maxOf(now, nextAt), zone)

fun Task.postpone(now: Long, reason: String): Task = copy(
    pending = false,
    postponed = postponed + 1,
    lastReason = reason,
    nextAt = now + POSTPONE_MINUTES * MINUTE,
)
