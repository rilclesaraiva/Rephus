package com.rephus.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZoneId

/** Tasks as JSON on the device. Every change also updates the alarm. Format version: 1. */
class TaskStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("tasks_v1", Context.MODE_PRIVATE)

    fun all(): List<Task> {
        val array = JSONArray(prefs.getString("tasks", "[]"))
        return List(array.length()) { read(array.getJSONObject(it)) }
    }

    fun find(id: Int) = all().firstOrNull { it.id == id }

    /** New or edited task: schedules it from now. */
    fun add(task: Task) {
        val id = if (task.id != 0) task.id else (all().maxOfOrNull { it.id } ?: 0) + 1
        Alarms.dismiss(context, id)
        put(task.copy(id = id).scheduled(System.currentTimeMillis(), ZoneId.systemDefault()))
    }

    fun delete(id: Int) {
        Alarms.cancel(context, id)
        write(all().filterNot { it.id == id })
    }

    fun ring(id: Int) {
        val task = find(id) ?: return
        val rung = task.rung(System.currentTimeMillis())
        put(rung)
        Alarms.show(context, rung)
    }

    fun start(id: Int) {
        val next = (find(id) ?: return).started(System.currentTimeMillis(), ZoneId.systemDefault())
        Alarms.dismiss(context, id)
        if (next == null) delete(id) else put(next)
    }

    fun postpone(id: Int, reason: String) {
        val task = find(id) ?: return
        Alarms.dismiss(context, id)
        put(task.postpone(System.currentTimeMillis(), reason))
    }

    /** After a reboot, app update or clock change. Overdue alarms fire right away. */
    fun rescheduleAll() = all().forEach { Alarms.schedule(context, it) }

    /** Calls [onChange] on every change; returns how to stop listening. */
    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun put(task: Task) {
        write(all().filterNot { it.id == task.id } + task)
        Alarms.schedule(context, task)
    }

    private fun write(tasks: List<Task>) {
        val array = JSONArray()
        tasks.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id).put("title", it.title).put("firstStep", it.firstStep).put("note", it.note)
                    .put("hour", it.hour).put("minute", it.minute).put("days", JSONArray(it.days.sorted()))
                    .put("nextAt", it.nextAt).put("pending", it.pending)
                    .put("postponed", it.postponed).put("lastReason", it.lastReason),
            )
        }
        prefs.edit().putString("tasks", array.toString()).apply()
    }

    private fun read(o: JSONObject): Task {
        val days = o.getJSONArray("days")
        return Task(
            o.getInt("id"), o.getString("title"), o.getString("firstStep"), o.getString("note"),
            o.getInt("hour"), o.getInt("minute"), List(days.length()) { days.getInt(it) }.toSet(),
            o.getLong("nextAt"), o.getBoolean("pending"), o.getInt("postponed"), o.getString("lastReason"),
        )
    }
}
