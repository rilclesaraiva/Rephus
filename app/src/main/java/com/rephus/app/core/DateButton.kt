package com.rephus.app.core

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatDate(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** A button that opens a calendar in a bottom sheet. [day] is an epoch day, 0 for none. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateButton(label: String, day: Long, clearLabel: String, onPick: (Long) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }) { Text(if (day > 0) "$label: ${formatDate(day)}" else label) }
    if (day > 0) TextButton(onClick = { onPick(0) }) { Text(clearLabel) }
    if (open) {
        // The picker works in UTC midnights, so dividing gives the chosen day.
        val state = rememberDatePickerState(initialSelectedDateMillis = if (day > 0) day * 86_400_000 else null)
        RephusSheet(onDismiss = { open = false }) {
            DatePicker(state)
            Button(
                onClick = {
                    closeThen {
                        state.selectedDateMillis?.let { onPick(it / 86_400_000) }
                        open = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("OK") }
        }
    }
}
