package com.rephus.app.data

import android.content.Context
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

private const val OPEN_GAP = 5 * 60_000L

/** What happened and when, one JSON per line, only on this device. */
class EventLog(private val context: Context) {
    private val file = File(context.filesDir, "events.jsonl")

    fun add(type: EventType, task: Task? = null, value: String = "") {
        val now = System.currentTimeMillis()
        val offset = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(now)).totalSeconds
        val event = Event(now, offset, type, task?.id ?: 0, task?.title ?: "", task?.area ?: "", value)
        // A failed write (storage full) must not stop an alarm or a button.
        runCatching { file.appendText(event.toLine() + "\n") }
    }

    /** A mood remembered afterwards, filed at noon of that day. */
    fun addPastMood(day: LocalDate, mood: Int) {
        val at = day.atTime(12, 0).atZone(ZoneId.systemDefault())
        val event = Event(at.toInstant().toEpochMilli(), at.offset.totalSeconds, EventType.MOOD, value = "$mood,later")
        runCatching { file.appendText(event.toLine() + "\n") }
    }

    /** The app came to the screen; quick returns count once. */
    fun opened() {
        val prefs = context.getSharedPreferences("log", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (now - prefs.getLong("lastOpen", 0) >= OPEN_GAP) add(EventType.OPEN)
        prefs.edit().putLong("lastOpen", now).apply()
    }

    fun all(): List<Event> =
        if (file.exists()) file.readLines().mapNotNull(::eventFromLine) else emptyList()

    fun clear() {
        file.delete()
    }
}
