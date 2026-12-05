package com.rephus.app.features.results

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.data.Event
import com.rephus.app.data.EventType
import com.rephus.app.data.averageMinute
import com.rephus.app.data.startsPerDay
import com.rephus.app.data.week
import com.rephus.app.data.weeklyAverage
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val MOODS = listOf("😣", "🙁", "😐", "🙂", "😄")
private const val WEEKS = 17

@Composable
fun ResultsScreen(events: List<Event>, onClear: () -> Unit, onMood: (LocalDate, Int) -> Unit) {
    val today = LocalDate.now()
    val starts = remember(events) { startsPerDay(events) }
    var selected by remember { mutableStateOf(today) }
    var asking by remember { mutableStateOf(false) }
    val color = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

    Page(stringResource(R.string.results)) {
        val now = remember(events) { week(events, today) }
        val before = remember(events) { week(events, today.minusDays(7)) }
        Text(stringResource(R.string.week_title), style = MaterialTheme.typography.titleMedium)
        listOf(
            R.string.week_starts to (now.starts to before.starts),
            R.string.week_finishes to (now.finishes to before.finishes),
            R.string.week_good to (now.good to before.good),
            R.string.week_postponed to (now.postponed to before.postponed),
            R.string.week_opened to (now.daysOpened to before.daysOpened),
        ).forEach { (label, values) -> Text(stringResource(label, values.first, values.second)) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.map_title))
        // Columns are weeks starting on Monday; the last one is the current week.
        val first = today.minusDays(today.dayOfWeek.value - 1L).minusWeeks(WEEKS - 1L)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(WEEKS) { week ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(7) { weekday ->
                        val day = first.plusDays(week * 7L + weekday)
                        val count = starts[day] ?: 0
                        val fill = when {
                            day.isAfter(today) -> MaterialTheme.colorScheme.surface
                            count == 0 -> empty
                            else -> color.copy(alpha = (0.25f + count * 0.25f).coerceAtMost(1f))
                        }
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(3.dp))
                                .background(fill).clickable(enabled = !day.isAfter(today)) { selected = day },
                        )
                    }
                }
            }
        }
        val ofDay = events.filter { it.local.toLocalDate() == selected }
        Text(
            stringResource(
                R.string.day_summary,
                selected.format(date),
                ofDay.count { it.type == EventType.START },
                ofDay.count { it.type == EventType.FINISH },
                ofDay.count { it.type == EventType.POSTPONE },
            ),
        )
        ofDay.filter { it.type == EventType.MOOD }.forEach {
            val face = it.value.substringBefore(',').toIntOrNull()?.let { value -> MOODS.getOrNull(value - 1) }
                ?: return@forEach
            // A mood filled in later has no real time of day.
            val shown = if (it.value.endsWith(",later")) face else "$face ${it.local.toLocalTime().format(time)}"
            Text(stringResource(R.string.day_mood, shown))
        }
        if (selected.isBefore(today)) {
            Text(stringResource(R.string.mood_that_day))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MOODS.forEachIndexed { i, face ->
                    Text(
                        face, style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.clickable { onMood(selected, i + 1) }.padding(4.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.chart_title))
        val values = weeklyAverage(starts, today, 30)
        val top = values.max().coerceAtLeast(1f)
        Text("%.1f".format(top), style = MaterialTheme.typography.labelSmall)
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val step = size.width / (values.size - 1)
            fun point(i: Int) = Offset(i * step, size.height * (1 - values[i] / top))
            for (i in 1 until values.size) drawLine(color, point(i - 1), point(i), strokeWidth = 3.dp.toPx())
            drawLine(empty, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
        }

        Spacer(Modifier.height(16.dp))
        val since = today.minusDays(13)
        listOf(EventType.WOKE to R.string.average_woke, EventType.LEFT to R.string.average_left, EventType.ARRIVED to R.string.average_arrived).forEach { (type, label) ->
            averageMinute(events, type, since)?.let {
                Text(stringResource(label, LocalTime.of(it / 60, it % 60).format(time)))
            }
        }
        TextButton(onClick = { asking = true }) { Text(stringResource(R.string.clear_history)) }
    }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            text = { Text(stringResource(R.string.clear_history_ask)) },
            confirmButton = { TextButton(onClick = { onClear(); asking = false }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
