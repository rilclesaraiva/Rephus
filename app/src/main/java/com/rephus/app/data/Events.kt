package com.rephus.app.data

import org.json.JSONException
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class EventType { RING, START, FINISH, POSTPONE, OPEN, MOOD, WOKE, LEFT, MOVE, WATER, CHANGED, MEAL, SPEND, ARRIVED }

/** [offset] keeps the local time of the moment, even if the phone later changes time zone. */
data class Event(
    val at: Long,
    val offset: Int,
    val type: EventType,
    val taskId: Int = 0,
    val title: String = "",
    val area: String = "",
    val value: String = "",
) {
    val local get() = Instant.ofEpochMilli(at).atOffset(ZoneOffset.ofTotalSeconds(offset)).toLocalDateTime()

    fun toLine(): String = JSONObject()
        .put("at", at).put("offset", offset).put("type", type.name).put("taskId", taskId)
        .put("title", title).put("area", area).put("value", value).toString()
}

/** Null for a line that cannot be read; it stays in the file. */
fun eventFromLine(line: String): Event? = try {
    val o = JSONObject(line)
    EventType.entries.firstOrNull { it.name == o.getString("type") }?.let { type ->
        Event(
            o.getLong("at"), o.getInt("offset"), type, o.optInt("taskId"),
            o.optString("title"), o.optString("area"), o.optString("value"),
        )
    }
} catch (_: JSONException) {
    null
}

fun startsPerDay(events: List<Event>): Map<LocalDate, Int> =
    events.filter { it.type == EventType.START }.groupingBy { it.local.toLocalDate() }.eachCount()

/** Average of the 7 days ending on each day, so one bad day does not look like a collapse. */
fun weeklyAverage(perDay: Map<LocalDate, Int>, today: LocalDate, days: Int): List<Float> =
    (days - 1 downTo 0).map { back ->
        val end = today.minusDays(back.toLong())
        (0L..6L).sumOf { perDay[end.minusDays(it)] ?: 0 } / 7f
    }

/** Average clock time, in minutes after midnight, of the first event of that type each day. */
fun averageMinute(events: List<Event>, type: EventType, since: LocalDate): Int? {
    val firsts = events.filter { it.type == type && !it.local.toLocalDate().isBefore(since) }
        .groupBy { it.local.toLocalDate() }
        .map { (_, day) -> day.minOf { it.local.hour * 60 + it.local.minute } }
    return if (firsts.isEmpty()) null else firsts.sum() / firsts.size
}
