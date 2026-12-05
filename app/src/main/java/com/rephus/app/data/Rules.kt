package com.rephus.app.data

import java.time.ZonedDateTime

private const val IGNORED_RINGS = 6 // about half an hour of unanswered alarms
private const val AWAY = 2 * 24 * 60 * 60_000L

/**
 * Restart mode: alarms are piling up unanswered, or nothing was started for two days
 * although alarms rang. Any start, finish or postponement ends it.
 */
fun needsRestart(events: List<Event>, now: Long): Boolean {
    val last = events.indexOfLast {
        it.type == EventType.START || it.type == EventType.FINISH || it.type == EventType.POSTPONE || it.type == EventType.CHANGED
    }
    val unanswered = events.drop(last + 1).filter { it.type == EventType.RING }
    return unanswered.size >= IGNORED_RINGS ||
        unanswered.isNotEmpty() && now - unanswered.first().at >= AWAY
}

/** When to start getting ready for a departure at [hour]:[minute], today if still ahead. */
fun getReadyAt(now: ZonedDateTime, hour: Int, minute: Int, prepMinutes: Int): ZonedDateTime =
    nextOccurrence(now, hour, minute, emptySet()).minusMinutes(prepMinutes.toLong())
