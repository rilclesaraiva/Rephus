package com.rephus.app.data

import java.time.Instant
import java.time.ZoneId

/** Hours without repeated ringing, in minutes of the day. May cross midnight. */
data class Quiet(val from: Int, val to: Int) {
    operator fun contains(minute: Int) = if (from <= to) minute >= from && minute < to else minute >= from || minute < to
}

private const val USUAL_BED = 23 * 60
private const val USUAL_WAKE = 7 * 60

/** From one hour after bedtime until the usual wake-up time. */
fun quietHours(bedtime: Int?, wake: Int?): Quiet =
    Quiet(((bedtime ?: USUAL_BED) + 60) % 1440, wake ?: USUAL_WAKE)

/**
 * A repeat that would fall in the quiet hours waits until they end. A task whose own time is
 * inside them keeps insisting: the person chose that time.
 */
fun Task.quieted(quiet: Quiet, zone: ZoneId): Task {
    if (!pending || hour * 60 + minute in quiet) return this
    val next = Instant.ofEpochMilli(nextAt).atZone(zone)
    if (next.hour * 60 + next.minute !in quiet) return this
    var end = next.toLocalDate().atTime(quiet.to / 60, quiet.to % 60).atZone(zone)
    if (!end.isAfter(next)) end = end.plusDays(1)
    return copy(nextAt = end.toInstant().toEpochMilli())
}
