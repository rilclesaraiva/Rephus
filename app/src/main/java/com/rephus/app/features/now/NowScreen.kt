package com.rephus.app.features.now

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.data.Task
import com.rephus.app.data.currentTask

/** Shows one thing only: what is waiting for an answer, or else what comes next. */
@Composable
fun NowScreen(
    tasks: List<Task>,
    alarmsBlocked: Boolean,
    onFixAlarms: () -> Unit,
    onStart: (Int) -> Unit,
    onPostpone: (Int, String) -> Unit,
    onAdd: () -> Unit,
    onList: () -> Unit,
    inboxCount: Int,
    onInbox: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val task = currentTask(tasks)
    var postponing by rememberSaveable { mutableStateOf<Int?>(null) }
    Page(stringResource(R.string.now_title)) {
        if (alarmsBlocked) {
            Text(stringResource(R.string.alarms_blocked), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onFixAlarms) { Text(stringResource(R.string.allow)) }
        }
        if (task == null) {
            Text(stringResource(R.string.now_empty))
        } else {
            if (!task.pending) {
                val time = DateUtils.formatDateTime(
                    LocalContext.current, task.nextAt,
                    DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY,
                )
                Text(stringResource(R.string.next_at, time))
            }
            Text(task.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(task.firstStep, style = MaterialTheme.typography.headlineMedium)
            if (task.plan.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.if_then, task.obstacle, task.plan))
            }
            if (task.note.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.your_note), style = MaterialTheme.typography.titleSmall)
                Text(task.note)
            }
            if (task.postponed > 0) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.postponed_info, task.postponed, task.lastReason))
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onStart(task.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.started))
            }
            if (task.pending) {
                OutlinedButton(onClick = { postponing = task.id }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.postpone))
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.new_task)) }
        TextButton(onClick = onInbox) { Text(stringResource(R.string.inbox_count, inboxCount)) }
        TextButton(onClick = onList) { Text(stringResource(R.string.all_tasks)) }
        TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.settings_title)) }
    }
    postponing?.let { id ->
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { postponing = null },
            title = { Text(stringResource(R.string.why_postpone)) },
            text = { OutlinedTextField(reason, { reason = it }) },
            confirmButton = {
                TextButton(enabled = reason.isNotBlank(), onClick = { onPostpone(id, reason.trim()); postponing = null }) {
                    Text(stringResource(R.string.postpone_15))
                }
            },
            dismissButton = { TextButton(onClick = { postponing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
