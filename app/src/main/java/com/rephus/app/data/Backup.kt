package com.rephus.app.data

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Backup file format. A file with a higher number than this came from a newer app and is refused. */
const val BACKUP_FORMAT = 1

/** The person's data and settings: all of it goes in a backup. */
val DATA_PREFS = listOf(
    "tasks_v1", "inbox_v1", "routines", "free_v1", "habits_v1", "water", "weather", "focus", "magi_profile", "log", "settings", "goals_v1", "claude_log", "autonomy",
)

/** Never in a backup (the MAGI key, the server token, update bookkeeping), but "Delete my data" removes them too. */
val PRIVATE_PREFS = listOf("magi", "updates", "claude", "developer_avatar")

private const val VOICE = "files/voice/"
private const val EVENTS = "files/events.jsonl"

/** One stored value with its type, so an Int does not come back as a Long. */
fun encodePrefs(all: Map<String, *>): JSONObject {
    val out = JSONObject()
    all.forEach { (key, value) ->
        val entry = JSONObject()
        when (value) {
            is String -> entry.put("t", "s").put("v", value)
            is Int -> entry.put("t", "i").put("v", value)
            is Long -> entry.put("t", "l").put("v", value)
            is Float -> entry.put("t", "f").put("v", value.toDouble())
            is Boolean -> entry.put("t", "b").put("v", value)
            is Set<*> -> entry.put("t", "set").put("v", JSONArray(value.map { it.toString() }))
            else -> return@forEach
        }
        out.put(key, entry)
    }
    return out
}

fun decodePrefs(json: JSONObject): Map<String, Any> {
    val out = LinkedHashMap<String, Any>()
    json.keys().forEach { key ->
        val entry = json.getJSONObject(key)
        out[key] = when (entry.getString("t")) {
            "s" -> entry.getString("v")
            "i" -> entry.getInt("v")
            "l" -> entry.getLong("v")
            "f" -> entry.getDouble("v").toFloat()
            "b" -> entry.getBoolean("v")
            "set" -> entry.getJSONArray("v").let { array -> (0 until array.length()).map(array::getString).toSet() }
            else -> error("unknown type")
        }
    }
    return out
}

fun backupManifest(version: String, now: Long): String =
    JSONObject().put("app", "rephus").put("format", BACKUP_FORMAT).put("version", version).put("createdAt", now).toString()

/** A Rephus backup of this format or an older one. */
fun manifestOk(text: String): Boolean = runCatching {
    val o = JSONObject(text)
    o.getString("app") == "rephus" && o.getInt("format") in 1..BACKUP_FORMAT
}.getOrDefault(false)

/** Only the names a backup can hold; anything else (such as "../x") means the file is not trusted. */
fun safeEntry(name: String): Boolean = when {
    name == "manifest.json" || name == EVENTS -> true
    name.startsWith("prefs/") && name.endsWith(".json") -> name.removePrefix("prefs/").removeSuffix(".json") in DATA_PREFS
    name.startsWith(VOICE) -> name.removePrefix(VOICE).let { it.isNotEmpty() && '/' !in it && '\\' !in it && ".." !in it }
    else -> false
}

/** What a backup holds once read: the settings by name, and the files unpacked in [dir]. */
class BackupContent(val prefs: Map<String, Map<String, Any>>, val dir: File)

fun writeBackup(out: OutputStream, version: String, now: Long, prefs: Map<String, Map<String, *>>, files: Map<String, File>) {
    ZipOutputStream(out).use { zip ->
        fun entry(name: String, bytes: ByteArray) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(bytes)
            zip.closeEntry()
        }
        entry("manifest.json", backupManifest(version, now).toByteArray())
        prefs.forEach { (name, all) -> entry("prefs/$name.json", encodePrefs(all).toString().toByteArray()) }
        files.forEach { (name, file) -> entry(name, file.readBytes()) }
    }
}

/** Null (and nothing kept) when this is not a trusted Rephus backup. The manifest must come first. */
fun readBackup(input: InputStream, into: File): BackupContent? = try {
    val prefs = LinkedHashMap<String, Map<String, Any>>()
    ZipInputStream(input).use { zip ->
        var first = true
        while (true) {
            val entry = zip.nextEntry ?: break
            val name = entry.name
            if (entry.isDirectory || !safeEntry(name)) return null
            if (first && (name != "manifest.json" || !manifestOk(zip.readBytes().decodeToString()))) return null
            if (first) {
                first = false
                continue
            }
            when {
                name == "manifest.json" -> return null
                name.startsWith("prefs/") -> prefs[name.removePrefix("prefs/").removeSuffix(".json")] =
                    decodePrefs(JSONObject(zip.readBytes().decodeToString()))
                else -> File(into, name).also { it.parentFile?.mkdirs() }.outputStream().use { zip.copyTo(it) }
            }
        }
        if (first) return null
    }
    BackupContent(prefs, into)
} catch (_: Exception) {
    null
}

/** Android side of backup, restore and "delete my data". */
object Backup {
    fun export(context: Context, out: OutputStream, version: String): Boolean = runCatching {
        val prefs = DATA_PREFS.associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE).all }
        val files = LinkedHashMap<String, File>()
        File(context.filesDir, "events.jsonl").takeIf { it.exists() }?.let { files[EVENTS] = it }
        File(context.filesDir, "voice").listFiles()?.filter { it.isFile }?.forEach { files[VOICE + it.name] = it }
        writeBackup(out, version, System.currentTimeMillis(), prefs, files)
    }.isSuccess

    /** False, with nothing changed, when the file is not a valid backup. Call off the main thread. */
    fun restore(context: Context, input: InputStream): Boolean {
        val temp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            val content = readBackup(input, temp) ?: return false
            cancelAlarms(context)
            DATA_PREFS.forEach { name ->
                val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                content.prefs[name]?.forEach { (key, value) ->
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Float -> editor.putFloat(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Set<*> -> editor.putStringSet(key, value.map { it.toString() }.toSet())
                    }
                }
                editor.commit()
            }
            removeFiles(context)
            File(temp, EVENTS).takeIf { it.exists() }?.copyTo(File(context.filesDir, "events.jsonl"), overwrite = true)
            File(temp, VOICE).listFiles()?.forEach { it.copyTo(File(File(context.filesDir, "voice").apply { mkdirs() }, it.name), overwrite = true) }
            return true
        } finally {
            temp.deleteRecursively()
        }
    }

    /** Everything the app stores, including the MAGI key. */
    fun wipe(context: Context) {
        cancelAlarms(context)
        (DATA_PREFS + PRIVATE_PREFS).forEach { context.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }
        removeFiles(context)
        Offline.on = false
        Nudges.schedule(context)
    }

    private fun cancelAlarms(context: Context) = TaskStore(context).all().forEach { Alarms.cancel(context, it.id) }

    private fun removeFiles(context: Context) {
        File(context.filesDir, "events.jsonl").delete()
        File(context.filesDir, "voice").deleteRecursively()
    }

    /** Starts the app again so every screen reads what was just written. */
    fun restart(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}
