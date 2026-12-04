package com.rephus.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Stored format. Fields added after 0.1.0 are optional so tasks saved before them still load. */
fun Task.toJson(): JSONObject = JSONObject()
    .put("id", id).put("title", title).put("firstStep", firstStep).put("note", note)
    .put("hour", hour).put("minute", minute).put("days", JSONArray(days.sorted()))
    .put("nextAt", nextAt).put("pending", pending)
    .put("postponed", postponed).put("lastReason", lastReason)
    .put("area", area).put("important", important).put("obstacle", obstacle).put("plan", plan)

fun taskFromJson(o: JSONObject): Task {
    val days = o.getJSONArray("days")
    return Task(
        o.getInt("id"), o.getString("title"), o.getString("firstStep"), o.getString("note"),
        o.getInt("hour"), o.getInt("minute"), List(days.length()) { days.getInt(it) }.toSet(),
        o.getLong("nextAt"), o.getBoolean("pending"), o.getInt("postponed"), o.getString("lastReason"),
        area = o.optString("area"), important = o.optBoolean("important"),
        obstacle = o.optString("obstacle"), plan = o.optString("plan"),
    )
}

/** What the Now screen shows: waiting tasks first (important before others), else the next one. */
fun currentTask(tasks: List<Task>): Task? =
    tasks.filter { it.pending }.minWithOrNull(compareBy({ !it.important }, { it.nextAt }))
        ?: tasks.minByOrNull { it.nextAt }
