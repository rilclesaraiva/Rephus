package com.rephus.app.data

/** Minutes of the day (0..1440) taken by a timed task. */
fun Task.startMinute(): Int = hour * 60 + minute
fun Task.endMinute(): Int = minOf(1440, startMinute() + minutes())

/** True when [start]..[end] touches another task of [tasks] (the task [id] itself never counts). */
fun overlapsAny(tasks: List<Task>, id: Int, start: Int, end: Int): Boolean =
    tasks.any { it.id != id && !it.untimed && start < it.endMinute() && it.startMinute() < end }

/** A task placed on the timeline: [column] of [columns] inside its group of tasks that touch each other. */
data class Slot(val task: Task, val column: Int, val columns: Int)

/** Side by side when tasks overlap, full width otherwise. */
fun layoutSlots(tasks: List<Task>): List<Slot> {
    val sorted = tasks.sortedWith(compareBy({ it.startMinute() }, { it.id }))
    val out = ArrayList<Slot>()
    var group = ArrayList<Pair<Task, Int>>()
    var groupEnd = -1
    fun flush() {
        val cols = (group.maxOfOrNull { it.second } ?: -1) + 1
        group.forEach { out.add(Slot(it.first, it.second, cols)) }
        group = ArrayList()
    }
    val columnEnds = ArrayList<Int>()
    for (t in sorted) {
        if (t.startMinute() >= groupEnd) { flush(); columnEnds.clear(); groupEnd = -1 }
        var col = columnEnds.indexOfFirst { it <= t.startMinute() }
        if (col < 0) { columnEnds.add(t.endMinute()); col = columnEnds.size - 1 } else columnEnds[col] = t.endMinute()
        group.add(t to col)
        groupEnd = maxOf(groupEnd, t.endMinute())
    }
    flush()
    return out
}

/** Rounds to the 5-minute grid and keeps the block inside the day. */
fun snapped(start: Int, length: Int): Int = (Math.round(start / 5f) * 5).coerceIn(0, 1440 - length)
