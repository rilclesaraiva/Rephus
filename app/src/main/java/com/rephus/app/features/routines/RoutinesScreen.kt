package com.rephus.app.features.routines

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import com.rephus.app.core.DayChips
import com.rephus.app.core.Page
import com.rephus.app.core.dayName
import com.rephus.app.core.formatTime
import com.rephus.app.data.FreeWindow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    wakeStep: String,
    bedtimeStep: String,
    onWake: (String) -> Unit,
    onLeave: (String, Int, Int, Int) -> Unit,
    onBedtime: (String, Int, Int) -> Unit,
    windows: List<FreeWindow>,
    onAddWindow: (FreeWindow) -> Unit,
    onRemoveWindow: (FreeWindow) -> Unit,
    commuteStep: String,
    onCommute: (String, Int, Int, Int, Set<Int>) -> Unit,
) {
    val context = LocalContext.current
    val is24 = DateFormat.is24HourFormat(context)
    var usualStep by rememberSaveable { mutableStateOf(commuteStep) }
    var usualPrep by rememberSaveable { mutableStateOf("45") }
    var usualDays by rememberSaveable { mutableStateOf(ArrayList<Int>()) }
    val usualTime = rememberTimePickerState(8, 0, is24)
    var freeDays by rememberSaveable { mutableStateOf(ArrayList<Int>()) }
    val freeFrom = rememberTimePickerState(18, 0, is24)
    val freeTo = rememberTimePickerState(20, 0, is24)
    var wake by rememberSaveable { mutableStateOf(wakeStep) }
    var leaveStep by rememberSaveable { mutableStateOf("") }
    var prep by rememberSaveable { mutableStateOf("45") }
    var bed by rememberSaveable { mutableStateOf(bedtimeStep) }
    val leaveTime = rememberTimePickerState(8, 0, is24)
    val bedTime = rememberTimePickerState(23, 0, is24)
    val full = Modifier.fillMaxWidth()

    Page(stringResource(R.string.routines)) {
        Title(R.string.on_waking)
        OutlinedTextField(wake, { wake = it }, full, label = { Text(stringResource(R.string.wake_hint)) })
        Button(onClick = { onWake(wake.trim()) }) { Text(stringResource(R.string.save)) }

        Title(R.string.leaving_today)
        TimeInput(leaveTime)
        OutlinedTextField(
            prep, { prep = it.filter(Char::isDigit).take(3) }, full,
            label = { Text(stringResource(R.string.prep_minutes)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(leaveStep, { leaveStep = it }, full, label = { Text(stringResource(R.string.field_step)) })
        Button(
            enabled = leaveStep.isNotBlank() && prep.isNotBlank(),
            onClick = { onLeave(leaveStep.trim(), leaveTime.hour, leaveTime.minute, prep.toInt()) },
        ) { Text(stringResource(R.string.remind_me)) }

        Title(R.string.usual_departure)
        TimeInput(usualTime)
        DayChips(usualDays) { day -> usualDays = ArrayList(if (day in usualDays) usualDays - day else usualDays + day) }
        OutlinedTextField(
            usualPrep, { usualPrep = it.filter(Char::isDigit).take(3) }, full,
            label = { Text(stringResource(R.string.prep_minutes)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        OutlinedTextField(usualStep, { usualStep = it }, full, label = { Text(stringResource(R.string.field_step)) })
        Button(
            enabled = usualStep.isNotBlank() && usualDays.isNotEmpty() && usualPrep.isNotEmpty() &&
                usualTime.hour * 60 + usualTime.minute >= (usualPrep.toIntOrNull() ?: 0),
            onClick = {
                onCommute(usualStep.trim(), usualTime.hour, usualTime.minute, usualPrep.toInt(), usualDays.toSet())
            },
        ) { Text(stringResource(R.string.save)) }
        WeatherBlock()

        Title(R.string.going_to_bed)
        TimeInput(bedTime)
        OutlinedTextField(bed, { bed = it }, full, label = { Text(stringResource(R.string.bed_hint)) })
        Button(enabled = bed.isNotBlank(), onClick = { onBedtime(bed.trim(), bedTime.hour, bedTime.minute) }) {
            Text(stringResource(R.string.remind_daily))
        }

        Title(R.string.free_time)
        Text(stringResource(R.string.free_hint))
        windows.forEach { window ->
            ListItem(
                headlineContent = {
                    Text(
                        formatTime(context, window.from / 60, window.from % 60) + " – " +
                            formatTime(context, window.to / 60, window.to % 60),
                    )
                },
                supportingContent = { Text(window.days.sorted().joinToString { dayName(it) }) },
                trailingContent = {
                    TextButton(onClick = { onRemoveWindow(window) }) { Text(stringResource(R.string.delete)) }
                },
            )
        }
        DayChips(freeDays) { day -> freeDays = ArrayList(if (day in freeDays) freeDays - day else freeDays + day) }
        Text(stringResource(R.string.free_from))
        TimeInput(freeFrom)
        Text(stringResource(R.string.free_to))
        TimeInput(freeTo)
        val from = freeFrom.hour * 60 + freeFrom.minute
        val to = freeTo.hour * 60 + freeTo.minute
        Button(
            enabled = freeDays.isNotEmpty() && to - from >= 30,
            onClick = {
                onAddWindow(FreeWindow(freeDays.toSet(), from, to))
                freeDays = ArrayList()
            },
        ) { Text(stringResource(R.string.add_free)) }
    }
}

@Composable
private fun Title(text: Int) {
    Spacer(Modifier.height(24.dp))
    Text(stringResource(text), style = MaterialTheme.typography.titleLarge)
}
