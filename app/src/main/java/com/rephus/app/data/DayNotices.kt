package com.rephus.app.data

import android.content.Context
import com.rephus.app.R
import java.time.LocalDate
import java.time.ZoneId

/** The morning plan comes from 8:00 and the night summary from 21:00; each at most once a day, never late at night. */
const val PLAN_FROM = 8 * 60
const val PLAN_UNTIL = 12 * 60
const val SUMMARY_FROM = 21 * 60
const val SUMMARY_UNTIL = 23 * 60 + 30

enum class Notice { PLAN, SUMMARY }

/** Which notice is due now, or null: right window, switched on, and not yet shown today. */
fun noticeDue(minute: Int, planOn: Boolean, summaryOn: Boolean, shownPlan: LocalDate?, shownSummary: LocalDate?, today: LocalDate): Notice? = when {
    planOn && minute in PLAN_FROM until PLAN_UNTIL && shownPlan != today -> Notice.PLAN
    summaryOn && minute in SUMMARY_FROM until SUMMARY_UNTIL && shownSummary != today -> Notice.SUMMARY
    else -> null
}

/** Today's tasks in time order: untimed ones last. */
fun planOfTheDay(tasks: List<Task>, now: Long, zone: ZoneId): List<Task> =
    tasks.filter { it.dueToday(now, zone) || it.untimed }
        .sortedWith(compareBy({ it.untimed }, { it.hour * 60 + it.minute }))

/** Shows the two day notices from the periodic check, once each per day. */
class DayNotices(private val context: Context) {
    private val prefs = context.getSharedPreferences("day_notices", Context.MODE_PRIVATE)

    private fun shown(key: String): LocalDate? = prefs.getString(key, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun check(minute: Int) {
        val settings = AppPrefs(context)
        val today = LocalDate.now()
        val due = noticeDue(minute, settings.dayPlan, settings.nightSummary, shown("plan"), shown("summary"), today) ?: return
        val left = planOfTheDay(TaskStore(context).all(), System.currentTimeMillis(), ZoneId.systemDefault())
        when (due) {
            Notice.PLAN -> {
                prefs.edit().putString("plan", today.toString()).apply()
                val first = left.firstOrNull() ?: return
                Nudges.show(context, Nudges.PLAN, context.getString(R.string.plan_title), context.getString(R.string.plan_text, left.size, first.title))
            }
            Notice.SUMMARY -> {
                prefs.edit().putString("summary", today.toString()).apply()
                val done = EventLog(context).all().count { it.type == EventType.FINISH && it.local.toLocalDate() == today }
                if (done == 0 && left.isEmpty()) return
                Nudges.show(context, Nudges.SUMMARY, context.getString(R.string.summary_title), context.getString(R.string.summary_text, done, left.size))
            }
        }
    }
}
