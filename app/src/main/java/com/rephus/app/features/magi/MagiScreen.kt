package com.rephus.app.features.magi

import androidx.compose.material3.OutlinedButton
import com.rephus.app.data.Suggestion
import com.rephus.app.data.suggestTasks
import java.time.LocalDate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.rephus.app.core.RephusCard
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import java.time.ZoneId
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.data.CORES
import com.rephus.app.data.HttpMagiClient
import com.rephus.app.data.MagiConfigStore
import com.rephus.app.data.MagiProfileStore
import com.rephus.app.data.label
import com.rephus.app.data.Task
import com.rephus.app.data.contextText
import com.rephus.app.data.MagiRun
import com.rephus.app.data.Outcome
import com.rephus.app.data.Vote
import com.rephus.app.data.deliberate
import java.util.Locale
import kotlin.concurrent.thread

/** Asks the three cores about [proposal]; [onCreate] gets the result as text for the task note. */
@Composable
fun MagiScreen(
    proposal: String, tasks: List<Task>, onCreate: (String) -> Unit, onSettings: () -> Unit,
    onCreateTasks: (List<Suggestion>) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val config = remember { MagiConfigStore(context).load() }
    var run by remember { mutableStateOf(MagiRun(null, emptyMap(), null)) }
    var started by remember { mutableStateOf(false) }
    val lang = if (Locale.getDefault().language == "pt") "pt" else "en"

    val profile = remember { MagiProfileStore(context).active(lang) }
    var today by rememberSaveable { mutableStateOf(false) }
    var areas by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    var attachedText by remember { mutableStateOf("") }
    // null: not asked yet. Created: positions already turned into tasks.
    var suggestions by remember { mutableStateOf<List<Suggestion>?>(null) }
    var suggesting by remember { mutableStateOf(false) }
    var suggestError by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf(setOf<Int>()) }
    fun consult() {
        started = true
        val attached = contextText(tasks, today, areas.toSet(), System.currentTimeMillis(), ZoneId.systemDefault(), lang)
        attachedText = attached
        val text = if (attached.isEmpty()) proposal else "$proposal\n\n$attached"
        val main = Handler(Looper.getMainLooper())
        thread { deliberate(HttpMagiClient(config), text, lang, profile) { result -> main.post { run = result } } }
    }

    val approves = stringResource(R.string.vote_approve)
    val rejects = stringResource(R.string.vote_reject)
    val holds = stringResource(R.string.vote_hold)
    fun voteText(vote: Vote) = when (vote) { Vote.APPROVE -> approves; Vote.REJECT -> rejects; Vote.HOLD -> holds }
    val outcomeText = when (run.outcome) {
        Outcome.APPROVED -> stringResource(R.string.magi_approved)
        Outcome.REJECTED -> stringResource(R.string.magi_rejected)
        Outcome.NO_MAJORITY -> stringResource(R.string.magi_no_majority)
        Outcome.INTRUSION -> stringResource(R.string.magi_intrusion)
        null -> ""
    }
    val failed = stringResource(R.string.magi_failed)
    val seconds = stringResource(R.string.magi_seconds)

    Page(stringResource(R.string.magi_title)) {
        if (!config.ready) {
            Text(stringResource(R.string.magi_need_key), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onSettings) { Text(stringResource(R.string.magi_settings)) }
            return@Page
        }
        if (!started) {
            Text(stringResource(R.string.magi_attach), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.magi_attach_hint))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow {
                FilterChip(today, { today = !today }, label = { Text(stringResource(R.string.magi_today)) }, modifier = Modifier.padding(end = 8.dp))
                listOf(
                    "personal" to R.string.area_personal, "home" to R.string.area_home,
                    "work" to R.string.area_work, "study" to R.string.area_study,
                ).forEach { (key, label) ->
                    FilterChip(
                        key in areas,
                        { areas = ArrayList(if (key in areas) areas - key else areas + key) },
                        label = { Text(stringResource(label)) }, modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            if (profile.consult) Text(stringResource(R.string.magi_consult_note))
            Spacer(Modifier.height(16.dp))
            Button(onClick = { consult() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.magi_consult)) }
            return@Page
        }
        RephusCard {
            Text(stringResource(R.string.your_decision), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(proposal.lineSequence().first(), style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(12.dp))
        CORES.forEach { core ->
            val result = run.cores[core]
            RephusCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(profile.label(core), style = MaterialTheme.typography.titleMedium)
                    result?.verdict?.let { verdict ->
                        val color = when (verdict.vote) { Vote.APPROVE -> Color(0xFF4CAF50); Vote.REJECT -> MaterialTheme.colorScheme.primary; Vote.HOLD -> Color(0xFF9A9A9A) }
                        Text(
                            voteText(verdict.vote), color = Color.White, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    result == null -> Text(stringResource(R.string.magi_waiting), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    result.verdict == null -> Text(failed.format(result.error.orEmpty()))
                    else -> {
                        val verdict = result.verdict
                        verdict.analysis.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(verdict.reason)
                        Text(
                            "${verdict.confidence}% · ${seconds.format(result.millis / 1000.0)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (run.finished) {
            RephusCard {
                Text(
                    outcomeText.ifEmpty { stringResource(R.string.magi_all_failed) },
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.magi_limits), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(16.dp))
            if (run.outcome != Outcome.INTRUSION) {
                val summary = "MAGI: $outcomeText\n" + CORES.mapNotNull { core ->
                    run.cores[core]?.verdict?.let { "${profile.label(core)}: ${voteText(it.vote)} (${it.confidence}%) ${it.reason}" }
                }.joinToString("\n")
                Button(onClick = { onCreate(summary) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.magi_create))
                }
                if (run.outcome == Outcome.APPROVED) {
                    val votes = CORES.mapNotNull { core -> run.cores[core]?.verdict?.let { profile.label(core) to it } }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        enabled = !suggesting && suggestions == null,
                        onClick = {
                            suggesting = true; suggestError = false
                            val main = Handler(Looper.getMainLooper())
                            thread {
                                val answer = try {
                                    suggestTasks(HttpMagiClient(config), proposal, votes, attachedText, LocalDate.now().toString(), lang)
                                } catch (_: Exception) { null }
                                main.post { suggesting = false; if (answer == null) suggestError = true else suggestions = answer }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(if (suggesting) R.string.magi_suggesting else R.string.magi_suggest)) }
                    if (suggestError) Text(stringResource(R.string.magi_suggest_failed), color = MaterialTheme.colorScheme.error)
                    suggestions?.let { list ->
                        Spacer(Modifier.height(12.dp))
                        if (list.isEmpty()) Text(stringResource(R.string.magi_suggest_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        list.forEachIndexed { i, item ->
                            RephusCard {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                if (item.firstStep.isNotBlank()) Text(item.firstStep)
                                Text(
                                    stringResource(R.string.magi_suggest_in_days, item.days),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    enabled = i !in created,
                                    onClick = { onCreateTasks(listOf(item)); created = created + i },
                                ) { Text(stringResource(if (i in created) R.string.magi_suggest_created else R.string.magi_suggest_create)) }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        val pending = list.withIndex().filter { it.index !in created }
                        if (pending.size > 1) {
                            Button(
                                onClick = { onCreateTasks(pending.map { it.value }); created = created + pending.map { it.index } },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.magi_suggest_all)) }
                        }
                    }
                }
            }
        } else {
            Text(stringResource(R.string.magi_running))
        }
    }
}
