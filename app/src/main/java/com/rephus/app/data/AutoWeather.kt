package com.rephus.app.data

import android.content.Context
import android.text.format.DateFormat
import com.rephus.app.R
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date

private const val AHEAD = 4 * 60 * 60_000L
private const val GAP = 60 * 60_000L
private const val HOT_DAY = 30.0

/** Departures worth checking: a "get ready" alarm in the next 4 hours, not yet brought forward. */
fun upcomingDepartures(tasks: List<Task>, now: Long): List<Task> =
    tasks.filter { (it.area == "leave" || it.area == "commute") && !it.pending && it.early == 0L && it.nextAt in now..now + AHEAD }

/**
 * Checks the weather on its own. Rain around a departure makes that "get ready" alarm ring
 * earlier; a hot day raises the water goal. Network: call off the main thread.
 */
object AutoWeather {
    fun run(context: Context) {
        val weather = Weather(context)
        if (weather.city() == null) return
        val now = System.currentTimeMillis()
        if (now - weather.checkedAt < GAP) return
        val store = TaskStore(context)
        val routines = Routines(context)
        val water = Water(context)
        val departures = upcomingDepartures(store.all(), now)
        if (departures.isEmpty() && !water.plan().on) return
        val zone = ZoneId.systemDefault()

        var today: Forecast? = null
        departures.forEach { task ->
            val minute = routines.departureMinute(task) ?: return@forEach
            val departure = departureAt(task, minute, zone)
            val forecast = weather.forecast(departure) ?: return@forEach
            weather.checkedAt = now
            today = forecast
            weather.status = context.getString(R.string.weather_status, forecast.rain, time(context, now))
            if (forecast.rain < RAIN_WORTH_WARNING) return@forEach
            val earlier = store.advance(task.id, RAIN_EXTRA_MINUTES) ?: return@forEach
            Nudges.show(
                context, Nudges.RAIN, context.getString(R.string.rain_title, forecast.rain),
                context.getString(R.string.rain_moved, time(context, earlier.nextAt)),
            )
        }
        if (water.plan().on) {
            val forecast = today ?: weather.forecast(LocalDateTime.now()) ?: return
            weather.checkedAt = now
            if ((forecast.maxTemperature ?: 0.0) >= HOT_DAY) water.markHardDay()
        }
    }

    private fun time(context: Context, at: Long) = DateFormat.getTimeFormat(context).format(Date(at))
}
