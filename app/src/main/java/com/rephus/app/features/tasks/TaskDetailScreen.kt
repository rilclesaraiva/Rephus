package com.rephus.app.features.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.RephusCard
import com.rephus.app.core.dayName
import com.rephus.app.core.formatDate
import com.rephus.app.core.formatTime
import com.rephus.app.data.Task
import java.time.LocalDate

/** Everything about one task, read only; "Edit" opens the form. */
@Composable
fun TaskDetailScreen(task: Task?, onDone: (Int) -> Unit = {}, onEdit: (Int) -> Unit) {
    val context = LocalContext.current
    if (task == null) {
        Page(stringResource(R.string.detail_gone)) {}
        return
    }
    Page(task.title) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Block(stringResource(R.string.first_step_label), task.firstStep)
            val repeat = when {
                task.days.isNotEmpty() -> task.days.sorted().joinToString(", ") { dayName(it) }
                task.every > 0 -> stringResource(R.string.every_days, task.every)
                else -> stringResource(R.string.mode_once)
            }
            Block(stringResource(R.string.when_label), "${formatTime(context, task.hour, task.minute)} · $repeat")
            if (task.due > 0) {
                val left = task.due - LocalDate.now().toEpochDay()
                Block(
                    stringResource(R.string.detail_deadline),
                    if (left >= 0) stringResource(R.string.days_left, left, formatDate(task.due))
                    else stringResource(R.string.overdue, formatDate(task.due)),
                )
            }
            if (task.postponed > 0) Block(stringResource(R.string.detail_history), stringResource(R.string.postponed_info, task.postponed, task.lastReason))
            if (task.note.isNotBlank()) Block(stringResource(R.string.your_note), task.note)
            if (task.plan.isNotBlank()) Block(stringResource(R.string.detail_plan), stringResource(R.string.if_then, task.obstacle, task.plan))
            Spacer(Modifier.height(6.dp))
            if (task.untimed) {
                Button(onClick = { onDone(task.id) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.detail_done)) }
                androidx.compose.material3.OutlinedButton(onClick = { onEdit(task.id) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.detail_pick_time)) }
            } else {
                Button(onClick = { onEdit(task.id) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.detail_edit)) }
            }
        }
    }
}

@Composable
private fun Block(label: String, text: String) {
    RephusCard {
        Row { Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Spacer(Modifier.width(0.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
