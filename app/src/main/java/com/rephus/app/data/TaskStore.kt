package com.rephus.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import java.time.LocalDate
import java.time.ZoneId

/** Tasks as JSON on the device. Every change also updates the alarm. Format version: 1. */
class TaskStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("tasks_v1", Context.MODE_PRIVATE)

    private val log = EventLog(context)

    fun all(): List<Task> = prefs.readList("tasks") { array, i -> taskFromJson(array.getJSONObject(i)) }

    fun find(id: Int) = all().firstOrNull { it.id == id }

    /** New or edited task: schedules it from now. */
    fun add(task: Task): Int {
        val id = if (task.id != 0) task.id else nextTaskId(all(), prefs.getInt("nextId", 1))
        if (task.id == 0) prefs.edit().putInt("nextId", id + 1).apply()
        Alarms.dismiss(context, id)
        val now = System.currentTimeMillis()
        val scheduled = task.copy(id = id, since = now).scheduled(now, ZoneId.systemDefault())
        put(scheduled.keepingDayOf(find(id), now))
        pruneVoice()
        return id
    }

    fun delete(id: Int) {
        Alarms.cancel(context, id)
        write(all().filterNot { it.id == id })
        pruneVoice()
    }

    private fun pruneVoice() = VoiceNotes.prune(context, all().map { it.voice }.toSet())

    fun ring(id: Int) {
        val task = find(id) ?: return
        val rung = task.rung(System.currentTimeMillis()).quieted(quiet(), ZoneId.systemDefault())
        put(rung)
        log.add(EventType.RING, rung)
        // Looking at other apps must never stop the alarm itself.
        val focus = Intervention(context)
        val about = runCatching { focus.message() }.getOrNull()
        Alarms.show(context, rung, about)
        if (about != null) runCatching { focus.cover() }
    }

    /** "My day changed": puts off today's tasks without counting it against the person. */
    fun dayChanged(hours: Int) {
        putOff(hours) { true }
        log.add(EventType.CHANGED, value = hours.toString())
    }

    /** A day with more than usual: only what is not important goes to tomorrow. */
    fun lighten() = putOff(0) { !it.important }

    private fun putOff(hours: Int, only: (Task) -> Boolean) {
        val now = System.currentTimeMillis()
        all().filter(only).forEach { task ->
            val later = task.putOff(now, hours, ZoneId.systemDefault()) ?: return@forEach
            Alarms.dismiss(context, task.id)
            put(later)
        }
    }

    /** Sleep hours from the bedtime routine and the wake-ups the person logged. */
    fun quiet(): Quiet {
        val bed = all().firstOrNull { it.area == "sleep" }?.let { it.hour * 60 + it.minute }
        return quietHours(bed, averageMinute(log.all(), EventType.WOKE, LocalDate.now().minusDays(13)))
    }

    fun start(id: Int) {
        val task = find(id) ?: return
        Alarms.dismiss(context, id)
        if (task.startedAt != 0L) return
        val begun = task.begin(System.currentTimeMillis(), ZoneId.systemDefault())
        put(begun)
        log.add(EventType.START, begun)
        Alarms.doing(context, begun)
    }

    /** [rating] is how it went: good, ok or stopped. */
    fun finish(id: Int, rating: String) {
        val task = find(id)?.takeIf { it.startedAt != 0L } ?: return
        // "done" closes a deadline task for good and counts as having gone well.
        Alarms.undoing(context, id)
        log.add(EventType.FINISH, task, if (rating == "done") "good" else rating)
        val next = if (rating == "done") null else task.finish()
        if (next == null) delete(id) else put(next)
    }

    /** A task with no time yet is done without ever ringing: it counts as started and finished well. */
    fun done(id: Int) {
        val task = find(id)?.takeIf { it.untimed } ?: return
        log.add(EventType.START, task)
        log.add(EventType.FINISH, task, "good")
        delete(id)
    }

    fun postpone(id: Int, reason: String) {
        val task = find(id)?.takeIf { it.pending } ?: return
        Alarms.dismiss(context, id)
        put(task.postpone(System.currentTimeMillis(), reason))
        log.add(EventType.POSTPONE, task, reason)
    }

    /** Moves the tasks that keep not happening, and gets ready earlier after repeated late departures. */
    fun adapt() {
        val windows = FreeTimeStore(context).all()
        val events = log.all()
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val routines = Routines(context)
        all().forEach { old ->
            val minute = routines.departureMinute(old)?.takeIf { old.area == "commute" }
                ?.let { leaveEarlier(old, it, events) }
                ?: newTimeFor(old, all(), windows, events, now, zone)
                ?: return@forEach
            val moved = old.movedTo(minute, events, now, zone)
            put(moved)
            log.add(EventType.MOVE, moved, "${old.hour * 60 + old.minute}>$minute")
        }
    }

    /** Rain: only this occurrence rings earlier. */
    fun advance(id: Int, minutes: Int): Task? {
        val task = find(id)?.takeIf { !it.pending && it.early == 0L } ?: return null
        val earlier = task.advanced(System.currentTimeMillis(), minutes)
        put(earlier)
        return earlier
    }

    /** Applies a change the person approved (a Claude proposal). A new time re-plans the alarm unless the task is ringing or running. */
    fun change(id: Int, edit: (Task) -> Task): Boolean {
        val old = find(id) ?: return false
        val new = edit(old)
        val retimed = new.hour != old.hour || new.minute != old.minute
        if (retimed && !old.pending && old.startedAt == 0L) Alarms.dismiss(context, id)
        put(if (retimed && !old.pending && old.startedAt == 0L) new.scheduled(System.currentTimeMillis(), ZoneId.systemDefault()) else new)
        return true
    }

    fun keepMove(id: Int) {
        find(id)?.let { put(it.copy(movedSeen = true)) }
    }

    /** Back to the old time, and the app stops moving this task. */
    fun undoMove(id: Int) {
        val task = find(id)?.takeIf { it.movedFrom >= 0 } ?: return
        Alarms.dismiss(context, id)
        val back = task.copy(
            hour = task.movedFrom / 60, minute = task.movedFrom % 60,
            flexible = false, movedFrom = -1, movedSeen = false,
        )
        put(back.scheduled(System.currentTimeMillis(), ZoneId.systemDefault()))
        log.add(EventType.MOVE, back, "undo")
    }

    /** After a reboot, app update or clock change. Overdue alarms fire right away. */
    fun rescheduleAll() {
        all().forEach { Alarms.schedule(context, it); Alarms.doing(context, it) }
        Nudges.schedule(context)
    }

    /** Calls [onChange] on every change; returns how to stop listening. */
    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    private fun put(task: Task) {
        val stored = task.stamped(find(task.id), System.currentTimeMillis())
        write(all().filterNot { it.id == task.id } + stored)
        Alarms.schedule(context, stored)
    }

    private fun write(tasks: List<Task>) {
        val array = JSONArray()
        tasks.forEach { array.put(it.toJson()) }
        prefs.edit().putString("tasks", array.toString()).apply()
        ClaudeLink.requestSync(context)
    }
}
