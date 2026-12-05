package com.rephus.app.features.care

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.data.Habit
import com.rephus.app.data.cleanDays
import com.rephus.app.data.streak
import java.time.LocalDate

@Composable
fun HabitsSection(
    habits: List<Habit>,
    onAdd: (String) -> Unit,
    onSlip: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val today = LocalDate.now().toEpochDay()

    SectionTitle(R.string.free_days)
    habits.forEach { habit ->
        Text(habit.name, style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.habit_count, habit.cleanDays(today), habit.streak(today)))
        Row {
            TextButton(onClick = { onSlip(habit.name) }) {
                Text(stringResource(if (today in habit.slips) R.string.undo_slip else R.string.slipped))
            }
            TextButton(onClick = { removing = habit.name }) { Text(stringResource(R.string.delete)) }
        }
    }
    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.habit_hint)) })
    Button(enabled = name.isNotBlank(), onClick = { onAdd(name.trim()); name = "" }) {
        Text(stringResource(R.string.habit_add))
    }
    removing?.let { target ->
        AlertDialog(
            onDismissRequest = { removing = null },
            text = { Text(stringResource(R.string.habit_remove, target)) },
            confirmButton = { TextButton(onClick = { onRemove(target); removing = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}
