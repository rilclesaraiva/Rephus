package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Something the person wants to stay away from. Days are epoch days. */
data class Habit(val name: String, val since: Long, val slips: Set<Long> = emptySet())

/** Every clean day counts, so one slip does not erase what was done. */
fun Habit.cleanDays(today: Long): Long = today - since + 1 - slips.count { it in since..today }

/** Clean days since the last slip. */
fun Habit.streak(today: Long): Long = today - (slips.filter { it <= today }.maxOrNull() ?: (since - 1))

fun Habit.toJson(): JSONObject =
    JSONObject().put("name", name).put("since", since).put("slips", JSONArray(slips.sorted()))

fun habitFromJson(o: JSONObject): Habit {
    val slips = o.getJSONArray("slips")
    return Habit(o.getString("name"), o.getLong("since"), List(slips.length()) { slips.getLong(it) }.toSet())
}

/** Format version: 1. */
class HabitStore(context: Context) {
    private val prefs = context.getSharedPreferences("habits_v1", Context.MODE_PRIVATE)

    fun all(): List<Habit> = prefs.readList("habits") { array, i -> habitFromJson(array.getJSONObject(i)) }

    fun add(name: String) {
        if (all().none { it.name == name }) write(all() + Habit(name, LocalDate.now().toEpochDay()))
    }

    /** Marks or unmarks a slip today. */
    fun toggleSlip(name: String) {
        val today = LocalDate.now().toEpochDay()
        write(all().map { if (it.name != name) it else it.copy(slips = if (today in it.slips) it.slips - today else it.slips + today) })
    }

    fun remove(name: String) = write(all().filterNot { it.name == name })

    private fun write(habits: List<Habit>) {
        val array = JSONArray()
        habits.forEach { array.put(it.toJson()) }
        prefs.edit().putString("habits", array.toString()).apply()
    }
}
