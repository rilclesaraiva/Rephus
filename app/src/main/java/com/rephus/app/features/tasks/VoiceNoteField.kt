package com.rephus.app.features.tasks

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.data.VoiceNotes

@Composable
internal fun VoiceNoteField(voice: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    var recording by remember { mutableStateOf(false) }
    fun start() { recording = VoiceNotes.start(context) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) start()
    }
    DisposableEffect(Unit) { onDispose { VoiceNotes.stop(context) } }

    OutlinedButton(onClick = {
        when {
            recording -> {
                VoiceNotes.stop(context)?.let(onChange)
                recording = false
            }
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> start()
            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }) { Text(stringResource(if (recording) R.string.stop_recording else R.string.record_voice)) }
    if (voice.isNotEmpty() && !recording) {
        Row {
            TextButton(onClick = { VoiceNotes.play(context, voice) }) { Text(stringResource(R.string.play_voice)) }
            TextButton(onClick = { onChange("") }) { Text(stringResource(R.string.delete)) }
        }
    }
}
