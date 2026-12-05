package com.rephus.app.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.rephus.app.R

const val FOCUS_OFF = 0
const val FOCUS_WARN = 1
const val FOCUS_COVER = 2

private const val LOOK_BACK = 2 * 60 * 60_000L

data class InstalledApp(val packageName: String, val label: String)

/** The app on screen according to the last "came to the front" or "left" record. */
fun frontApp(changes: List<Pair<String, Boolean>>): String? {
    var front: String? = null
    changes.forEach { (name, entered) ->
        if (entered) front = name else if (front == name) front = null
    }
    return front
}

/**
 * Optional: when an alarm rings while another app is on screen, say so (or open Rephus over it).
 * It only looks at the moment of an alarm, and nothing about other apps is stored.
 */
class Intervention(private val context: Context) {
    private val prefs = context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    var level: Int
        get() = prefs.getInt("level", FOCUS_OFF)
        set(value) = prefs.edit().putInt("level", value).apply()

    /** Apps the person may stay on, such as one needed for work. */
    val ignored: Set<String> get() = prefs.getStringSet("ignored", emptySet()).orEmpty().toSet()

    fun setIgnored(packageName: String, ignore: Boolean) = prefs.edit()
        .putStringSet("ignored", if (ignore) ignored + packageName else ignored - packageName).apply()

    fun canSeeApps(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun canCover(): Boolean = Settings.canDrawOverlays(context)

    fun apps(): List<InstalledApp> {
        val manager = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return manager.queryIntentActivities(launcher, 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(manager).toString()) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /** What to say about the app on screen right now, or null to say nothing. */
    fun message(): String? {
        if (level == FOCUS_OFF || !canSeeApps()) return null
        if (!context.getSystemService(PowerManager::class.java).isInteractive) return null
        val now = System.currentTimeMillis()
        val events = context.getSystemService(UsageStatsManager::class.java).queryEvents(now - LOOK_BACK, now)
        val changes = mutableListOf<Pair<String, Boolean>>()
        val event = UsageEvents.Event()
        @Suppress("DEPRECATION") // the old names have the same values and exist on Android 8
        while (events.getNextEvent(event)) {
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> changes += event.packageName to true
                UsageEvents.Event.MOVE_TO_BACKGROUND -> changes += event.packageName to false
            }
        }
        val front = frontApp(changes) ?: return null
        // Only apps the person can open count: not the home screen or system parts.
        val app = apps().firstOrNull { it.packageName == front } ?: return null
        if (front in ignored) return null
        val category = runCatching { context.packageManager.getApplicationInfo(front, 0).category }.getOrNull()
        val text = when (category) {
            ApplicationInfo.CATEGORY_GAME -> R.string.focus_game
            ApplicationInfo.CATEGORY_SOCIAL -> R.string.focus_social
            else -> R.string.focus_other
        }
        return context.getString(text, app.label)
    }

    /** Opens Rephus over the current app; needs "display over other apps". */
    fun cover() {
        if (level != FOCUS_COVER || !canCover()) return
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        context.startActivity(
            open.putExtra(EXTRA_ALARM, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
    }
}
