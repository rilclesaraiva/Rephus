package com.rephus.app.features.now

import androidx.compose.foundation.layout.width
import com.rephus.app.core.TaskBadge
import com.rephus.app.core.taskColor
import com.rephus.app.core.taskIcon
import android.os.SystemClock
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import com.rephus.app.core.PillChip
import com.rephus.app.core.RephusCard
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
import com.rephus.app.core.RephusSheet
import com.rephus.app.core.SheetAction
import com.rephus.app.core.SheetTitle
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import com.rephus.app.core.RephusTextField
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
    restart: Boolean,
    onShowAll: () -> Unit,
    onPostpone: (Int, String) -> Unit,
    onKeepMove: (Int) -> Unit,
    onUndoMove: (Int) -> Unit,
    onDayChanged: (Int) -> Unit,
    tooBig: Task?,
    onEdit: (Int) -> Unit,
    onOpen: (Int) -> Unit = {},
    heavyDay: Pair<Int, Int>?,
    onLighten: () -> Unit,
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
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip(stringResource(R.string.record_now), { recording = true })
            PillChip(stringResource(R.string.day_changed), { changing = true })
            PillChip(stringResource(R.string.woke_up), { onRecord(EventType.WOKE, "") })
        }
        Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(16.dp))
        }
        tooBig?.let {
            Text(stringResource(R.string.too_big, it.title))
            TextButton(onClick = { onEdit(it.id) }) { Text(stringResource(R.string.make_smaller)) }
            Spacer(Modifier.height(16.dp))
        }
        if (heavyDay != null && !keepAll) {
            Text(stringResource(R.string.heavy_day, heavyDay.first, heavyDay.second))
            TextButton(onClick = onLighten) { Text(stringResource(R.string.lighten)) }
            TextButton(onClick = { keepAll = true }) { Text(stringResource(R.string.keep_all)) }
            Spacer(Modifier.height(16.dp))
        }
        if (task == null) {
            Text(stringResource(R.string.now_empty))
        } else {
            val context = LocalContext.current
            RephusCard(Modifier.clickable { onOpen(task.id) }) {
                val when_ = if (!task.pending && task.startedAt == 0L) {
                    stringResource(
                        R.string.next_at,
                        DateUtils.formatDateTime(
                            context, task.nextAt,
                            DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE,
                        ),
                    )
                } else formatTime(context, task.hour, task.minute)
                val area = areaLabel(task.area)?.let { " · ${stringResource(it)}" } ?: ""
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    taskIcon(task.icon)?.let {
                        TaskBadge(it, taskColor(task.color), 32.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(when_ + area, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(4.dp))
                Text(task.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.first_step_label),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                )
                Text(task.firstStep, style = MaterialTheme.typography.headlineMedium)
                if (task.due > 0) {
                    val left = task.due - LocalDate.now().toEpochDay()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (left >= 0) stringResource(R.string.days_left, left, formatDate(task.due))
                        else stringResource(R.string.overdue, formatDate(task.due)),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (task.plan.isNotBlank() || task.note.isNotBlank() || task.postponed > 0) {
                    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
                if (task.plan.isNotBlank()) Text(stringResource(R.string.if_then, task.obstacle, task.plan))
                if (task.note.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.your_note), style = MaterialTheme.typography.titleSmall)
                    Text(task.note)
                }
                if (task.voice.isNotEmpty()) {
                    OutlinedButton(onClick = { VoiceNotes.play(context, task.voice) }) { Text(stringResource(R.string.play_voice)) }
                }
                if (task.postponed > 0) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.postponed_info, task.postponed, task.lastReason),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            if (task.startedAt != 0L && !task.pending) {
                // A task with a deadline comes back tomorrow until it is all done, so "all done" leads.
                if (task.due > 0) {
                    Button(onClick = guarded { onFinish(task.id, "done") }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.all_done))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    stringResource(if (task.due > 0) R.string.how_did_it_go_today else R.string.how_did_it_go),
                    style = MaterialTheme.typography.titleSmall,
                )
                val rate: @Composable (String, Int, Boolean) -> Unit = { rating, label, lead ->
                    if (lead) {
                        Button(onClick = guarded { onFinish(task.id, rating) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
                    } else {
                        OutlinedButton(onClick = guarded { onFinish(task.id, rating) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
                    }
                }
                rate("good", R.string.finished_good, task.due == 0L)
                rate("ok", R.string.finished_ok, false)
                rate("stopped", R.string.finished_stopped, false)
            } else {
                Button(onClick = guarded { onStart(task.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.started))
                }
                if (task.pending) {
                    OutlinedButton(onClick = guarded { postponing = task.id }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.postpone_15))
                    }
                }
            }
            tasks.filter { it.id != task.id && it.nextAt > 0 }.minByOrNull { it.nextAt }?.let { next ->
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.after_next, next.title, formatTime(context, next.hour, next.minute)),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(88.dp))
    }
    if (recording) {
        RephusSheet(onDismiss = { recording = false }) {
            SheetTitle(stringResource(R.string.how_are_you))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MOODS.forEachIndexed { i, face ->
                    Text(
                        face,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.clickable { closeThen { onRecord(EventType.MOOD, "${i + 1}"); recording = false } }.padding(4.dp),
                    )
                }
            }
            SheetAction(stringResource(R.string.woke_up)) { closeThen { onRecord(EventType.WOKE, ""); recording = false } }
            SheetAction(stringResource(R.string.left_home)) { closeThen { onRecord(EventType.LEFT, ""); recording = false } }
            SheetAction(stringResource(R.string.arrived)) { closeThen { onRecord(EventType.ARRIVED, ""); recording = false } }
        }
    }
    if (changing) {
        RephusSheet(onDismiss = { changing = false }) {
            SheetTitle(stringResource(R.string.day_changed))
            Text(stringResource(R.string.day_changed_hint), modifier = Modifier.padding(bottom = 8.dp))
            listOf(1 to R.string.later_1, 3 to R.string.later_3, 0 to R.string.tomorrow).forEach { (hours, label) ->
                SheetAction(stringResource(label)) { closeThen { onDayChanged(hours); changing = false } }
            }
        }
    }
    postponing?.let { id ->
        var reason by rememberSaveable { mutableStateOf("") }
        RephusSheet(onDismiss = { postponing = null }) {
            SheetTitle(stringResource(R.string.why_postpone))
            RephusTextField(reason, { reason = it }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = reason.isNotBlank(),
                onClick = { closeThen { onPostpone(id, reason.trim()); postponing = null } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.postpone_15)) }
        }
    }
}

private fun areaLabel(area: String): Int? = when (area) {
    "personal" -> R.string.area_personal
    "home" -> R.string.area_home
    "work" -> R.string.area_work
    "study" -> R.string.area_study
    else -> null
}
