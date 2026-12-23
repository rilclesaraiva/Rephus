package com.rephus.app.data

import org.json.JSONArray
import org.json.JSONObject

/** One change Claude proposed (contract 13.4, 13.5): create a task, move its time or deadline, or set its first step. */
data class Proposal(
    val id: String,
    val kind: String, // "create", "move" or "step"
    val taskId: Int,
    val baseVersion: Int,
    val title: String = "",
    val firstStep: String = "",
    val hour: Int? = null,
    val minute: Int? = null,
    val days: Set<Int> = emptySet(),
    val area: String = "",
    val due: Long? = null,
    val reason: String = "",
    val auto: Boolean = false, // Claude asked for it to be applied without waiting (only if the person allowed it)
)

/** The queue the server sent. Anything malformed is skipped; nothing here is trusted beyond its limits. */
fun parseQueue(raw: String?): List<Proposal> {
    val array = runCatching { JSONArray(raw ?: "[]") }.getOrNull() ?: return emptyList()
    val out = ArrayList<Proposal>()
    for (i in 0 until minOf(array.length(), 50)) {
        val o = array.optJSONObject(i) ?: continue
        val id = o.optString("id")
        val kind = o.optString("kind")
        val p = o.optJSONObject("payload") ?: JSONObject()
        if (!id.matches(Regex("[A-Za-z0-9_-]{1,40}")) || kind !in listOf("create", "move", "step")) continue
        val hour = if (p.has("hour")) p.optInt("hour", -1).takeIf { it in 0..23 } else null
        val minute = if (p.has("minute")) p.optInt("minute", -1).takeIf { it in 0..59 } else null
        if (kind == "create" && hour == null) continue
        if (kind == "move" && hour == null && !p.has("due")) continue
        if (kind == "step" && p.optString("firstStep").isBlank()) continue
        val days = p.optJSONArray("days")?.let { a -> (0 until a.length()).map { a.optInt(it) }.filter { it in 1..7 }.toSet() } ?: emptySet()
        out += Proposal(
            id = id, kind = kind, taskId = o.optInt("taskId"), baseVersion = o.optInt("baseVersion"),
            title = p.optString("title").take(200), firstStep = p.optString("firstStep").take(200),
            hour = hour, minute = if (hour != null) (minute ?: 0) else null, days = days,
            area = p.optString("area").take(30), due = if (p.has("due")) p.optLong("due").takeIf { it > 0 } else null,
            reason = o.optString("reason").take(300), auto = kind != "create" && p.optBoolean("auto"),
        )
    }
    return out
}

sealed interface ProposalChange {
    data class NewTask(val task: Task) : ProposalChange
    data class Edit(val id: Int, val edit: (Task) -> Task) : ProposalChange
    /** The task changed on the phone after the proposal (or is gone): it is not applied. */
    data object Stale : ProposalChange
}

/** What approving [p] does, given the tasks as they are now. A proposal names the version it saw (13.11). */
fun changeFor(p: Proposal, tasks: List<Task>): ProposalChange = when (p.kind) {
    "create" -> ProposalChange.NewTask(
        Task(0, p.title, p.firstStep, "", p.hour ?: 9, p.minute ?: 0, p.days, area = p.area, due = p.due ?: 0),
    )
    else -> {
        val task = tasks.firstOrNull { it.id == p.taskId }
        if (task == null || task.version != p.baseVersion) ProposalChange.Stale
        else if (p.kind == "step") ProposalChange.Edit(task.id) { it.copy(firstStep = p.firstStep) }
        else ProposalChange.Edit(task.id) {
            it.copy(hour = p.hour ?: it.hour, minute = p.minute ?: it.minute, due = p.due ?: it.due, untimed = if (p.hour != null) false else it.untimed)
        }
    }
}
