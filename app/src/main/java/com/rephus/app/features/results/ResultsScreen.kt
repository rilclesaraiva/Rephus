package com.rephus.app.features.results

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.rephus.app.core.RephusCard
import com.rephus.app.core.dayName
import com.rephus.app.data.DayStatus
import com.rephus.app.data.Streaks
import com.rephus.app.data.dayStatuses
import com.rephus.app.data.streaks
import com.rephus.app.data.totals
import java.time.YearMonth
import androidx.compose.ui.Alignment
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
import com.rephus.app.core.ConfirmSheet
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
        val statuses = remember(events) { dayStatuses(events) }
        MonthCard(statuses, today, selected) { selected = it }
        Spacer(Modifier.height(16.dp))
        StreakCard(remember(statuses) { streaks(statuses, today) })
        Spacer(Modifier.height(16.dp))
        val sums = remember(events) { totals(events, statuses, today) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberCard(Modifier.weight(1f), Color(0xFF9B6BE0), "${sums.perfectDays}", R.string.stat_perfect)
            NumberCard(Modifier.weight(1f), Color(0xFF2FB36F), "${sums.starts}", R.string.stat_starts)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberCard(Modifier.weight(1f), Color(0xFFF08A3C), "${sums.ratePercent}%", R.string.stat_rate)
            NumberCard(Modifier.weight(1f), Color(0xFFE0443E), "%.1f".format(sums.perDay), R.string.stat_per_day)
        }
        Spacer(Modifier.height(24.dp))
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
        ConfirmSheet(
            title = null,
            text = stringResource(R.string.clear_history_ask),
            confirm = stringResource(R.string.delete),
            cancel = stringResource(R.string.cancel),
            onConfirm = { onClear(); asking = false },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun MonthCard(statuses: Map<LocalDate, DayStatus>, today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val green = Color(0xFF2FB36F)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    RephusCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("‹", style = MaterialTheme.typography.titleLarge, color = muted, modifier = Modifier.clickable { month = month.minusMonths(1) }.padding(8.dp))
            Text(
                month.format(DateTimeFormatter.ofPattern("LLLL yyyy")),
                style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            Text("›", style = MaterialTheme.typography.titleLarge, color = muted, modifier = Modifier.clickable { month = month.plusMonths(1) }.padding(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            (1..7).forEach { Text(dayName(it).take(1).uppercase(), Modifier.weight(1f), textAlign = TextAlign.Center, color = muted, style = MaterialTheme.typography.labelMedium) }
        }
        val lead = month.atDay(1).dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        repeat((cells + 6) / 7) { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                repeat(7) { col ->
                    val n = row * 7 + col - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (n in 1..month.lengthOfMonth()) {
                            val day = month.atDay(n)
                            val status = statuses[day]
                            val isToday = day == today
                            Box(
                                Modifier.fillMaxSize(0.82f).clip(CircleShape)
                                    .background(if (status == DayStatus.ALL) green else Color.Transparent)
                                    .border(
                                        if (status == DayStatus.SOME || isToday || day == selected) 2.dp else 0.dp,
                                        when {
                                            isToday -> MaterialTheme.colorScheme.primary
                                            status == DayStatus.SOME -> green
                                            else -> muted
                                        },
                                        CircleShape,
                                    )
                                    .clickable(enabled = !day.isAfter(today)) { onSelect(day) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "$n", style = MaterialTheme.typography.bodySmall,
                                    color = if (status == DayStatus.ALL) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(green))
            Text(stringResource(R.string.legend_all), style = MaterialTheme.typography.bodySmall, color = muted)
            Box(Modifier.size(10.dp).border(2.dp, green, CircleShape))
            Text(stringResource(R.string.legend_some), style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}

/** Deep red in both themes, so white text always reads. */
@Composable
private fun StreakCard(streak: Streaks) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF7A1F1C))) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color(0xFF9A2B27), size.height * 0.55f, Offset(size.width * 0.88f, size.height * 0.85f))
            drawCircle(Color(0xFFB3342F), size.height * 0.3f, Offset(size.width * 0.93f, size.height * 0.5f))
        }
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(R.string.streak_days, streak.current), style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text(stringResource(R.string.streak_now), color = Color(0xFFF3C5C2))
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.streak_days, streak.best), style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(stringResource(R.string.streak_best), style = MaterialTheme.typography.bodySmall, color = Color(0xFFF3C5C2))
        }
    }
}

@Composable
private fun NumberCard(modifier: Modifier, dot: Color, value: String, label: Int) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp)) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.height(12.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
