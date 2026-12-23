package com.rephus.app.features.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.rephus.app.core.CollapsePanel
import com.rephus.app.core.RephusSheet
import com.rephus.app.core.SheetAction
import com.rephus.app.core.SheetTitle
import com.rephus.app.core.TaskBadge
import com.rephus.app.core.TaskColor
import com.rephus.app.core.TaskIcon
import com.rephus.app.core.dayName
import com.rephus.app.core.taskColor
import com.rephus.app.core.taskIcon
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import com.rephus.app.core.ConfirmSheet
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
import com.rephus.app.core.RephusTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.rephus.app.core.QuietTimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
fun TaskEditScreen(task: Task?, initialTitle: String, initialImportant: Boolean, initialMode: Int = 0, onSave: (Task) -> Unit, onDelete: (Int) -> Unit, onDiscard: () -> Unit) {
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
    var untimed by rememberSaveable { mutableStateOf(task?.untimed ?: false) }
    var duration by rememberSaveable { mutableIntStateOf(task?.durationMin ?: 0) }
    var icon by rememberSaveable { mutableStateOf(task?.icon ?: "") }
    var color by rememberSaveable { mutableStateOf(task?.color ?: "") }
    var pickingIcon by rememberSaveable { mutableStateOf(false) }
    var pickingColor by rememberSaveable { mutableStateOf(false) }
    var mode by rememberSaveable {
        mutableStateOf(
            if (task == null) initialMode else if (task.days.isNotEmpty()) 1 else if (task.every > 0) 2 else 0,
        )
    }
    val time = rememberTimePickerState(task?.hour ?: 12, task?.minute ?: 0, DateFormat.is24HourFormat(LocalContext.current))
    val full = Modifier.fillMaxWidth()

    val dirty = title != (task?.title ?: initialTitle) || step != (task?.firstStep ?: "") ||
        note != (task?.note ?: "") || obstacle != (task?.obstacle ?: "") || plan != (task?.plan ?: "") ||
        area != (task?.area ?: "") || important != (task?.important ?: initialImportant) ||
        days.toSet() != (task?.days ?: emptySet<Int>()) || flexible != (task?.flexible ?: false) ||
        (every.toIntOrNull() ?: 0) != (task?.every ?: 0) || due != (task?.due ?: 0L) || voice != (task?.voice ?: "") ||
        time.hour != (task?.hour ?: 12) || time.minute != (task?.minute ?: 0) ||
        icon != (task?.icon ?: "") || color != (task?.color ?: "") ||
        untimed != (task?.untimed ?: false) || duration != (task?.durationMin ?: 0)
    var asking by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = dirty) { asking = true }
    if (asking) {
        ConfirmSheet(
            title = stringResource(R.string.discard_title),
            text = null,
            confirm = stringResource(R.string.discard),
            cancel = stringResource(R.string.keep_editing),
            onConfirm = onDiscard,
            onDismiss = { asking = false },
        )
    }

    val valid = title.isNotBlank() && step.isNotBlank() && obstacle.isBlank() == plan.isBlank()
    fun save() = onSave(
        Task(task?.id ?: 0, title.trim(), step.trim(), note.trim(), time.hour, time.minute, days.toSet(),
            area = area, important = important, obstacle = obstacle.trim(), plan = plan.trim(),
            flexible = flexible && days.isNotEmpty(),
            every = if (days.isEmpty()) every.toIntOrNull() ?: 0 else 0,
            due = if (days.isEmpty() && every.isEmpty()) due else 0, voice = voice,
            icon = icon, color = color, durationMin = duration, untimed = untimed),
    )
    val tint = taskColor(color).color
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { if (dirty) asking = true else onDiscard() }) { Text("✕", style = MaterialTheme.typography.titleLarge) }
                Text(
                    stringResource(if (task == null) R.string.new_task else R.string.edit_task),
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { if (valid) save() }) {
                    Text(stringResource(R.string.save).uppercase(), color = if (valid) tint else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val shape = RoundedCornerShape(14.dp)
                RephusTextField(title, { title = it }, full, shape = shape, label = { Text(stringResource(R.string.field_title)) })
                RephusTextField(step, { step = it }, full, shape = shape, label = { Text(stringResource(R.string.field_step)) })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LookButton(stringResource(R.string.look_icon), Modifier.weight(1f), { pickingIcon = true }) {
                        val shown = taskIcon(icon)
                        if (shown != null) TaskBadge(shown, taskColor(color), 36.dp)
                        else Text("—", style = MaterialTheme.typography.titleLarge)
                    }
                    LookButton(stringResource(R.string.look_color), Modifier.weight(1f), { pickingColor = true }) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(tint))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SectionLabel(stringResource(R.string.when_label))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.untimed_switch), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.untimed_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(untimed, { untimed = it; if (it) { mode = 0; days = ArrayList(); every = ""; flexible = false } })
                }
                if (!untimed) TimeRow(time)
                SectionLabel(stringResource(R.string.duration_label))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 15, 30, 45, 60, 90).forEach { m ->
                        FilterChip(duration == m, { duration = m }, label = { Text(if (m == 0) "—" else stringResource(R.string.minutes_short, m)) })
                    }
                }
                if (!untimed) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to R.string.mode_once, 1 to R.string.mode_weekdays, 2 to R.string.mode_every).forEach { (m, label) ->
                        FilterChip(
                            mode == m,
                            {
                                mode = m
                                if (m != 1) { days = ArrayList(); flexible = false }
                                if (m != 2) every = ""
                            },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
                when (mode) {
                    1 -> {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            (1..7).forEach { day ->
                                val on = day in days
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .background(if (on) tint else MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable { days = ArrayList(if (on) days - day else days + day) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        dayName(day).take(1).uppercase(),
                                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        // Only repeating tasks: the rule needs several days of the same task.
                        if (days.isNotEmpty()) {
                            FilterChip(flexible, { flexible = !flexible }, label = { Text(stringResource(R.string.flexible)) })
                        }
                    }
                    2 -> RephusTextField(
                        every, { every = it.filter(Char::isDigit).take(3) }, full, shape = shape,
                        label = { Text(stringResource(R.string.field_every)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    else -> DateButton(stringResource(R.string.deadline), due, stringResource(R.string.no_deadline)) { due = it }
                }
                SectionLabel(stringResource(R.string.period_label))
                val period = when (time.hour) { in 0..11 -> 0; in 12..17 -> 1; else -> 2 }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(0, R.string.period_morning, 8), Triple(1, R.string.period_afternoon, 14), Triple(2, R.string.period_night, 19),
                    ).forEach { (p, label, hour) ->
                        FilterChip(period == p, { time.hour = hour; time.minute = 0 }, label = { Text(stringResource(label)) })
                    }
                }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.important), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.important_sub),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(important, { important = it })
                }
                SectionLabel(stringResource(R.string.area_label))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AREAS.forEach { (key, label) ->
                        FilterChip(selected = area == key, onClick = { area = if (area == key) "" else key }, label = { Text(stringResource(label)) })
                    }
                }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp)) {
                CollapsePanel(stringResource(R.string.more_options)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        RephusTextField(note, { note = it }, full, shape = shape, label = { Text(stringResource(R.string.field_note)) })
                        VoiceNoteField(voice) { voice = it }
                        RephusTextField(obstacle, { obstacle = it }, full, shape = shape, label = { Text(stringResource(R.string.field_obstacle)) })
                        RephusTextField(plan, { plan = it }, full, shape = shape, label = { Text(stringResource(R.string.field_plan)) })
                    }
                }
                }
                if (obstacle.isBlank() != plan.isBlank()) {
                    Text(stringResource(R.string.plan_needs_both), color = MaterialTheme.colorScheme.error)
                }
                Button(enabled = valid, modifier = full, onClick = { save() }) { Text(stringResource(R.string.save)) }
                if (task != null) TextButton(onClick = { onDelete(task.id) }) { Text(stringResource(R.string.delete)) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (pickingColor) {
        RephusSheet(onDismiss = { pickingColor = false }) {
            SheetTitle(stringResource(R.string.look_color))
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                TaskColor.entries.forEach { option ->
                    val on = taskColor(color) == option
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(option.color)
                            .border(if (on) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { closeThen { color = option.key; pickingColor = false } },
                    )
                }
            }
        }
    }
    if (pickingIcon) {
        RephusSheet(onDismiss = { pickingIcon = false }) {
            SheetTitle(stringResource(R.string.look_icon))
            FlowRow(
                Modifier.fillMaxWidth().padding(vertical = 8.dp), maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TaskIcon.entries.forEach { option ->
                    Box(
                        Modifier.clip(CircleShape).clickable { closeThen { icon = option.key; pickingIcon = false } }.padding(4.dp),
                    ) { TaskBadge(option, taskColor(color), 52.dp) }
                }
            }
            if (icon.isNotEmpty()) SheetAction(stringResource(R.string.look_no_icon)) { closeThen { icon = ""; pickingIcon = false } }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun LookButton(label: String, modifier: Modifier, onClick: () -> Unit, preview: @Composable () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { preview() }
        Text(label, style = MaterialTheme.typography.titleSmall)
    }
}

/** The time of day: a rounded row that opens the clock in a bottom sheet, so the keyboard never opens by itself. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRow(state: androidx.compose.material3.TimePickerState) {
    var open by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { open = true }.padding(horizontal = 16.dp, vertical = 14.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.pick_time), style = MaterialTheme.typography.bodyLarge)
        Text(formatTime(context, state.hour, state.minute), style = MaterialTheme.typography.titleLarge)
    }
    if (open) {
        RephusSheet({ open = false }) {
            SheetTitle(stringResource(R.string.pick_time))
            Row(Modifier.fillMaxWidth(), Arrangement.Center) { androidx.compose.material3.TimePicker(state) }
            Button(onClick = { dismiss() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.done_label)) }
        }
    }
}
