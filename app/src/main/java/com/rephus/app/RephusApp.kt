package com.rephus.app

import android.app.Application
import com.rephus.app.data.AppPrefs
import com.rephus.app.data.Offline

class RephusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Alarms and receivers can wake the process without the screen: the gate must already be set.
        Offline.on = AppPrefs(this).offline
    }
}
