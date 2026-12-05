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

private const val CHANNEL = "nudge"
private const val EVERY = 2 * 60 * 60_000L

/** Fixed moments on the clock, so rescheduling never pushes the next check further away. */
fun nextCheck(now: Long): Long = (now / EVERY + 1) * EVERY

/** Gentle, non-insistent reminders, checked about every two hours while something needs them. */
object Nudges {
    const val WATER = 1_000_001 // notification ids far from task ids

    fun schedule(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context, 0, Intent(context, NudgeReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!Water(context).plan().on) manager.cancel(intent)
        else manager.set(AlarmManager.RTC_WAKEUP, nextCheck(System.currentTimeMillis()), intent)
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
        val now = LocalTime.now()
        Water(context).remind(now.hour * 60 + now.minute, TaskStore(context).quiet())
        Nudges.schedule(context)
    }
}
