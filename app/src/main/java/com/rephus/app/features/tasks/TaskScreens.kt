package com.rephus.app.features.tasks

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.DateButton
import com.rephus.app.core.DayChips
import com.rephus.app.core.formatTime
import com.rephus.app.core.Page
import com.rephus.app.data.Task

private val AREAS = listOf(
    "personal" to R.string.area_personal, "home" to R.string.area_home,
    "work" to R.string.area_work, "study" to R.string.area_study,
)

@Composable
fun TaskListScreen(tasks: List<Task>, onEdit: (Int) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    Page(stringResource(R.string.all_tasks)) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow {
            AREAS.forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = if (filter == key) "" else key },
                    label = { Text(stringResource(label)) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        if (tasks.isEmpty()) Text(stringResource(R.string.now_empty))
        tasks.filter { filter.isEmpty() || it.area == filter }.sortedWith(compareBy({ it.hour }, { it.minute })).forEach {
            ListItem(
                headlineContent = { Text(it.title) },
                supportingContent = {
                    val interval = if (it.every > 0) stringResource(R.string.every_days, it.every) + " · " else ""
                    Text("${formatTime(context, it.hour, it.minute)} · $interval${it.firstStep}")
                },
                modifier = Modifier.clickable { onEdit(it.id) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditScreen(task: Task?, initialTitle: String, initialImportant: Boolean, onSave: (Task) -> Unit, onDelete: (Int) -> Unit, onDiscard: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(task?.title ?: initialTitle) }
    var step by rememberSaveable { mutableStateOf(task?.firstStep ?: "") }
    var note by rememberSaveable { mutableStateOf(task?.note ?: "") }
    var obstacle by rememberSaveable { mutableStateOf(task?.obstacle ?: "") }
    var plan by rememberSaveable { mutableStateOf(task?.plan ?: "") }
    var area by rememberSaveable { mutableStateOf(task?.area ?: "") }
    var important by rememberSaveable { mutableStateOf(task?.important ?: initialImportant) }
    var days by rememberSaveable { mutableStateOf(ArrayList(task?.days ?: emptySet())) }
    var flexible by rememberSaveable { mutableStateOf(task?.flexible ?: false) }
    var every by rememberSaveable { mutableStateOf(task?.every?.takeIf { it > 0 }?.toString() ?: "") }
    var due by rememberSaveable { mutableStateOf(task?.due ?: 0L) }
    var voice by rememberSaveable { mutableStateOf(task?.voice ?: "") }
    val time = rememberTimePickerState(task?.hour ?: 12, task?.minute ?: 0, DateFormat.is24HourFormat(LocalContext.current))
    val full = Modifier.fillMaxWidth()

    val dirty = title != (task?.title ?: initialTitle) || step != (task?.firstStep ?: "") ||
        note != (task?.note ?: "") || obstacle != (task?.obstacle ?: "") || plan != (task?.plan ?: "") ||
        area != (task?.area ?: "") || important != (task?.important ?: initialImportant) ||
        days.toSet() != (task?.days ?: emptySet<Int>()) || flexible != (task?.flexible ?: false) ||
        (every.toIntOrNull() ?: 0) != (task?.every ?: 0) || due != (task?.due ?: 0L) || voice != (task?.voice ?: "") ||
        time.hour != (task?.hour ?: 12) || time.minute != (task?.minute ?: 0)
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = dirty) { asking = true }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.discard_title)) },
            confirmButton = { TextButton(onClick = onDiscard) { Text(stringResource(R.string.discard)) } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.keep_editing)) } },
        )
    }

    Page(stringResource(if (task == null) R.string.new_task else R.string.edit_task)) {
        OutlinedTextField(title, { title = it }, full, label = { Text(stringResource(R.string.field_title)) })
        OutlinedTextField(step, { step = it }, full, label = { Text(stringResource(R.string.field_step)) })
        OutlinedTextField(note, { note = it }, full, label = { Text(stringResource(R.string.field_note)) })
        VoiceNoteField(voice) { voice = it }
        OutlinedTextField(obstacle, { obstacle = it }, full, label = { Text(stringResource(R.string.field_obstacle)) })
        OutlinedTextField(plan, { plan = it }, full, label = { Text(stringResource(R.string.field_plan)) })
        FlowRow {
            AREAS.forEach { (key, label) ->
                FilterChip(
                    selected = area == key,
                    onClick = { area = if (area == key) "" else key },
                    label = { Text(stringResource(label)) },
                    modifier = Modifier.padding(end = 8.dp),
                )
            }
        }
        FilterChip(important, { important = !important }, label = { Text(stringResource(R.string.important)) })
        Spacer(Modifier.height(16.dp))
        TimeInput(time)
        Text(stringResource(R.string.repeat_hint))
        DayChips(days) { day -> days = ArrayList(if (day in days) days - day else days + day) }
        // Only repeating tasks: the rule needs several days of the same task.
        if (days.isNotEmpty()) {
            FilterChip(flexible, { flexible = !flexible }, label = { Text(stringResource(R.string.flexible)) })
        } else {
            OutlinedTextField(
                every, { every = it.filter(Char::isDigit).take(3) }, full,
                label = { Text(stringResource(R.string.field_every)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (every.isEmpty()) {
                DateButton(stringResource(R.string.deadline), due, stringResource(R.string.no_deadline)) { due = it }
            }
        }
        Button(
            enabled = title.isNotBlank() && step.isNotBlank() && obstacle.isBlank() == plan.isBlank(),
            modifier = full,
            onClick = {
                onSave(Task(task?.id ?: 0, title.trim(), step.trim(), note.trim(), time.hour, time.minute, days.toSet(),
                    area = area, important = important, obstacle = obstacle.trim(), plan = plan.trim(),
                    flexible = flexible && days.isNotEmpty(),
                    every = if (days.isEmpty()) every.toIntOrNull() ?: 0 else 0,
                    due = if (days.isEmpty() && every.isEmpty()) due else 0, voice = voice))
            },
        ) { Text(stringResource(R.string.save)) }
        if (task != null) TextButton(onClick = { onDelete(task.id) }) { Text(stringResource(R.string.delete)) }
    }
}
