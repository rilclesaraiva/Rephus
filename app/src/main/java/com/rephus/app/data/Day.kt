package com.rephus.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private fun date(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

/** Waiting for an answer, or still going to ring today. */
fun Task.dueToday(now: Long, zone: ZoneId): Boolean =
    pending || nextAt > 0 && date(nextAt, zone) == date(now, zone)

/**
 * The day changed for outside reasons: [hours] later, or tomorrow when zero. Null when this
 * task is not affected. Bedtime stays where it is.
 */
fun Task.putOff(now: Long, hours: Int, zone: ZoneId): Task? {
    if (!dueToday(now, zone) || area == "sleep") return null
    val next = if (hours > 0) {
        maxOf(now, nextAt.takeUnless { pending } ?: now) + hours * 3_600_000L
    } else {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val endOfToday = today.plusDays(1).atStartOfDay(zone).minusNanos(1_000_000)
        nextOccurrence(endOfToday, hour, minute, days).toInstant().toEpochMilli()
    }
    return copy(nextAt = next, pending = false)
}
