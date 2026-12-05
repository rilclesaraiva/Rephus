package com.rephus.app.data

import android.content.Context
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class City(val name: String, val latitude: Double, val longitude: Double)

/** [rain] is the highest chance of rain, in percent, around the departure. */
data class Forecast(val rain: Int, val maxTemperature: Double?)

const val RAIN_WORTH_WARNING = 50
const val RAIN_EXTRA_MINUTES = 20

fun cityFromJson(body: String): City? = runCatching {
    val first = JSONObject(body).getJSONArray("results").getJSONObject(0)
    val place = listOf(first.getString("name"), first.optString("admin1"), first.optString("country_code"))
    City(place.filter { it.isNotBlank() }.joinToString(", "), first.getDouble("latitude"), first.getDouble("longitude"))
}.getOrNull()

/** Looks at the hour of [departure] and the next one (each value covers the hour before it). */
fun forecastFromJson(body: String, departure: LocalDateTime): Forecast? = runCatching {
    val root = JSONObject(body)
    val hourly = root.getJSONObject("hourly")
    val times = hourly.getJSONArray("time")
    val chances = hourly.getJSONArray("precipitation_probability")
    val format = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH':00'")
    val wanted = setOf(departure.format(format), departure.plusHours(1).format(format))
    val rain = (0 until times.length()).filter { times.getString(it) in wanted }.map { chances.getInt(it) }
    val daily = root.optJSONObject("daily")
    val day = departure.toLocalDate().toString()
    val max = daily?.getJSONArray("time")?.let { dates ->
        (0 until dates.length()).firstOrNull { dates.getString(it) == day }
            ?.let { daily.getJSONArray("temperature_2m_max").getDouble(it) }
    }
    rain.maxOrNull()?.let { Forecast(it, max) }
}.getOrNull()

/**
 * Optional, off until a city is chosen. No location permission: only the chosen city's
 * coordinates go to Open-Meteo.
 */
class Weather(context: Context) {
    private val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    fun city(): City? = prefs.getString("name", null)?.let {
        City(it, prefs.getString("lat", "0")!!.toDouble(), prefs.getString("lon", "0")!!.toDouble())
    }

    fun forget() = prefs.edit().clear().apply()

    var checkedAt: Long
        get() = prefs.getLong("checkedAt", 0)
        set(value) = prefs.edit().putLong("checkedAt", value).apply()

    /** What the last automatic check found, in words. */
    var status: String
        get() = prefs.getString("status", "").orEmpty()
        set(value) = prefs.edit().putString("status", value).apply()

    /** Network: call off the main thread. */
    fun choose(query: String, language: String): City? {
        val url = "https://geocoding-api.open-meteo.com/v1/search?count=1&language=$language&name=" +
            URLEncoder.encode(query, "UTF-8")
        val city = httpGet(url)?.body?.let(::cityFromJson) ?: return null
        prefs.edit().putString("name", city.name).putString("lat", city.latitude.toString())
            .putString("lon", city.longitude.toString()).apply()
        return city
    }

    /** Network: call off the main thread. */
    fun forecast(departure: LocalDateTime): Forecast? {
        val city = city() ?: return null
        val url = "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
            "&hourly=precipitation_probability&daily=temperature_2m_max&timezone=auto&forecast_days=2"
        return httpGet(url)?.body?.let { forecastFromJson(it, departure) }
    }
}
