package com.rephus.app.features.decide

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import com.rephus.app.core.RephusCard
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.DateButton
import com.rephus.app.core.Page

/** A decision becomes something with a date that the app keeps asking about. */
@Composable
fun DecideScreen(
    onAskMagi: (question: String, note: String, due: Long) -> Unit,
    onCreate: (question: String, note: String, due: Long) -> Unit,
) {
    var question by rememberSaveable { mutableStateOf("") }
    var options by rememberSaveable { mutableStateOf("") }
    var matters by rememberSaveable { mutableStateOf("") }
    var due by rememberSaveable { mutableStateOf(0L) }
    val full = Modifier.fillMaxWidth()
    val optionsLabel = stringResource(R.string.options_label)
    val mattersLabel = stringResource(R.string.matters_label)

    Page(stringResource(R.string.decide)) {
        RephusCard {
            Text(stringResource(R.string.your_decision), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(question, { question = it }, full, label = { Text(stringResource(R.string.question_label)) })
            OutlinedTextField(options, { options = it }, full, label = { Text(optionsLabel) }, minLines = 3)
            OutlinedTextField(matters, { matters = it }, full, label = { Text(mattersLabel) }, minLines = 2)
            DateButton(stringResource(R.string.decide_by), due, stringResource(R.string.no_deadline)) { due = it }
        }
        Spacer(Modifier.height(16.dp))
        val ready = question.isNotBlank() && options.isNotBlank() && due > 0
        fun note() = "$optionsLabel:\n${options.trim()}" +
            if (matters.isBlank()) "" else "\n$mattersLabel: ${matters.trim()}"
        Button(enabled = ready, modifier = full, onClick = { onAskMagi(question.trim(), note(), due) }) {
            Text(stringResource(R.string.magi_ask))
        }
        OutlinedButton(enabled = ready, modifier = full, onClick = { onCreate(question.trim(), note(), due) }) {
            Text(stringResource(R.string.keep_asking))
        }
    }
}
