package com.rephus.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val sample = linkedMapOf<String, Any>(
        "text" to "olá", "int" to 7, "long" to 1_700_000_000_000L, "float" to 1.5f, "flag" to true, "set" to setOf("a", "b"),
    )

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { z ->
            entries.forEach { (name, text) -> z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry() }
        }
        return bytes.toByteArray()
    }

    private val manifest = backupManifest("0.1.0", 1L)

    @Test
    fun everyKindOfValueSurvivesTheTrip() {
        assertEquals(sample, decodePrefs(JSONObject(encodePrefs(sample).toString())))
    }

    @Test
    fun anIntStaysAnIntAndALongStaysALong() {
        val back = decodePrefs(JSONObject(encodePrefs(sample).toString()))
        assertTrue(back["int"] is Int)
        assertTrue(back["long"] is Long)
    }

    @Test
    fun onlyRephusBackupsOfThisOrAnOlderFormatAreAccepted() {
        assertTrue(manifestOk(manifest))
        assertFalse(manifestOk("""{"app":"other","format":1}"""))
        assertFalse(manifestOk("""{"app":"rephus","format":${BACKUP_FORMAT + 1}}"""))
        assertFalse(manifestOk("""{"app":"rephus","format":0}"""))
        assertFalse(manifestOk("not json"))
    }

    @Test
    fun entryNamesAreCheckedSoNothingEscapesTheFolder() {
        assertTrue(safeEntry("manifest.json"))
        assertTrue(safeEntry("prefs/tasks_v1.json"))
        assertTrue(safeEntry("files/events.jsonl"))
        assertTrue(safeEntry("files/voice/123.m4a"))
        assertFalse(safeEntry("../evil"))
        assertFalse(safeEntry("files/voice/../../evil"))
        assertFalse(safeEntry("files/voice/a/b.m4a"))
        assertFalse(safeEntry("prefs/magi.json")) // the MAGI key is never restored
        assertFalse(safeEntry("prefs/updates.json"))
        assertFalse(safeEntry("/etc/passwd"))
    }

    @Test
    fun aBackupWrittenIsReadBackWithItsFiles() {
        val events = folder.newFile("events.jsonl").apply { writeText("line\n") }
        val voice = folder.newFile("1.m4a").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val out = ByteArrayOutputStream()
        writeBackup(out, "0.1.0", 5L, mapOf("tasks_v1" to sample, "water" to mapOf("on" to true)),
            mapOf("files/events.jsonl" to events, "files/voice/1.m4a" to voice))
        val into = folder.newFolder("restore")
        val content = readBackup(ByteArrayInputStream(out.toByteArray()), into)
        assertNotNull(content)
        assertEquals(sample, content!!.prefs["tasks_v1"])
        assertEquals(mapOf<String, Any>("on" to true), content.prefs["water"])
        assertEquals("line\n", java.io.File(into, "files/events.jsonl").readText())
        assertEquals(listOf<Byte>(1, 2, 3), java.io.File(into, "files/voice/1.m4a").readBytes().toList())
    }

    @Test
    fun aFileOfAnotherAppIsRefused() {
        val other = zip("manifest.json" to """{"app":"x","format":1}""")
        assertNull(readBackup(ByteArrayInputStream(other), folder.newFolder("a")))
    }

    @Test
    fun theManifestMustComeFirst() {
        val late = zip("prefs/water.json" to "{}", "manifest.json" to manifest)
        assertNull(readBackup(ByteArrayInputStream(late), folder.newFolder("b")))
    }

    @Test
    fun anUnsafeEntryRejectsTheWholeFile() {
        val bad = zip("manifest.json" to manifest, "prefs/water.json" to "{}", "../evil.txt" to "x")
        assertNull(readBackup(ByteArrayInputStream(bad), folder.newFolder("c")))
    }

    @Test
    fun garbageIsRefusedInsteadOfCrashing() {
        assertNull(readBackup(ByteArrayInputStream(byteArrayOf(1, 2, 3)), folder.newFolder("d")))
        assertNull(readBackup(ByteArrayInputStream(ByteArray(0)), folder.newFolder("e")))
        val broken = zip("manifest.json" to manifest, "prefs/water.json" to "{ not json")
        assertNull(readBackup(ByteArrayInputStream(broken), folder.newFolder("f")))
    }

    @Test
    fun offlineModeStopsEveryRequestBeforeItStarts() {
        Offline.on = true
        try {
            assertNull(httpGet("https://example.com"))
            val thrown = runCatching { httpPost("https://example.com", emptyMap(), "{}", 1000) }.exceptionOrNull()
            assertTrue(thrown is java.io.IOException)
        } finally {
            Offline.on = false
        }
    }
}
