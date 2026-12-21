package com.rephus.app.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts a short secret with a key that never leaves the Android keystore. */
private object Vault {
    private const val ALIAS = "rephus_claude"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    fun seal(text: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        return Base64.encodeToString(cipher.iv + cipher.doFinal(text.toByteArray()), Base64.NO_WRAP)
    }

    /** Null when the text is damaged or the key is gone (a new pairing is then needed). */
    fun open(sealed: String): String? = runCatching {
        val bytes = Base64.decode(sealed, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            .apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes, 0, 12)) }
        String(cipher.doFinal(bytes, 12, bytes.size - 12))
    }.getOrNull()
}

/**
 * The phone's link to the Rephus server: pairing, the device token and the sync of the task list.
 * The token lives only here, encrypted, and is never in a backup. Stored under "claude" (a private store).
 */
class ClaudeLink(context: Context) {
    private val prefs = context.getSharedPreferences("claude", Context.MODE_PRIVATE)

    private fun token(): String? = prefs.getString("token", null)?.let { Vault.open(it) }

    val paired: Boolean get() = token() != null

    /** "" when all is well; "pairing", "failed", "expired" or "syncfailed" otherwise. */
    var status: String
        get() = prefs.getString("status", "").orEmpty()
        private set(value) = prefs.edit().putString("status", value).apply()

    var auto: Boolean
        get() = prefs.getBoolean("auto", true)
        set(value) = prefs.edit().putBoolean("auto", value).apply()

    val lastSync: Long get() = prefs.getLong("lastSync", 0)
    val lastCount: Int get() = prefs.getInt("lastCount", 0)

    /** The address to open in the browser, or null when there is no connection allowed. */
    fun beginPair(): String? {
        if (Offline.on) return null
        val verifier = newVerifier()
        prefs.edit().putString("verifier", verifier).putString("status", "pairing").apply()
        return pairUrl(SERVER_URL, challengeOf(verifier))
    }

    /** The browser came back with a link. Blocking: call off the main thread. */
    fun finishPair(link: String) {
        val code = codeFromLink(link) ?: return
        val verifier = prefs.getString("verifier", null)
        if (verifier == null) {
            status = "failed"
            return
        }
        val answer = runCatching {
            httpPost(
                "$SERVER_URL/pair/token", emptyMap(),
                JSONObject().put("code", code).put("verifier", verifier).toString(), 15_000,
            )
        }.getOrNull()
        val token = answer?.takeIf { it.code == 200 }?.body?.let { runCatching { JSONObject(it).getString("token") }.getOrNull() }
        if (token == null) {
            status = "failed"
        } else {
            prefs.edit().putString("token", Vault.seal(token)).remove("verifier").putString("status", "").apply()
        }
    }

    /** Sends the whole list; true when the server took it. Blocking: call off the main thread. */
    fun sync(tasks: List<Task>): Boolean {
        val token = token() ?: return false
        val answer = runCatching {
            httpSend("PUT", "$SERVER_URL/sync", mapOf("Authorization" to "Bearer $token"), syncBody(tasks), 20_000)
        }.getOrNull()
        when {
            answer == null -> status = "syncfailed"
            answer.code == 401 -> {
                prefs.edit().remove("token").putString("status", "expired").apply()
            }
            answer.code != 200 -> status = "syncfailed"
            else -> {
                prefs.edit().putLong("lastSync", System.currentTimeMillis()).putInt("lastCount", tasks.size)
                    .putString("status", "").apply()
                return true
            }
        }
        return false
    }

    /** Forgets the token here and, when there is a connection, tells the server to forget this phone. Blocking. */
    fun unpair() {
        val token = token()
        prefs.edit().clear().apply()
        if (token != null) runCatching { httpSend("DELETE", "$SERVER_URL/device", mapOf("Authorization" to "Bearer $token"), null, 10_000) }
    }

    /** Calls [onChange] on every change; returns how to stop listening. */
    fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    companion object {
        private val handler = Handler(Looper.getMainLooper())

        /** Sends the list a few seconds from now; many changes in a row become one send. */
        fun requestSync(context: Context) {
            val app = context.applicationContext
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({
                val link = ClaudeLink(app)
                if (!link.paired || !link.auto || Offline.on) return@postDelayed
                inBackground({ link.sync(TaskStore(app).all()) }) {}
            }, 4_000)
        }
    }
}
