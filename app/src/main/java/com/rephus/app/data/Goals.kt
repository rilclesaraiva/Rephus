package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * A goal with a deadline, followed from the log with no check-ins: time spent or tasks finished, for
 * everything or one area, as a minimum to reach or a maximum not to pass.
 */
data class Goal(
    val id: Int,
    val name: String,
    val minutes: Boolean, // true: minutes spent; false: tasks finished
    val target: Int,
    val area: String, // "" = every area
    val max: Boolean,
    val deadline: Long, // epoch day
    val since: Long, // epoch day it started counting
)

private const val LONGEST_SESSION = 8 * 60 // a start that was never closed does not count as a whole night of work

/** Minutes between each finish and the start of the same task before it; area "" means all. */
fun minutesDone(events: List<Event>, area: String, from: LocalDate, to: LocalDate): Int {
    val lastStart = HashMap<Int, Long>()
    var total = 0L
    for (e in events.sortedBy { it.at }) {
        if (e.type == EventType.START) lastStart[e.taskId] = e.at
        if (e.type == EventType.FINISH) {
            val start = lastStart.remove(e.taskId) ?: continue
            val day = e.local.toLocalDate()
            if (day.isBefore(from) || day.isAfter(to) || (area.isNotEmpty() && e.area != area)) continue
            total += ((e.at - start) / 60_000L).coerceIn(0, LONGEST_SESSION.toLong())
        }
    }
    return total.toInt()
}

fun tasksFinished(events: List<Event>, area: String, from: LocalDate, to: LocalDate): Int =
    events.count {
        it.type == EventType.FINISH && !it.local.toLocalDate().let { d -> d.isBefore(from) || d.isAfter(to) } &&
            (area.isEmpty() || it.area == area)
    }

/** Progress counts until the deadline; an unreached minimum still counts until the end of today. */
fun Goal.progress(events: List<Event>, today: LocalDate): Int {
    val from = LocalDate.ofEpochDay(since)
    val to = minOf(today, LocalDate.ofEpochDay(deadline)).let { if (!max && today.toEpochDay() > deadline) today else it }
    return if (minutes) minutesDone(events, area, from, to) else tasksFinished(events, area, from, to)
}

fun Goal.reached(value: Int): Boolean = if (max) value <= target else value >= target
fun Goal.fraction(value: Int): Float = if (target <= 0) 0f else (value / target.toFloat()).coerceIn(0f, 1f)

/** Starts per hour of the day (24 numbers), to show when the person really begins things. */
fun startsByHour(events: List<Event>): List<Int> {
    val out = MutableList(24) { 0 }
    events.filter { it.type == EventType.START }.forEach { out[it.local.hour]++ }
    return out
}

/** Minutes per area from the log, biggest first; tasks with no area are grouped under "". */
fun minutesByArea(events: List<Event>, from: LocalDate, to: LocalDate): List<Pair<String, Int>> {
    val lastStart = HashMap<Int, Long>()
    val sums = HashMap<String, Long>()
    for (e in events.sortedBy { it.at }) {
        if (e.type == EventType.START) lastStart[e.taskId] = e.at
        if (e.type == EventType.FINISH) {
            val start = lastStart.remove(e.taskId) ?: continue
            val day = e.local.toLocalDate()
            if (day.isBefore(from) || day.isAfter(to)) continue
            sums[e.area] = (sums[e.area] ?: 0L) + ((e.at - start) / 60_000L).coerceIn(0, LONGEST_SESSION.toLong())
        }
    }
    return sums.map { it.key to it.value.toInt() }.filter { it.second > 0 }.sortedByDescending { it.second }
}

class GoalStore(context: Context) {
    private val prefs = context.getSharedPreferences("goals_v1", Context.MODE_PRIVATE)

    fun all(): List<Goal> = prefs.readList("goals") { a, i ->
        a.getJSONObject(i).let {
            Goal(
                it.getInt("id"), it.getString("name"), it.getBoolean("minutes"), it.getInt("target"), it.optString("area"),
                it.optBoolean("max"), it.getLong("deadline"), it.getLong("since"),
            )
        }
    }

    fun add(goal: Goal) = write(all() + goal.copy(id = (all().maxOfOrNull { it.id } ?: 0) + 1))

    fun remove(id: Int) = write(all().filterNot { it.id == id })

    private fun write(list: List<Goal>) {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject().put("id", it.id).put("name", it.name).put("minutes", it.minutes).put("target", it.target)
                    .put("area", it.area).put("max", it.max).put("deadline", it.deadline).put("since", it.since),
            )
        }
        prefs.edit().putString("goals", array.toString()).apply()
    }
}
