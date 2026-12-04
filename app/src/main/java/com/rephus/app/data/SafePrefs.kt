package com.rephus.app.data

import android.content.SharedPreferences

/** Reads a stored list. Damaged text is set aside under another key, never overwritten. */
fun <T> SharedPreferences.readList(key: String, item: (org.json.JSONArray, Int) -> T): List<T> {
    val raw = getString(key, null) ?: return emptyList()
    return parseList(raw, item) ?: emptyList<T>().also {
        edit().putString("${key}_corrupt_${System.currentTimeMillis()}", raw).remove(key).apply()
    }
}
