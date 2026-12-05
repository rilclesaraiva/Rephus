package com.rephus.app.core

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Locale

/** 12h or 24h, as the phone is set. */
fun formatTime(context: Context, hour: Int, minute: Int): String =
    DateFormat.getTimeFormat(context).format(
        Calendar.getInstance().apply { set(2000, 0, 1, hour, minute) }.time,
    )

/** Short weekday name; [day] uses ISO numbers (1 = Monday). */
fun dayName(day: Int): String = DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, Locale.getDefault())

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayChips(selected: Collection<Int>, onToggle: (Int) -> Unit) {
    FlowRow {
        (1..7).forEach { day ->
            FilterChip(
                selected = day in selected,
                onClick = { onToggle(day) },
                label = { Text(dayName(day)) },
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}
