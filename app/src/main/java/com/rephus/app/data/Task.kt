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
    val every: Int = 0, // repeat this many days after it was last started; only without weekdays
    val due: Long = 0, // deadline as an epoch day; insists daily until the whole thing is done
    val voice: String = "", // file name of the person's recorded note
    val early: Long = 0, // the usual moment, when this occurrence was brought forward
    val icon: String = "", // look only: a TaskIcon name in lower case, empty for none
    val color: String = "", // look only: a TaskColor name in lower case, empty for the default
    val version: Int = 1, // goes up by one on every stored change; a mirror or a proposal names the one it saw
    val updatedAt: Long = 0, // moment of the last stored change
    val durationMin: Int = 0, // how long it takes; 0 = not said (the timeline shows DEFAULT_MINUTES)
    val untimed: Boolean = false, // no time of day yet: never rings, waits in the "no time" box
)

const val DEFAULT_MINUTES = 30

/** The duration to draw: what was said, or the default. */
fun Task.minutes(): Int = if (durationMin > 0) durationMin else DEFAULT_MINUTES

/** Same task apart from the change counter and its moment. */
private fun Task.sameContent(other: Task) =
    copy(version = 0, updatedAt = 0) == other.copy(version = 0, updatedAt = 0)

/** What gets stored: a real change raises [Task.version] and moves [Task.updatedAt]; a no-op keeps both. */
fun Task.stamped(old: Task?, now: Long): Task = when {
    old == null -> copy(version = 1, updatedAt = now)
    sameContent(old) -> copy(version = old.version, updatedAt = old.updatedAt)
    else -> copy(version = old.version + 1, updatedAt = now)
}

/** Ids are never reused, so a mirror cannot mistake a new task for a deleted one. [counter] is the next id stored. */
fun nextTaskId(existing: List<Task>, counter: Int): Int = maxOf(counter, (existing.maxOfOrNull { it.id } ?: 0) + 1)

const val POSTPONE_MINUTES = 15L
private const val MINUTE = 60_000L

/** First moment strictly after [after] that matches the time and one of the days. */
fun nextOccurrence(after: ZonedDateTime, hour: Int, minute: Int, days: Set<Int>): ZonedDateTime =
    (0L..7L).asSequence()
        .map { after.toLocalDate().plusDays(it).atTime(hour, minute).atZone(after.zone) }
        .first { it.isAfter(after) && (days.isEmpty() || it.dayOfWeek.value in days) }

fun Task.scheduled(now: Long, zone: ZoneId): Task = if (untimed) copy(nextAt = 0, pending = false, postponed = 0, early = 0) else copy(
    nextAt = nextOccurrence(Instant.ofEpochMilli(now).atZone(zone), hour, minute, days).toInstant().toEpochMilli(),
    pending = false,
    postponed = 0,
    early = 0,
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
    every > 0 || due > 0 ->
        copy(startedAt = now, pending = false, postponed = 0, nextAt = daysLater(maxOf(every, 1), now, zone))
    days.isEmpty() -> copy(startedAt = now, pending = false, postponed = 0, nextAt = 0)
    else -> scheduled(maxOf(early, if (pending) now else maxOf(now, nextAt)), zone).copy(startedAt = now)
}

/** Done: null when a one-off task is over. */
fun Task.finish(): Task? = if (days.isEmpty() && every == 0 && due == 0L) null else copy(startedAt = 0)

/** The usual time, [count] days after the day of [now]. */
private fun Task.daysLater(count: Int, now: Long, zone: ZoneId): Long =
    Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(count.toLong())
        .atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

/** Editing an interval task keeps the day it was waiting for, unless its time or interval changed. */
fun Task.keepingDayOf(old: Task?, now: Long): Task =
    if (old != null && every > 0 && every == old.every && hour == old.hour && minute == old.minute &&
        !old.pending && old.nextAt > now
    ) copy(nextAt = old.nextAt) else this

/** Brings this occurrence forward, never into the past; the usual time is remembered. */
fun Task.advanced(now: Long, minutes: Int): Task =
    copy(nextAt = maxOf(now + MINUTE, nextAt - minutes * MINUTE), early = nextAt)

fun Task.postpone(now: Long, reason: String): Task = copy(
    pending = false,
    postponed = postponed + 1,
    lastReason = reason,
    nextAt = now + POSTPONE_MINUTES * MINUTE,
)
