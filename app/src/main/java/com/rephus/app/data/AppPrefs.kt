package com.rephus.app.data

import android.content.Context

/** Set while "offline mode" is on: nothing is sent to the internet. Read from the stored setting at start. */
object Offline {
    @Volatile
    var on = false
}

/** The app's own settings (not the person's data about their day). */
class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** "system", "light", "dark" or "amoled". */
    var theme: String
        get() = prefs.getString("theme", "system").orEmpty()
        set(value) = prefs.edit().putString("theme", value).apply()

    /** A heads-up 10 minutes before a task rings. */
    var warnBefore: Boolean
        get() = prefs.getBoolean("warnBefore", true)
        set(value) = prefs.edit().putBoolean("warnBefore", value).apply()

    /** A heads-up 5 minutes before a started task ends. */
    var warnEnd: Boolean
        get() = prefs.getBoolean("warnEnd", true)
        set(value) = prefs.edit().putBoolean("warnEnd", value).apply()

    /** A morning notice with what is on for today. */
    var dayPlan: Boolean
        get() = prefs.getBoolean("dayPlan", true)
        set(value) = prefs.edit().putBoolean("dayPlan", value).apply()

    /** A night notice with what got done and what is left. */
    var nightSummary: Boolean
        get() = prefs.getBoolean("nightSummary", true)
        set(value) = prefs.edit().putBoolean("nightSummary", value).apply()

    var offline: Boolean
        get() = prefs.getBoolean("offline", false)
        set(value) {
            Offline.on = value
            prefs.edit().putBoolean("offline", value).apply()
        }
}
