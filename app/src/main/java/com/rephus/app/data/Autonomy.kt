package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/*
 * Earned autonomy (contract 13.12.3). The idea of learning from the person's own decisions, on the phone and without
 * any model, is inspired by Flow (GPL-3.0); only the idea is reimplemented here, no code was copied.
 */

const val DAY_MS = 24L * 60 * 60 * 1000
const val WINDOW_DAYS = 60
const val MIN_DECISIONS = 10
const val MIN_APPROVAL = 0.9
const val UNDO_DAYS = 14
const val UNDOS_TO_SUSPEND = 2

/** The change types that can ever be released. "create" is always proposed (contract 13.5). */
val RELEASABLE = listOf("move", "step")

/** What the person decided about one proposal: status is "approved" or "rejected". */
data class Decision(val kind: String, val status: String, val at: Long)

/** Counts of the decisions of [kind] taken after [since], inside the last 60 days. */
data class Tally(val approved: Int, val rejected: Int) {
    val total get() = approved + rejected
    val rate get() = if (total == 0) 0.0 else approved.toDouble() / total
}

fun tally(decisions: List<Decision>, kind: String, since: Long, now: Long): Tally {
    val from = maxOf(since, now - WINDOW_DAYS * DAY_MS)
    val inside = decisions.filter { it.kind == kind && it.at >= from && it.at <= now }
    return Tally(inside.count { it.status == "approved" }, inside.count { it.status == "rejected" })
}

/** Whether the app may offer to release [kind]: releasable, enough decisions and enough approvals. */
fun eligible(tally: Tally, kind: String): Boolean =
    kind in RELEASABLE && tally.total >= MIN_DECISIONS && tally.rate >= MIN_APPROVAL

/** Two undos inside 14 days suspend a released type. */
fun shouldSuspend(undos: List<Long>, now: Long): Boolean =
    undos.count { it <= now && now - it <= UNDO_DAYS * DAY_MS } >= UNDOS_TO_SUSPEND

/** Which kind of change an applied entry was. */
fun Applied.kind(): String = if (before.firstStep != after.firstStep) "step" else "move"

/** The person's decisions, the released types and the undos of released types. Only on this phone. */
class Autonomy(context: Context) {
    private val prefs = context.getSharedPreferences("autonomy", Context.MODE_PRIVATE)

    fun decisions(): List<Decision> = prefs.readList("decisions") { a, i ->
        a.getJSONObject(i).let { Decision(it.getString("kind"), it.getString("status"), it.getLong("at")) }
    }

    /** Remembers an approval or a refusal; anything else (stale) says nothing about the person's trust. */
    fun record(kind: String, status: String, now: Long = System.currentTimeMillis()) {
        if (kind !in RELEASABLE || status != "approved" && status != "rejected") return
        val array = JSONArray()
        (decisions() + Decision(kind, status, now)).takeLast(300).forEach {
            array.put(JSONObject().put("kind", it.kind).put("status", it.status).put("at", it.at))
        }
        prefs.edit().putString("decisions", array.toString()).apply()
    }

    fun released(kind: String): Boolean = prefs.getBoolean("released_$kind", false)

    /** When counting for [kind] starts: the moment it was last suspended, so it restarts from zero. */
    fun since(kind: String): Long = prefs.getLong("since_$kind", 0L)

    fun suspendedAt(kind: String): Long = prefs.getLong("suspended_$kind", 0L)

    fun tally(kind: String, now: Long = System.currentTimeMillis()): Tally = tally(decisions(), kind, since(kind), now)

    fun offer(kind: String, now: Long = System.currentTimeMillis()): Boolean = !released(kind) && eligible(tally(kind, now), kind)

    fun release(kind: String) {
        if (kind in RELEASABLE) prefs.edit().putBoolean("released_$kind", true).putLong("suspended_$kind", 0L).putString("undos_$kind", "[]").apply()
    }

    /** The person takes it back to propose mode; counting restarts. */
    fun revoke(kind: String, now: Long = System.currentTimeMillis()) {
        prefs.edit().putBoolean("released_$kind", false).putLong("since_$kind", now).putString("undos_$kind", "[]").apply()
    }

    /** An undo of something Claude applied: two inside 14 days on a released type suspend it. Returns true when it suspended. */
    fun undone(kind: String, now: Long = System.currentTimeMillis()): Boolean {
        if (!released(kind)) return false
        val undos = (runCatching { JSONArray(prefs.getString("undos_$kind", "[]")) }.getOrNull() ?: JSONArray())
            .let { a -> (0 until a.length()).map { a.getLong(it) } } + now
        if (shouldSuspend(undos, now)) {
            revoke(kind, now)
            prefs.edit().putLong("suspended_$kind", now).apply()
            return true
        }
        prefs.edit().putString("undos_$kind", JSONArray(undos).toString()).apply()
        return false
    }
}
