package com.rephus.app.features.now

import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.remember
import com.rephus.app.data.EventType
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
import com.rephus.app.core.formatDate
import com.rephus.app.core.formatTime
import java.time.LocalDate
import com.rephus.app.data.Task
import com.rephus.app.data.VoiceNotes
import com.rephus.app.data.currentTask

private val MOODS = listOf("😣", "🙁", "😐", "🙂", "😄")

/** Shows one thing only: what is waiting for an answer, or else what comes next. */
@Composable
fun NowScreen(
    tasks: List<Task>,
    alarmsBlocked: Boolean,
    onFixAlarms: () -> Unit,
    onStart: (Int) -> Unit,
    onFinish: (Int, String) -> Unit,
    onRecord: (EventType, String) -> Unit,
    onResults: () -> Unit,
    restart: Boolean,
    onShowAll: () -> Unit,
    onRoutines: () -> Unit,
    onPostpone: (Int, String) -> Unit,
    onAdd: () -> Unit,
    onList: () -> Unit,
    inboxCount: Int,
    onInbox: () -> Unit,
    onOpenSettings: () -> Unit,
    onKeepMove: (Int) -> Unit,
    onUndoMove: (Int) -> Unit,
    onCare: () -> Unit,
    onDayChanged: (Int) -> Unit,
    tooBig: Task?,
    onEdit: (Int) -> Unit,
    heavyDay: Pair<Int, Int>?,
    onLighten: () -> Unit,
    onDecide: () -> Unit,
    onFocus: () -> Unit,
) {
    val task = currentTask(tasks)
    var postponing by rememberSaveable { mutableStateOf<Int?>(null) }
    var recording by rememberSaveable { mutableStateOf(false) }
    var changing by rememberSaveable { mutableStateOf(false) }
    var keepAll by rememberSaveable { mutableStateOf(false) }
    // When the card changes, ignore taps for a moment: a double tap must not hit the next button.
    val shownAt = remember(task?.id, task?.pending, task?.startedAt) { SystemClock.elapsedRealtime() }
    fun guarded(action: () -> Unit): () -> Unit = {
        if (SystemClock.elapsedRealtime() - shownAt > 700) action()
    }
    // Restart mode: only the first thing, with no past and no future.
    if (restart && task != null && task.startedAt == 0L) {
        Page(stringResource(R.string.restart_title)) {
            Text(task.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(task.firstStep, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(32.dp))
            Button(onClick = guarded { onStart(task.id) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.started))
            }
            TextButton(onClick = onShowAll) { Text(stringResource(R.string.show_all)) }
        }
        return
    }
    Page(stringResource(R.string.now_title)) {
        if (alarmsBlocked) {
            Text(stringResource(R.string.alarms_blocked), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onFixAlarms) { Text(stringResource(R.string.allow)) }
        }
        // The app says what it changed by itself, one change at a time.
        tasks.firstOrNull { it.movedFrom >= 0 && !it.movedSeen }?.let { moved ->
            val context = LocalContext.current
            Text(
                stringResource(
                    if (moved.area == "commute") R.string.moved_notice_late else R.string.moved_notice, moved.title,
                    formatTime(context, moved.movedFrom / 60, moved.movedFrom % 60),
                    formatTime(context, moved.hour, moved.minute),
                ),
            )
            TextButton(onClick = { onKeepMove(moved.id) }) { Text(stringResource(R.string.keep_move)) }
            TextButton(onClick = { onUndoMove(moved.id) }) { Text(stringResource(R.string.undo_move)) }
            Spacer(Modifier.height(24.dp))
        }
        tooBig?.let {
            Text(stringResource(R.string.too_big, it.title))
            TextButton(onClick = { onEdit(it.id) }) { Text(stringResource(R.string.make_smaller)) }
            Spacer(Modifier.height(24.dp))
        }
        if (heavyDay != null && !keepAll) {
            Text(stringResource(R.string.heavy_day, heavyDay.first, heavyDay.second))
            TextButton(onClick = onLighten) { Text(stringResource(R.string.lighten)) }
            TextButton(onClick = { keepAll = true }) { Text(stringResource(R.string.keep_all)) }
            Spacer(Modifier.height(24.dp))
        }
        if (task == null) {
            Text(stringResource(R.string.now_empty))
        } else {
            if (!task.pending && task.startedAt == 0L) {
                val time = DateUtils.formatDateTime(
                    LocalContext.current, task.nextAt,
                    DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE,
                )
                Text(stringResource(R.string.next_at, time))
            }
            Text(task.title, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(12.dp))
            Text(task.firstStep, style = MaterialTheme.typography.headlineMedium)
            if (task.due > 0) {
                val left = task.due - LocalDate.now().toEpochDay()
                Text(
                    if (left >= 0) stringResource(R.string.days_left, left, formatDate(task.due))
                    else stringResource(R.string.overdue, formatDate(task.due)),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (task.plan.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.if_then, task.obstacle, task.plan))
            }
            if (task.note.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.your_note), style = MaterialTheme.typography.titleSmall)
                Text(task.note)
            }
            if (task.voice.isNotEmpty()) {
                val context = LocalContext.current
                OutlinedButton(onClick = { VoiceNotes.play(context, task.voice) }) { Text(stringResource(R.string.play_voice)) }
            }
            if (task.postponed > 0) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.postponed_info, task.postponed, task.lastReason))
            }
            Spacer(Modifier.height(24.dp))
            if (task.startedAt != 0L && !task.pending) {
                Text(stringResource(R.string.how_did_it_go), style = MaterialTheme.typography.titleSmall)
                Button(onClick = guarded { onFinish(task.id, "good") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.finished_good))
                }
                OutlinedButton(onClick = guarded { onFinish(task.id, "ok") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.finished_ok))
                }
                OutlinedButton(onClick = guarded { onFinish(task.id, "stopped") }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.finished_stopped))
                }
                if (task.due > 0) {
                    TextButton(onClick = guarded { onFinish(task.id, "done") }) { Text(stringResource(R.string.all_done)) }
                }
            } else {
                Button(onClick = guarded { onStart(task.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.started))
                }
                if (task.pending) {
                    OutlinedButton(onClick = guarded { postponing = task.id }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.postpone))
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.new_task)) }
        TextButton(onClick = { recording = true }) { Text(stringResource(R.string.record_now)) }
        TextButton(onClick = { changing = true }) { Text(stringResource(R.string.day_changed)) }
        TextButton(onClick = onDecide) { Text(stringResource(R.string.decide)) }
        TextButton(onClick = onFocus) { Text(stringResource(R.string.focus_title)) }
        TextButton(onClick = onCare) { Text(stringResource(R.string.care)) }
        TextButton(onClick = onResults) { Text(stringResource(R.string.results)) }
        TextButton(onClick = onRoutines) { Text(stringResource(R.string.routines)) }
        TextButton(onClick = onInbox) { Text(stringResource(R.string.inbox_count, inboxCount)) }
        TextButton(onClick = onList) { Text(stringResource(R.string.all_tasks)) }
        TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.settings_title)) }
    }
    if (recording) {
        fun record(type: EventType, value: String = "") {
            onRecord(type, value)
            recording = false
        }
        AlertDialog(
            onDismissRequest = { recording = false },
            title = { Text(stringResource(R.string.how_are_you)) },
            text = {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MOODS.forEachIndexed { i, face ->
                            Text(
                                face,
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.clickable { record(EventType.MOOD, "${i + 1}") }.padding(4.dp),
                            )
                        }
                    }
                    TextButton(onClick = { record(EventType.WOKE) }) { Text(stringResource(R.string.woke_up)) }
                    TextButton(onClick = { record(EventType.LEFT) }) { Text(stringResource(R.string.left_home)) }
                    TextButton(onClick = { record(EventType.ARRIVED) }) { Text(stringResource(R.string.arrived)) }
                }
            },
            confirmButton = { TextButton(onClick = { recording = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (changing) {
        AlertDialog(
            onDismissRequest = { changing = false },
            title = { Text(stringResource(R.string.day_changed)) },
            text = {
                Column {
                    Text(stringResource(R.string.day_changed_hint))
                    listOf(1 to R.string.later_1, 3 to R.string.later_3, 0 to R.string.tomorrow).forEach { (hours, label) ->
                        TextButton(onClick = { onDayChanged(hours); changing = false }) { Text(stringResource(label)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { changing = false }) { Text(stringResource(R.string.cancel)) } },
        )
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
