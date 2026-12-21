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
    if (Offline.on) return@runCatching null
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

/** HTTPS POST of JSON. Throws on network errors; the answer carries error bodies too. */
fun httpPost(url: String, headers: Map<String, String>, body: String, timeoutMs: Int): HttpAnswer {
    if (Offline.on) throw java.io.IOException("offline mode")
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        connection.outputStream.use { it.write(body.toByteArray()) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return HttpAnswer(code, stream?.bufferedReader()?.use { it.readText() }, null)
    } finally {
        connection.disconnect()
    }
}

/** Any method with an optional JSON body, for the Rephus server. Throws on network errors. */
fun httpSend(method: String, url: String, headers: Map<String, String>, body: String?, timeoutMs: Int): HttpAnswer {
    if (Offline.on) throw java.io.IOException("offline mode")
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = method
        connection.connectTimeout = timeoutMs
        connection.readTimeout = timeoutMs
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return HttpAnswer(code, stream?.bufferedReader()?.use { it.readText() }, null)
    } finally {
        connection.disconnect()
    }
}

/** Runs [work] off the main thread and hands the result back on it. */
fun <T> inBackground(work: () -> T, done: (T) -> Unit) {
    thread {
        val result = work()
        Handler(Looper.getMainLooper()).post { done(result) }
    }
}
