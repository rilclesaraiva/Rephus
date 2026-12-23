package com.rephus.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val AVATAR_URL = "https://github.com/rilclesaraiva.png?size=256"
private const val REFRESH_MS = 7L * 24 * 60 * 60 * 1000
private const val RETRY_MS = 10L * 60 * 1000

/** Time to ask GitHub again? Once a week with a saved photo, after 10 minutes without one; a clock set back asks too. */
fun shouldRefreshAvatar(nowMs: Long, lastAttemptMs: Long, hasFile: Boolean): Boolean {
    if (lastAttemptMs <= 0L || nowMs < lastAttemptMs) return true
    return nowMs - lastAttemptMs >= if (hasFile) REFRESH_MS else RETRY_MS
}

/**
 * The developer's public GitHub photo for Settings → About. Downloaded once and kept on the phone; later it only
 * checks now and then whether it changed, and "not modified" (304) brings no image. Respects offline mode.
 */
class DeveloperAvatar(context: Context) {
    private val file = File(File(context.filesDir, "github"), "developer_avatar")
    private val prefs = context.getSharedPreferences("developer_avatar", Context.MODE_PRIVATE)

    /** Reads the disk: call off the main thread. */
    fun cached(): Bitmap? = if (file.exists()) runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull() else null

    /** The new photo, or null (nothing changed, no connection, not time yet). Blocking: call off the main thread. */
    fun refresh(): Bitmap? {
        val now = System.currentTimeMillis()
        val hasFile = file.exists()
        if (Offline.on || !shouldRefreshAvatar(now, prefs.getLong("last_attempt", 0L), hasFile)) return null
        // Marked before asking: a failure must not make every opening of the screen try again.
        prefs.edit().putLong("last_attempt", now).apply()
        return runCatching {
            val connection = URL(AVATAR_URL).openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("User-Agent", "Rephus")
            if (hasFile) prefs.getString("etag", null)?.let { connection.setRequestProperty("If-None-Match", it) }
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val bytes = connection.inputStream.use { it.readBytes() }
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                file.parentFile?.mkdirs()
                val partial = File(file.parentFile, file.name + ".part")
                partial.writeBytes(bytes)
                if (!partial.renameTo(file)) { file.delete(); partial.renameTo(file) }
                prefs.edit().putString("etag", connection.getHeaderField("ETag")).apply()
                bitmap
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
