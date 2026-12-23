package com.rephus.app.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Stored format. Fields added after 0.1.0 are optional so tasks saved before them still load. */
fun Task.toJson(): JSONObject = JSONObject()
    .put("id", id).put("title", title).put("firstStep", firstStep).put("note", note)
    .put("hour", hour).put("minute", minute).put("days", JSONArray(days.sorted()))
    .put("nextAt", nextAt).put("pending", pending)
    .put("postponed", postponed).put("lastReason", lastReason)
    .put("area", area).put("important", important).put("obstacle", obstacle).put("plan", plan).put("startedAt", startedAt)
    .put("flexible", flexible).put("movedFrom", movedFrom).put("movedSeen", movedSeen).put("since", since).put("every", every).put("due", due).put("voice", voice).put("early", early).put("icon", icon).put("color", color).put("version", version).put("updatedAt", updatedAt).put("durationMin", durationMin).put("untimed", untimed)

fun taskFromJson(o: JSONObject): Task {
    val days = o.getJSONArray("days")
    return Task(
        o.getInt("id"), o.getString("title"), o.getString("firstStep"), o.getString("note"),
        o.getInt("hour"), o.getInt("minute"), List(days.length()) { days.getInt(it) }.toSet(),
        o.getLong("nextAt"), o.getBoolean("pending"), o.getInt("postponed"), o.getString("lastReason"),
        area = o.optString("area"), important = o.optBoolean("important"),
        obstacle = o.optString("obstacle"), plan = o.optString("plan"), startedAt = o.optLong("startedAt"),
        flexible = o.optBoolean("flexible"), movedFrom = o.optInt("movedFrom", -1),
        movedSeen = o.optBoolean("movedSeen"), since = o.optLong("since"), every = o.optInt("every"), due = o.optLong("due"), voice = o.optString("voice"), early = o.optLong("early"), icon = o.optString("icon"), color = o.optString("color"),
        version = o.optInt("version", 1), updatedAt = o.optLong("updatedAt", o.optLong("since")),
        durationMin = o.optInt("durationMin"), untimed = o.optBoolean("untimed"),
    )
}

/** What the Now screen shows: waiting first (important before others), then in progress, then the next one. */
fun currentTask(tasks: List<Task>): Task? =
    tasks.filter { it.pending }.minWithOrNull(compareBy({ !it.important }, { it.nextAt }))
        ?: tasks.filter { it.startedAt != 0L }.maxByOrNull { it.startedAt }
        ?: tasks.filter { it.nextAt > 0 }.minByOrNull { it.nextAt }

/** Null when the stored text is damaged. */
fun <T> parseList(raw: String, item: (JSONArray, Int) -> T): List<T>? = try {
    val array = JSONArray(raw)
    List(array.length()) { item(array, it) }
} catch (_: JSONException) {
    null
}
