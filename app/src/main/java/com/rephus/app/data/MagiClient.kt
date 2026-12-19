package com.rephus.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException

const val PROVIDER_ANTHROPIC = "anthropic"
const val PROVIDER_OPENAI = "openai"

/** The key stays in this app's private storage on the device; nothing else holds it. */
data class MagiConfig(val provider: String, val baseUrl: String, val model: String, val key: String, val timeoutSec: Int) {
    val ready get() = key.isNotBlank() && model.isNotBlank() && baseUrl.startsWith("https://")
}

fun defaultBase(provider: String) = if (provider == PROVIDER_OPENAI) "https://api.openai.com/v1" else "https://api.anthropic.com"

class MagiConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("magi", Context.MODE_PRIVATE)

    fun load(): MagiConfig {
        val provider = prefs.getString("provider", PROVIDER_ANTHROPIC) ?: PROVIDER_ANTHROPIC
        return MagiConfig(
            provider, prefs.getString("base", null) ?: defaultBase(provider),
            prefs.getString("model", "claude-sonnet-5-5").orEmpty(), prefs.getString("key", "").orEmpty(),
            prefs.getInt("timeout", 90),
        )
    }

    fun save(config: MagiConfig) = prefs.edit().putString("provider", config.provider).putString("base", config.baseUrl)
        .putString("model", config.model).putString("key", config.key).putInt("timeout", config.timeoutSec).apply()
}

/** Messages (Anthropic) or chat/completions (OpenAI-compatible). One call, no retries, no memory. */
class HttpMagiClient(private val config: MagiConfig) : MagiClient {
    override fun ask(prompt: String): String {
        val base = config.baseUrl.trimEnd('/')
        val message = JSONArray().put(JSONObject().put("role", "user").put("content", prompt))
        val anthropic = config.provider == PROVIDER_ANTHROPIC
        val url = if (anthropic) "$base/v1/messages" else "$base/chat/completions"
        val headers = if (anthropic) mapOf("x-api-key" to config.key, "anthropic-version" to "2023-06-01")
        else mapOf("Authorization" to "Bearer ${config.key}")
        val body = JSONObject().put("model", config.model).put("messages", message)
        if (anthropic) body.put("max_tokens", 1024)
        val answer = try {
            httpPost(url, headers, body.toString(), config.timeoutSec * 1000)
        } catch (_: SocketTimeoutException) {
            throw MagiException("timeout")
        } catch (e: Exception) {
            throw MagiException(e.javaClass.simpleName)
        }
        if (answer.code !in 200..299) throw MagiException("HTTP ${answer.code}" + errorText(answer.body))
        return try { textOf(answer.body.orEmpty(), anthropic) } catch (_: Exception) { throw MagiException("unexpected answer") }
    }
}

fun textOf(body: String, anthropic: Boolean): String {
    val json = JSONObject(body)
    return if (anthropic) {
        val parts = json.getJSONArray("content")
        (0 until parts.length()).map { parts.getJSONObject(it) }.first { it.optString("type") == "text" }.getString("text")
    } else {
        json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
    }
}

private fun errorText(body: String?): String =
    runCatching { ": " + JSONObject(body.orEmpty()).getJSONObject("error").getString("message").take(120) }.getOrDefault("")
