package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** The fields a Claude change can touch (contract 13.5), as they were or became. */
data class Fields(val hour: Int, val minute: Int, val due: Long, val firstStep: String)

fun Task.fields() = Fields(hour, minute, due, firstStep)

/** One applied change: what it was, what it became, and where it stands now. [status]: applied, undone. */
data class Applied(
    val id: String, val batch: Long, val at: Long, val reason: String, val taskId: Int, val title: String,
    val before: Fields, val after: Fields, val status: String = "applied", val kept: String = "",
)

/**
 * Undo field by field (13.12.1): a field goes back to [Applied.before] only if it still equals [Applied.after];
 * if the person changed it since, the current value stays. Returns the task and the names of the fields that stayed.
 */
fun undo(task: Task, a: Applied): Pair<Task, List<String>> {
    var t = task
    val kept = ArrayList<String>()
    fun field(name: String, now: Any, after: Any, restore: (Task) -> Task) {
        if (after == a.before.let { _ -> after } && now == after) t = restore(t)
        else if (now != after) kept += name
    }
    // The pair hour:minute travels together.
    val timeChanged = a.before.hour != a.after.hour || a.before.minute != a.after.minute
    if (timeChanged) {
        if (task.hour == a.after.hour && task.minute == a.after.minute) t = t.copy(hour = a.before.hour, minute = a.before.minute) else kept += "time"
    }
    if (a.before.due != a.after.due) field("due", task.due, a.after.due) { it.copy(due = a.before.due) }
    if (a.before.firstStep != a.after.firstStep) field("step", task.firstStep, a.after.firstStep) { it.copy(firstStep = a.before.firstStep) }
    return t to kept
}

class ClaudeLog(context: Context) {
    private val prefs = context.getSharedPreferences("claude_log", Context.MODE_PRIVATE)

    fun all(): List<Applied> = prefs.readList("entries") { a, i ->
        a.getJSONObject(i).let {
            fun fields(o: JSONObject) = Fields(o.getInt("hour"), o.getInt("minute"), o.getLong("due"), o.optString("step"))
            Applied(
                it.getString("id"), it.getLong("batch"), it.getLong("at"), it.optString("reason"), it.getInt("task"), it.optString("title"),
                fields(it.getJSONObject("before")), fields(it.getJSONObject("after")), it.optString("status", "applied"), it.optString("kept"),
            )
        }
    }

    fun add(entry: Applied) = write((all() + entry).takeLast(200))

    fun mark(id: String, status: String, kept: String) = write(all().map { if (it.id == id) it.copy(status = status, kept = kept) else it })

    private fun write(list: List<Applied>) {
        fun fields(f: Fields) = JSONObject().put("hour", f.hour).put("minute", f.minute).put("due", f.due).put("step", f.firstStep)
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject().put("id", it.id).put("batch", it.batch).put("at", it.at).put("reason", it.reason).put("task", it.taskId)
                    .put("title", it.title).put("before", fields(it.before)).put("after", fields(it.after))
                    .put("status", it.status).put("kept", it.kept),
            )
        }
        prefs.edit().putString("entries", array.toString()).apply()
    }
}

/** Applies what Claude asked to be applied directly, if the person allowed it, and records before and after. */
object ClaudeAct {
    fun run(context: Context) {
        val link = ClaudeLink(context)
        if (!link.act || !link.propose) return
        val store = TaskStore(context)
        val log = ClaudeLog(context)
        val batch = System.currentTimeMillis()
        val autonomy = Autonomy(context)
        for (p in link.queue().filter { it.auto && autonomy.released(it.kind) }) {
            val change = changeFor(p, store.all()) as? ProposalChange.Edit ?: continue
            val before = store.find(change.id) ?: continue
            if (!store.change(change.id, change.edit)) continue
            val after = store.find(change.id) ?: continue
            log.add(Applied(p.id, batch, batch, p.reason, before.id, before.title, before.fields(), after.fields()))
            link.settle(p.id, "approved", "applied")
        }
    }
}
