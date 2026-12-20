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

    var offline: Boolean
        get() = prefs.getBoolean("offline", false)
        set(value) {
            Offline.on = value
            prefs.edit().putBoolean("offline", value).apply()
        }
}
