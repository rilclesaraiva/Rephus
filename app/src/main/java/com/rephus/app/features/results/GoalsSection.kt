package com.rephus.app.features.results

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.DateButton
import com.rephus.app.core.RephusCard
import com.rephus.app.core.RephusSheet
import com.rephus.app.core.RephusTextField
import com.rephus.app.core.SheetTitle
import com.rephus.app.core.formatDate
import com.rephus.app.data.Event
import com.rephus.app.data.Goal
import com.rephus.app.data.GoalStore
import com.rephus.app.data.fraction
import com.rephus.app.data.minutesByArea
import com.rephus.app.data.progress
import com.rephus.app.data.reached
import com.rephus.app.data.startsByHour
import java.time.LocalDate

private val AREA_KEYS = listOf("" to R.string.area_all, "personal" to R.string.area_personal, "home" to R.string.area_home, "work" to R.string.area_work, "study" to R.string.area_study)

private fun areaName(key: String): Int = AREA_KEYS.firstOrNull { it.first == key }?.second ?: R.string.area_none

/** Goals that follow themselves, plus where the time goes by area and at which hours things start. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalsSection(events: List<Event>) {
    val context: Context = LocalContext.current
    val store = remember { GoalStore(context) }
    var goals by remember { mutableStateOf(store.all()) }
    var adding by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    Text(stringResource(R.string.goals_title), style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    goals.forEach { goal ->
        val value = goal.progress(events, today)
        val ok = goal.reached(value)
        RephusCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleSmall)
                    val unit = if (goal.minutes) stringResource(R.string.minutes_short, value) + " / " + stringResource(R.string.minutes_short, goal.target)
                    else "$value / ${goal.target}"
                    Text(
                        unit + " · " + stringResource(if (goal.max) R.string.goal_limit else R.string.goal_minimum) + " · " + formatDate(goal.deadline),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = { store.remove(goal.id); goals = store.all() }) { Text(stringResource(R.string.delete)) }
            }
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(
                    Modifier.fillMaxWidth(goal.fraction(value)).height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(if (goal.max && !ok) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Button(onClick = { adding = true }) { Text(stringResource(R.string.goal_add)) }
    Spacer(Modifier.height(24.dp))

    val byArea = remember(events) { minutesByArea(events, today.minusDays(29), today) }
    if (byArea.isNotEmpty()) {
        Text(stringResource(R.string.by_area_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val top = byArea.first().second.coerceAtLeast(1)
        RephusCard {
            byArea.forEach { (key, minutes) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(stringResource(areaName(key)), modifier = Modifier.width(96.dp), style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth(minutes / top.toFloat()).height(10.dp).clip(RoundedCornerShape(5.dp)).background(MaterialTheme.colorScheme.primary))
                    }
                    Text(stringResource(R.string.minutes_short, minutes), modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    val hours = remember(events) { startsByHour(events) }
    if (hours.any { it > 0 }) {
        Text(stringResource(R.string.by_hour_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        val peak = hours.max().coerceAtLeast(1)
        RephusCard {
            Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                hours.forEach { n ->
                    Box(Modifier.weight(1f).height((4 + 76 * n / peak.toFloat()).dp).clip(RoundedCornerShape(3.dp)).background(if (n == peak) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0h", "6h", "12h", "18h", "23h").forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (adding) {
        RephusSheet({ adding = false }) {
            SheetTitle(stringResource(R.string.goal_add))
            var name by remember { mutableStateOf("") }
            var minutes by remember { mutableStateOf(true) }
            var target by remember { mutableStateOf("") }
            var area by remember { mutableStateOf("") }
            var max by remember { mutableStateOf(false) }
            var deadline by remember { mutableStateOf(today.plusDays(7).toEpochDay()) }
            RephusTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.goal_name)) }, singleLine = true)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                FilterChip(minutes, { minutes = true }, label = { Text(stringResource(R.string.goal_time)) })
                FilterChip(!minutes, { minutes = false }, label = { Text(stringResource(R.string.goal_count)) })
                FilterChip(!max, { max = false }, label = { Text(stringResource(R.string.goal_minimum)) })
                FilterChip(max, { max = true }, label = { Text(stringResource(R.string.goal_limit)) })
            }
            RephusTextField(
                target, { target = it.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(),
                label = { Text(stringResource(if (minutes) R.string.goal_target_minutes else R.string.goal_target_tasks)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                AREA_KEYS.forEach { (key, label) -> FilterChip(area == key, { area = key }, label = { Text(stringResource(label)) }) }
            }
            DateButton(stringResource(R.string.deadline), deadline, stringResource(R.string.no_deadline)) { if (it > 0) deadline = it }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    store.add(Goal(0, name.trim(), minutes, target.toInt(), area, max, deadline, today.toEpochDay()))
                    goals = store.all()
                    closeThen { adding = false }
                },
                enabled = name.isNotBlank() && (target.toIntOrNull() ?: 0) > 0 && deadline >= today.toEpochDay(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}
