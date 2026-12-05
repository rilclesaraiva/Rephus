package com.rephus.app.data

import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** [body] is null on "not modified" (304). */
data class HttpAnswer(val code: Int, val body: String?, val etag: String?)

/** HTTPS GET; null when there is no connection or the answer cannot be read. */
fun httpGet(url: String, etag: String? = null): HttpAnswer? = runCatching {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.setRequestProperty("User-Agent", "Rephus")
        etag?.let { connection.setRequestProperty("If-None-Match", it) }
        val code = connection.responseCode
        val body = if (code == 200) connection.inputStream.bufferedReader().use { it.readText() } else null
        HttpAnswer(code, body, connection.getHeaderField("ETag"))
    } finally {
        connection.disconnect()
    }
}.getOrNull()

/** Runs [work] off the main thread and hands the result back on it. */
fun <T> inBackground(work: () -> T, done: (T) -> Unit) {
    thread {
        val result = work()
        Handler(Looper.getMainLooper()).post { done(result) }
    }
}
