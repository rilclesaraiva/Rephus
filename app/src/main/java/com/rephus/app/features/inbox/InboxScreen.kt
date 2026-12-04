package com.rephus.app.features.inbox

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page

/** Capture first, decide later: one item at a time, by importance and urgency. */
@Composable
fun InboxScreen(
    items: List<String>,
    onCapture: (String) -> Unit,
    onRemove: (String) -> Unit,
    onSchedule: (String, Boolean) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    Page(stringResource(R.string.inbox)) {
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.capture_hint)) })
        Button(enabled = text.isNotBlank(), onClick = { onCapture(text.trim()); text = "" }) {
            Text(stringResource(R.string.capture))
        }
        val item = items.firstOrNull() ?: return@Page
        var important by rememberSaveable(item) { mutableStateOf(false) }
        var urgent by rememberSaveable(item) { mutableStateOf(false) }
        Spacer(Modifier.height(32.dp))
        Text(item, style = MaterialTheme.typography.headlineSmall)
        Row {
            FilterChip(important, { important = !important }, label = { Text(stringResource(R.string.important)) }, modifier = Modifier.padding(end = 8.dp))
            FilterChip(urgent, { urgent = !urgent }, label = { Text(stringResource(R.string.urgent)) })
        }
        Text(
            stringResource(
                when {
                    important && urgent -> R.string.advice_do
                    important -> R.string.advice_plan
                    urgent -> R.string.advice_small
                    else -> R.string.advice_drop
                },
            ),
        )
        Button(onClick = { onSchedule(item, important) }) { Text(stringResource(R.string.make_task)) }
        TextButton(onClick = { onRemove(item) }) { Text(stringResource(R.string.delete)) }
    }
}
