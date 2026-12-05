package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Free windows on the device. Format version: 1. */
class FreeTimeStore(context: Context) {
    private val prefs = context.getSharedPreferences("free_v1", Context.MODE_PRIVATE)

    fun all(): List<FreeWindow> = prefs.readList("windows") { array, i -> freeWindowFromJson(array.getJSONObject(i)) }

    fun add(window: FreeWindow) = write(all() + window)

    fun remove(window: FreeWindow) = write(all() - window)

    private fun write(windows: List<FreeWindow>) {
        val array = JSONArray()
        windows.forEach { array.put(it.toJson()) }
        prefs.edit().putString("windows", array.toString()).apply()
    }
}

fun FreeWindow.toJson(): JSONObject =
    JSONObject().put("days", JSONArray(days.sorted())).put("from", from).put("to", to)

fun freeWindowFromJson(o: JSONObject): FreeWindow {
    val days = o.getJSONArray("days")
    return FreeWindow(List(days.length()) { days.getInt(it) }.toSet(), o.getInt("from"), o.getInt("to"))
}
