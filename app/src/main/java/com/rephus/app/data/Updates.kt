package com.rephus.app.data

import android.content.Context
import org.json.JSONObject

private const val LATEST = "https://api.github.com/repos/rilclesaraiva/Rephus/releases/latest"
private const val GAP = 10 * 60_000L
const val WEEK_MS = 7 * 24 * 60 * 60_000L
const val MONTH_MS = 30 * 24 * 60 * 60_000L

data class Release(val version: String, val url: String)

fun releaseFromJson(body: String): Release? = runCatching {
    val o = JSONObject(body)
    Release(o.getString("tag_name").removePrefix("v"), o.getString("html_url"))
}.getOrNull()

/** Compares MAJOR.MINOR.PATCH; anything unreadable is not newer. */
fun isNewer(candidate: String, current: String): Boolean {
    fun parts(text: String) = text.split(".").map { it.toIntOrNull() }.takeIf { it.size == 3 && null !in it }
    val a = parts(candidate) ?: return false
    val b = parts(current) ?: return false
    return (0..2).firstOrNull { a[it] != b[it] }?.let { a[it]!! > b[it]!! } ?: false
}

/** New versions come from the public GitHub Releases. */
class Updates(context: Context) {
    private val prefs = context.getSharedPreferences("updates", Context.MODE_PRIVATE)

    var notices: Boolean
        get() = prefs.getBoolean("notices", true)
        set(value) = prefs.edit().putBoolean("notices", value).apply()

    private fun known(): Release? = prefs.getString("version", null)?.let { Release(it, prefs.getString("url", "")!!) }

    /** The newer release to show on its own, respecting "not now", snooze and skip. */
    fun toNotify(current: String): Release? = known()?.takeIf {
        notices && !notNow && isNewer(it.version, current) && it.version != prefs.getString("skipped", null) &&
            System.currentTimeMillis() >= prefs.getLong("snoozeUntil", 0)
    }

    /** Only for this session. */
    fun later() {
        notNow = true
    }

    fun snooze(millis: Long) = prefs.edit().putLong("snoozeUntil", System.currentTimeMillis() + millis).apply()

    fun skip(version: String) = prefs.edit().putString("skipped", version).apply()

    /** True when an automatic check should run now: at most every 10 minutes. */
    fun due(): Boolean = notices && System.currentTimeMillis() - lastCheck >= GAP

    /**
     * Network: call off the main thread. Null when it could not be checked; otherwise the newer
     * release, or a release with an empty version when this one is up to date.
     */
    fun check(current: String): Release? {
        lastCheck = System.currentTimeMillis()
        val answer = httpGet(LATEST, prefs.getString("etag", null)) ?: return null
        when (answer.code) {
            200 -> {
                val release = answer.body?.let(::releaseFromJson) ?: return null
                prefs.edit().putString("version", release.version).putString("url", release.url)
                    .putString("etag", answer.etag).apply()
            }
            304 -> Unit // same as the one already known
            404 -> prefs.edit().remove("version").remove("etag").apply() // nothing published yet
            else -> return null
        }
        return known()?.takeIf { isNewer(it.version, current) } ?: Release("", "")
    }

    private companion object {
        var notNow = false
        var lastCheck = 0L
    }
}
