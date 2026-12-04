package com.rephus.app.data

import android.content.Context
import org.json.JSONArray

/** Loose thoughts captured to be decided later. */
class InboxStore(context: Context) {
    private val prefs = context.getSharedPreferences("inbox_v1", Context.MODE_PRIVATE)

    fun all(): List<String> = prefs.readList("items") { array, i -> array.getString(i) }

    fun add(item: String) = write(all() + item)

    fun remove(item: String) = write(all() - item)

    private fun write(items: List<String>) =
        prefs.edit().putString("items", JSONArray(items).toString()).apply()
}
