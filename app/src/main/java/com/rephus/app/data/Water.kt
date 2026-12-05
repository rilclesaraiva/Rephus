package com.rephus.app.data

import android.content.Context
import com.rephus.app.R
import java.time.LocalDate

/** [goal] is in ml; [hardDay] is the day marked as hot or very active. */
data class WaterPlan(val on: Boolean, val weight: Int, val goal: Int, val hardDay: LocalDate?)

const val GLASS_ML = 250
private const val EXTRA_HARD_ML = 500
private const val WATER_GAP = 110 * 60_000L // a little under the 2 h between checks

/** A rough starting point from body weight; the person can change it. */
fun suggestedWater(weightKg: Int): Int = if (weightKg in 30..250) weightKg * 35 / 50 * 50 else 2000

fun WaterPlan.goalFor(day: LocalDate): Int = goal + if (hardDay == day) EXTRA_HARD_ML else 0

fun waterOn(events: List<Event>, day: LocalDate): Int =
    events.filter { it.type == EventType.WATER && it.local.toLocalDate() == day }.sumOf { it.value.toIntOrNull() ?: 0 }

/** Behind when less was drunk than the share of the waking day that has passed. */
fun waterBehind(drunk: Int, goal: Int, minute: Int, quiet: Quiet): Boolean {
    if (minute in quiet) return false
    val awake = (quiet.from - quiet.to + 1440) % 1440
    val passed = (minute - quiet.to + 1440) % 1440
    return awake > 0 && drunk < goal * passed / awake
}

/** Water is optional and off until the person turns it on. */
class Water(private val context: Context) {
    private val prefs = context.getSharedPreferences("water", Context.MODE_PRIVATE)

    fun plan() = WaterPlan(
        prefs.getBoolean("on", false), prefs.getInt("weight", 0), prefs.getInt("goal", 2000),
        prefs.getLong("hardDay", -1).takeIf { it >= 0 }?.let(LocalDate::ofEpochDay),
    )

    fun save(plan: WaterPlan) {
        prefs.edit().putBoolean("on", plan.on).putInt("weight", plan.weight).putInt("goal", plan.goal)
            .putLong("hardDay", plan.hardDay?.toEpochDay() ?: -1).apply()
        Nudges.schedule(context)
    }

    fun markHardDay() {
        if (plan().hardDay != LocalDate.now()) save(plan().copy(hardDay = LocalDate.now()))
    }

    fun drink() = EventLog(context).add(EventType.WATER, value = GLASS_ML.toString())

    fun drunkToday() = waterOn(EventLog(context).all(), LocalDate.now())

    /** Called by the periodic check. */
    fun remind(minute: Int, quiet: Quiet) {
        val plan = plan()
        val goal = plan.goalFor(LocalDate.now())
        val drunk = drunkToday()
        val now = System.currentTimeMillis()
        if (plan.on && now - prefs.getLong("nudged", 0) >= WATER_GAP && waterBehind(drunk, goal, minute, quiet)) {
            prefs.edit().putLong("nudged", now).apply()
            Nudges.show(context, Nudges.WATER, context.getString(R.string.water), context.getString(R.string.water_nudge, drunk, goal))
        }
    }
}
