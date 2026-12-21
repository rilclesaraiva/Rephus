package com.rephus.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/** The maintainer's own server (contract v2, docs/features/magi.md section 13). */
const val SERVER_URL = "https://rephus-mcp-test.saraivarilcle.workers.dev"

private val URL_SAFE = Base64.getUrlEncoder().withoutPadding()

/** PKCE: a random secret kept on the phone. Only its hash goes through the browser. */
fun newVerifier(random: SecureRandom = SecureRandom()): String =
    ByteArray(32).also { random.nextBytes(it) }.let { URL_SAFE.encodeToString(it) }

fun challengeOf(verifier: String): String =
    URL_SAFE.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)))

fun pairUrl(server: String, challenge: String) = "$server/pair/start?challenge=$challenge"

/** The one-time code in the link the server sends the browser back with, or null for any other link. */
fun codeFromLink(link: String): String? = runCatching {
    val uri = URI(link)
    if (uri.scheme != "rephus" || uri.host != "pair") return null
    uri.rawQuery.orEmpty().split('&').map { it.split('=', limit = 2) }
        .firstOrNull { it[0] == "code" && it.size == 2 }?.get(1)?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{16,100}")) }
}.getOrNull()

/**
 * What the server may see about each task: title, first step, time, weekdays, area, deadline and state.
 * Never the note, the voice recording, the obstacle or the plan.
 */
fun syncBody(tasks: List<Task>): String = JSONObject().put("tasks", JSONArray().also { list ->
    tasks.forEach { t ->
        list.put(
            JSONObject().put("id", t.id).put("version", t.version).put("updatedAt", t.updatedAt)
                .put("title", t.title).put("firstStep", t.firstStep).put("hour", t.hour).put("minute", t.minute)
                .put("days", JSONArray(t.days.sorted())).put("area", t.area).put("important", t.important)
                .put("every", t.every).put("due", t.due).put("nextAt", t.nextAt).put("pending", t.pending)
                .put("startedAt", t.startedAt).put("postponed", t.postponed).put("flexible", t.flexible),
        )
    }
}).toString()
