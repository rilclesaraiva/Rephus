package com.rephus.app.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rephus.app.R
import java.time.LocalTime
import kotlin.concurrent.thread

private const val CHANNEL = "nudge"
private const val HOUR = 60 * 60_000L

/** Fixed moments on the clock, so rescheduling never pushes the next check further away. */
fun nextCheck(now: Long, every: Long): Long = (now / every + 1) * every

/** Gentle, non-insistent reminders and automatic checks. */
object Nudges {
    const val WATER = 1_000_001 // notification ids far from task ids
    const val RAIN = 1_000_002
    const val FOCUS = 1_000_003
    const val PLAN = 1_000_004
    const val SUMMARY = 1_000_005

    /** How often something needs a look; null when nothing does. */
    private fun every(context: Context): Long? = when {
        Intervention(context).let { it.night && it.level != FOCUS_OFF } -> HOUR / 4
        AppPrefs(context).let { it.dayPlan || it.nightSummary } -> HOUR / 4
        Weather(context).city() != null -> HOUR
        Water(context).plan().on -> 2 * HOUR
        else -> null
    }

    fun schedule(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, NudgeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val every = every(context)
        if (every == null) manager.cancel(intent)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextCheck(System.currentTimeMillis(), every), intent)
    }
    fun show(context: Context, id: Int, title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.nudge_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, id, context.packageManager.getLaunchIntentForPackage(context.packageName)!!,
            PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            id,
            Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(title).setContentText(text)
                .setContentIntent(open).setAutoCancel(true).build(),
        )
    }
}

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val result = goAsync() // the weather needs the network, off the main thread
        thread {
            try {
                runCatching { AutoWeather.run(app) }
                val now = LocalTime.now()
                val minute = now.hour * 60 + now.minute
                val quiet = TaskStore(app).quiet()
                Water(app).remind(minute, quiet)
                runCatching { DayNotices(app).check(minute) }
                runCatching { Intervention(app).watch(minute, quiet, Routines(app).wakeStep) }
                Nudges.schedule(app)
            } finally {
                result.finish()
            }
        }
    }
}
