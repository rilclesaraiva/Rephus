package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.rephus.app.R

@Composable
fun UpdateNotice(
    version: String,
    url: String,
    onLater: () -> Unit,
    onSnoozeWeek: () -> Unit,
    onSnoozeMonth: () -> Unit,
    onSkip: () -> Unit,
) {
    val uris = LocalUriHandler.current
    var bell by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(stringResource(R.string.update_available, version)) },
        text = {
            Column {
                TextButton(onClick = { bell = !bell }) { Text("🔔 " + stringResource(R.string.remind_options)) }
                if (bell) {
                    TextButton(onClick = onSnoozeWeek) { Text(stringResource(R.string.in_a_week)) }
                    TextButton(onClick = onSnoozeMonth) { Text(stringResource(R.string.in_a_month)) }
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.skip_version)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { uris.openUri(url); onLater() }) { Text(stringResource(R.string.download)) } },
        dismissButton = { TextButton(onClick = onLater) { Text(stringResource(R.string.not_now)) } },
    )
}
