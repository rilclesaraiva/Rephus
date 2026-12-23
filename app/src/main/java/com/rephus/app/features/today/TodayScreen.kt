package com.rephus.app.features.today

import com.rephus.app.core.TaskBadge
import com.rephus.app.core.taskColor
import com.rephus.app.core.taskIcon
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.dayName
import com.rephus.app.core.formatTime
import com.rephus.app.data.Event
import com.rephus.app.data.Task
import com.rephus.app.data.doneOn
import com.rephus.app.data.isLate
import com.rephus.app.data.occursOn
import com.rephus.app.data.weekOf
import java.time.LocalDate
import java.time.ZoneId

private val Green = Color(0xFF4CAF50)

/** What is late, what is for the chosen day and what is already done, with the week above. */
@Composable
fun TodayScreen(tasks: List<Task>, events: List<Event>, onMove: (Task, Int, Int, Int) -> Unit = { _, _, _, _ -> }, onEdit: (Int) -> Unit) {
    var line by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    var picked by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val day = LocalDate.ofEpochDay(picked)
    val late = tasks.filter { !it.untimed && it.isLate(today) }.sortedBy { it.nextAt }
    val untimed = tasks.filter { it.untimed }
    val onDay = tasks.filter { !it.untimed && it.occursOn(day, today, zone) }.sortedWith(compareBy({ it.hour }, { it.minute }))
    val done = doneOn(events, today)
    Page(stringResource(R.string.today_title)) {
        Text(
            stringResource(R.string.today_count, onDay.size, late.size),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekOf(today).forEach { date ->
                val selected = date == day
                Column(
                    Modifier.clip(CircleShape).clickable { picked = date.toEpochDay() }.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(dayName(date.dayOfWeek.value).take(1).uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(
                        Modifier.padding(top = 4.dp).size(36.dp).clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    val has = tasks.any { it.occursOn(date, today, zone) } || (date == today && late.isNotEmpty())
                    Box(
                        Modifier.padding(top = 4.dp).size(5.dp).clip(CircleShape)
                            .background(if (has) MaterialTheme.colorScheme.primary else Color.Transparent),
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (late.isNotEmpty()) {
            GroupTitle(stringResource(R.string.late_group), MaterialTheme.colorScheme.primary)
            late.forEach { TaskRow(it, late = true, onEdit) }
        }
        GroupTitle(if (day == today) stringResource(R.string.today_group) else com.rephus.app.core.formatDate(day.toEpochDay()))
        if (onDay.isEmpty()) {
            Text(stringResource(R.string.nothing_today), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
        }
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!line, { line = false }, label = { Text(stringResource(R.string.view_list)) })
            FilterChip(line, { line = true }, label = { Text(stringResource(R.string.view_line)) })
        }
        if (line) {
            val nowMinute = if (day == today) java.time.LocalTime.now().let { it.hour * 60 + it.minute } else null
            DayTimeline(onDay, nowMinute, onEdit, onMove)
        } else onDay.forEach { TaskRow(it, late = false, onEdit) }
        if (untimed.isNotEmpty()) {
            Text(stringResource(R.string.untimed_box), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
            untimed.forEach { TaskRow(it, late = false, onEdit) }
        }
        if (done.isNotEmpty()) {
            GroupTitle(stringResource(R.string.done_today), Green)
            done.forEach { event ->
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(22.dp)) {
                        val w = size.width
                        drawCircle(Green)
                        drawLine(Color.White, Offset(w * 0.28f, w * 0.52f), Offset(w * 0.45f, w * 0.68f), w * 0.1f, StrokeCap.Round)
                        drawLine(Color.White, Offset(w * 0.45f, w * 0.68f), Offset(w * 0.74f, w * 0.34f), w * 0.1f, StrokeCap.Round)
                    }
                    Text(
                        event.title, Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodyLarge,
                        textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        Spacer(Modifier.height(88.dp))
    }
}

@Composable
private fun GroupTitle(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
private fun TaskRow(task: Task, late: Boolean, onEdit: (Int) -> Unit) {
    val context = LocalContext.current
    val color = if (late) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().clickable { onEdit(task.id) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shown = taskIcon(task.icon)
        if (shown != null) {
            TaskBadge(shown, taskColor(task.color), 28.dp)
        } else {
            val ring = if (task.color.isEmpty() || late) color else taskColor(task.color).color
            Canvas(Modifier.size(22.dp)) {
                drawCircle(ring, radius = size.width / 2 - 1.5f, style = Stroke(width = 3f))
            }
        }
        Column(Modifier.padding(start = 14.dp)) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge)
            val time = formatTime(context, task.hour, task.minute)
            val extra = when {
                task.movedFrom >= 0 -> stringResource(R.string.moved_from, formatTime(context, task.movedFrom / 60, task.movedFrom % 60))
                task.days.size == 7 -> stringResource(R.string.repeats_daily)
                task.every > 0 -> stringResource(R.string.every_days, task.every)
                task.firstStep.isNotBlank() -> stringResource(R.string.step_set)
                else -> ""
            }
            Text(
                if (extra.isEmpty()) time else "$time · $extra",
                style = MaterialTheme.typography.bodySmall, color = color,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
