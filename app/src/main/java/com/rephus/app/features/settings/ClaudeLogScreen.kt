package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.RephusCard
import com.rephus.app.core.formatDate
import com.rephus.app.core.formatTime
import com.rephus.app.data.Applied
import com.rephus.app.data.Autonomy
import com.rephus.app.data.kind
import com.rephus.app.data.ClaudeLog
import com.rephus.app.data.TaskStore
import com.rephus.app.data.undo
import java.time.Instant
import java.time.ZoneId

/** What Claude changed on its own: batches with before and after; each item or a whole batch can be undone. */
@Composable
fun ClaudeLogScreen() {
    val context = LocalContext.current
    val log = remember { ClaudeLog(context) }
    val store = remember { TaskStore(context) }
    var tick by remember { mutableIntStateOf(0) }
    val entries = remember(tick) { log.all().sortedByDescending { it.at } }

    fun undoOne(a: Applied) {
        if (a.status != "applied") return
        Autonomy(context).undone(a.kind())
        val task = store.find(a.taskId)
        if (task == null) { log.mark(a.id, "undone", ""); return }
        val kept = undo(task, a).second
        store.change(a.taskId) { undo(it, a).first }
        log.mark(a.id, "undone", kept.joinToString(", "))
    }

    Page(stringResource(R.string.claude_log_title)) {
        if (entries.isEmpty()) Text(stringResource(R.string.claude_log_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        entries.groupBy { it.batch }.forEach { (_, items) ->
            val first = items.first()
            val day = Instant.ofEpochMilli(first.at).atZone(ZoneId.systemDefault())
            Text(
                formatDate(day.toLocalDate().toEpochDay()) + " " + formatTime(context, day.hour, day.minute),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(first.reason, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            items.forEach { a ->
                RephusCard {
                    Text(a.title, style = MaterialTheme.typography.titleSmall)
                    if (a.before.hour != a.after.hour || a.before.minute != a.after.minute) {
                        Text(formatTime(context, a.before.hour, a.before.minute) + " → " + formatTime(context, a.after.hour, a.after.minute))
                    }
                    if (a.before.due != a.after.due) {
                        Text(stringResource(R.string.deadline) + ": " + (if (a.before.due > 0) formatDate(a.before.due) else "—") + " → " + formatDate(a.after.due))
                    }
                    if (a.before.firstStep != a.after.firstStep) Text(a.before.firstStep.ifBlank { "—" } + " → " + a.after.firstStep)
                    if (a.status == "applied") {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { undoOne(a); tick++ }) { Text(stringResource(R.string.claude_undo_item)) }
                    } else {
                        Text(
                            stringResource(R.string.claude_undone) + if (a.kept.isNotBlank()) " · " + stringResource(R.string.claude_kept, a.kept) else "",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (items.count { it.status == "applied" } > 1) {
                Button(onClick = { items.forEach(::undoOne); tick++ }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.claude_undo_batch)) }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
