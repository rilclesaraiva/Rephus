package com.rephus.app.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/** Recorded notes to oneself, kept in the app's private files. */
object VoiceNotes {
    private var recorder: MediaRecorder? = null
    private var recording = ""
    private var player: MediaPlayer? = null

    private fun folder(context: Context) = File(context.filesDir, "voice").apply { mkdirs() }

    /** False when the microphone could not be used. Needs the RECORD_AUDIO permission. */
    fun start(context: Context): Boolean {
        stop(context)
        val name = "${System.currentTimeMillis()}.m4a"
        @Suppress("DEPRECATION")
        val media = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
        return runCatching {
            media.setAudioSource(MediaRecorder.AudioSource.MIC)
            media.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            media.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            media.setOutputFile(File(folder(context), name).path)
            media.setMaxDuration(60_000)
            media.prepare()
            media.start()
            recorder = media
            recording = name
        }.onFailure { media.release() }.isSuccess
    }

    /** The file name of what was recorded, or null if there is nothing usable. */
    fun stop(context: Context): String? {
        val media = recorder ?: return null
        recorder = null
        // Stopping right after starting throws; the empty file is then removed.
        val ok = runCatching { media.stop() }.isSuccess
        media.release()
        if (!ok) File(folder(context), recording).delete()
        return recording.takeIf { ok }
    }

    fun play(context: Context, name: String) {
        player?.release()
        player = runCatching {
            MediaPlayer().apply {
                setDataSource(File(folder(context), name).path)
                prepare()
                start()
            }
        }.getOrNull()
    }

    /** Removes recordings no task refers to. */
    fun prune(context: Context, used: Set<String>) {
        folder(context).listFiles()?.filter { it.name !in used && it.name != recording.takeIf { recorder != null } }
            ?.forEach { it.delete() }
    }
}
