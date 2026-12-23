package com.rephus.app.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.rephus.app.R

/** Extra that tells the app it was opened by an alarm. */
const val EXTRA_ALARM = "alarm"

private const val ACTION_RING = "com.rephus.app.RING"
private const val ACTION_START = "com.rephus.app.START"
private const val ACTION_BEFORE = "com.rephus.app.BEFORE"
private const val ACTION_END = "com.rephus.app.END"
private const val DOING = "doing"
private const val NOTICE = "notice"
private const val BEFORE_MIN = 10
private const val END_MIN = 5
private const val NOTICE_BASE = 2_000_000
private const val DOING_BASE = 3_000_000
private const val EXTRA_ID = "id"
private const val CHANNEL = "alarm"
private const val RING_FOR = 60_000L

object Alarms {
    fun schedule(context: Context, task: Task) {
        val manager = context.getSystemService(AlarmManager::class.java)
        if (task.nextAt <= 0) {
            manager.cancel(broadcast(context, ACTION_RING, task.id))
            return
        }
        if (android.os.Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) return
        manager.setAlarmClock(
            AlarmManager.AlarmClockInfo(task.nextAt, open(context, task.id)),
            broadcast(context, ACTION_RING, task.id),
        )
        // A heads-up a little before it rings.
        val before = task.nextAt - BEFORE_MIN * 60_000L
        if (AppPrefs(context).warnBefore && !task.pending && before > System.currentTimeMillis()) {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, before, broadcast(context, ACTION_BEFORE, task.id))
        } else {
            manager.cancel(broadcast(context, ACTION_BEFORE, task.id))
        }
    }

    /** While a task is being done: a quiet notification that counts down to its end, and a warning near the end. */
    fun doing(context: Context, task: Task) {
        if (task.startedAt == 0L) return
        val end = task.startedAt + task.minutes() * 60_000L
        val now = System.currentTimeMillis()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(DOING, context.getString(R.string.doing_channel), NotificationManager.IMPORTANCE_LOW))
        if (end > now) {
            val icon = Icon.createWithResource(context, R.drawable.ic_launcher_monochrome)
            manager.notify(
                DOING_BASE + task.id,
                Notification.Builder(context, DOING)
                    .setSmallIcon(icon).setContentTitle(task.title).setContentText(task.firstStep)
                    .setOngoing(true).setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_PROGRESS)
                    .setShowWhen(true).setWhen(end).setUsesChronometer(true).setChronometerCountDown(true)
                    .setTimeoutAfter(end - now).setContentIntent(open(context, task.id)).build(),
            )
        } else manager.cancel(DOING_BASE + task.id)
        val alarms = context.getSystemService(AlarmManager::class.java)
        val warnAt = end - END_MIN * 60_000L
        val canExact = android.os.Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        if (AppPrefs(context).warnEnd && task.minutes() >= 2 * END_MIN && warnAt > now && canExact) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, warnAt, broadcast(context, ACTION_END, task.id))
        } else alarms.cancel(broadcast(context, ACTION_END, task.id))
    }

    fun undoing(context: Context, id: Int) {
        context.getSystemService(NotificationManager::class.java).cancel(DOING_BASE + id)
        context.getSystemService(AlarmManager::class.java).cancel(broadcast(context, ACTION_END, id))
    }

    /** A plain heads-up ([text] is already worded) that does not ring. */
    fun notice(context: Context, task: Task, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(NOTICE, context.getString(R.string.notice_channel), NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(
            NOTICE_BASE + task.id,
            Notification.Builder(context, NOTICE)
                .setSmallIcon(Icon.createWithResource(context, R.drawable.ic_launcher_monochrome))
                .setContentTitle(task.title).setContentText(text).setAutoCancel(true)
                .setContentIntent(open(context, task.id)).build(),
        )
    }

    fun cancel(context: Context, id: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(broadcast(context, ACTION_RING, id))
        context.getSystemService(AlarmManager::class.java).cancel(broadcast(context, ACTION_BEFORE, id))
        undoing(context, id)
        dismiss(context, id)
    }

    fun dismiss(context: Context, id: Int) =
        context.getSystemService(NotificationManager::class.java).cancel(id)

    fun show(context: Context, task: Task, about: String? = null) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL, context.getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH)
        channel.setSound(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build(),
        )
        channel.enableVibration(true)
        manager.createNotificationChannel(channel)

        val icon = Icon.createWithResource(context, R.drawable.ic_launcher_monochrome)
        fun action(label: Int, intent: PendingIntent) =
            Notification.Action.Builder(icon, context.getString(label), intent).build()

        val text = listOfNotNull(about, task.firstStep, task.plan, task.note).filter { it.isNotBlank() }.joinToString("\n")
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle(task.title)
            .setContentText(about ?: task.firstStep)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setTimeoutAfter(RING_FOR)
            .setContentIntent(open(context, task.id))
            .setFullScreenIntent(open(context, task.id), true)
            .addAction(action(R.string.started, broadcast(context, ACTION_START, task.id)))
            .addAction(action(R.string.postpone, open(context, task.id)))
            .build()
        notification.flags = notification.flags or Notification.FLAG_INSISTENT // loops the sound
        manager.notify(task.id, notification)
    }

    private fun open(context: Context, id: Int): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .putExtra(EXTRA_ALARM, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, id, intent, FLAGS)
    }

    private fun broadcast(context: Context, action: String, id: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(context, id, intent, FLAGS)
    }

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_ID, 0)
        when (intent.action) {
            ACTION_RING -> TaskStore(context).ring(id)
            ACTION_START -> TaskStore(context).start(id)
            ACTION_BEFORE -> TaskStore(context).find(id)?.let { Alarms.notice(context, it, context.getString(R.string.notice_before, BEFORE_MIN)) }
            ACTION_END -> TaskStore(context).find(id)?.takeIf { it.startedAt != 0L }
                ?.let { Alarms.notice(context, it, context.getString(R.string.notice_end, END_MIN)) }
        }
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val expected = setOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
        )
        if (intent.action in expected) TaskStore(context).rescheduleAll()
    }
}
