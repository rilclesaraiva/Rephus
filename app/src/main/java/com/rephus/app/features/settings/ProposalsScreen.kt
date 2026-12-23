package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.RephusTextField
import com.rephus.app.core.SheetTitle
import com.rephus.app.core.RephusSheet
import com.rephus.app.core.RephusCard
import com.rephus.app.data.Autonomy
import com.rephus.app.data.ClaudeLink
import com.rephus.app.data.Offline
import com.rephus.app.data.Proposal
import com.rephus.app.data.ProposalChange
import com.rephus.app.data.TaskStore
import com.rephus.app.data.changeFor
import com.rephus.app.data.inBackground
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** What Claude proposed, one card each. Nothing changes until the person approves it. */
@Composable
fun ProposalsScreen() {
    val context = LocalContext.current.applicationContext
    val link = remember { ClaudeLink(context) }
    val store = remember { TaskStore(context) }
    var tick by remember { mutableIntStateOf(0) }
    var stale by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val stop = link.observe { tick++ }
        onDispose { stop() }
    }
    // Opening the queue asks the server for anything new.
    LaunchedEffect(Unit) {
        if (link.paired && !Offline.on) inBackground({ link.sync(store.all()) }) {}
    }

    var rejecting by remember { mutableStateOf<Proposal?>(null) }
    var reason by remember { mutableStateOf("") }
    tick.let { }
    val queue = link.queue()
    val tasks = store.all()

    fun decide(p: Proposal, approve: Boolean, note: String = "") {
        if (!approve) {
            link.settle(p.id, "rejected", note.trim().take(300))
            Autonomy(context).record(p.kind, "rejected")
        } else {
            val applied = when (val change = changeFor(p, store.all())) {
                is ProposalChange.NewTask -> { store.add(change.task); true }
                is ProposalChange.Edit -> store.change(change.id, change.edit)
                ProposalChange.Stale -> false
            }
            if (!applied) stale = true
            link.settle(p.id, if (applied) "approved" else "stale")
            if (applied) Autonomy(context).record(p.kind, "approved")
        }
        inBackground({ link.flush() }) {}
        tick++
    }

    Page(stringResource(R.string.proposals_title)) {
        rejecting?.let { p ->
            RephusSheet({ rejecting = null }) {
                SheetTitle(stringResource(R.string.prop_reject_why))
                RephusTextField(
                    reason, { reason = it.take(300) }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.prop_reject_reason)) }, minLines = 2,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { decide(p, false, reason); closeThen { rejecting = null } }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.prop_reject))
                }
            }
        }
        if (queue.isEmpty()) {
            Text(
                stringResource(R.string.proposals_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        } else {
            Text(
                stringResource(R.string.proposals_count, queue.size),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (stale) {
            Text(
                stringResource(R.string.prop_stale),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        val dateFormat = DateTimeFormatter.ofPattern("dd/MM")
        queue.forEach { p ->
            val title = if (p.kind == "create") p.title else tasks.firstOrNull { it.id == p.taskId }?.title ?: "#${p.taskId}"
            val parts = ArrayList<String>()
            if (p.hour != null) parts += stringResource(R.string.prop_at, "%02d:%02d".format(p.hour, p.minute ?: 0))
            if (p.due != null) parts += stringResource(R.string.prop_due, LocalDate.ofEpochDay(p.due).format(dateFormat))
            if (p.kind != "move" && p.firstStep.isNotBlank()) parts += stringResource(R.string.prop_step, p.firstStep)
            RephusCard(Modifier.padding(bottom = 10.dp)) {
                Text(
                    stringResource(
                        when (p.kind) { "create" -> R.string.kind_create; "move" -> R.string.kind_move; else -> R.string.kind_step },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
                if (parts.isNotEmpty()) {
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (p.reason.isNotBlank()) {
                    Text(
                        stringResource(R.string.prop_why, p.reason),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ rejecting = p; reason = "" }, Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Text(stringResource(R.string.prop_reject))
                    }
                    Button({ decide(p, true) }, Modifier.weight(1f), shape = RoundedCornerShape(50)) {
                        Text(stringResource(R.string.prop_approve))
                    }
                }
            }
        }
        if (queue.size > 1) {
            OutlinedButton({ queue.forEach { decide(it, true) } }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                Text(stringResource(R.string.prop_approve_all, queue.size))
            }
        }
    }
}
