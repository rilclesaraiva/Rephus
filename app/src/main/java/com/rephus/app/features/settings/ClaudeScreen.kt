package com.rephus.app.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Accent
import com.rephus.app.core.ConfirmSheet
import com.rephus.app.core.Glyph
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsPanel
import com.rephus.app.core.SettingsSection
import com.rephus.app.data.ClaudeLink
import com.rephus.app.data.Offline
import com.rephus.app.data.TaskStore
import com.rephus.app.data.inBackground
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Pair this phone with the Rephus server and send it the task list, so Claude can read it. */
@Composable
fun ClaudeScreen(onProposals: () -> Unit, onLog: () -> Unit = {}, onRelease: () -> Unit = {}) {
    val context = LocalContext.current.applicationContext
    val uris = LocalUriHandler.current
    val link = remember { ClaudeLink(context) }
    var tick by remember { mutableIntStateOf(0) }
    var syncing by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    var offlineNote by remember { mutableStateOf(false) }

    // Pairing finishes in the background, after the browser sends the person back.
    DisposableEffect(Unit) {
        val stop = link.observe { tick++ }
        onDispose { stop() }
    }
    tick.let { }
    val paired = link.paired
    val status = link.status

    val stamp = DateTimeFormatter.ofPattern("dd/MM HH:mm")
    val last = link.lastSync.takeIf { it > 0 }?.let { stamp.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) }

    Page(stringResource(R.string.claude_title)) {
        SettingsSection(stringResource(R.string.claude_server)) {
            if (paired) {
                SettingsItem(
                    stringResource(R.string.claude_paired),
                    last?.let { stringResource(R.string.claude_last, it, link.lastCount) } ?: stringResource(R.string.claude_never),
                    Glyph.SPARK, Accent.RED,
                )
                SettingsItem(
                    stringResource(if (syncing) R.string.claude_syncing else R.string.claude_sync_now),
                    if (status == "syncfailed") stringResource(R.string.claude_sync_failed) else null,
                    chevron = true,
                    onClick = {
                        if (Offline.on) {
                            offlineNote = true
                        } else if (!syncing) {
                            offlineNote = false
                            syncing = true
                            inBackground({ link.sync(TaskStore(context).all()) }) { syncing = false }
                        }
                    },
                )
            } else {
                SettingsItem(
                    stringResource(R.string.claude_not_paired),
                    when (status) {
                        "pairing" -> stringResource(R.string.claude_pairing)
                        "failed" -> stringResource(R.string.claude_pair_failed)
                        "expired" -> stringResource(R.string.claude_expired)
                        else -> stringResource(R.string.claude_pair_sub)
                    },
                    Glyph.SPARK, Accent.RED,
                )
                SettingsItem(
                    stringResource(R.string.claude_pair), chevron = true,
                    onClick = {
                        val address = link.beginPair()
                        if (address == null) offlineNote = true else { offlineNote = false; uris.openUri(address) }
                    },
                )
            }
            if (offlineNote) {
                SettingsItem(stringResource(R.string.offline_is_on))
            }
        }
        if (paired) {
            SettingsSection(null) {
                val waiting = link.queue().size
                SettingsItem(
                    stringResource(R.string.proposals_title), stringResource(R.string.claude_proposals_sub),
                    chevron = waiting == 0, onClick = onProposals,
                    trailing = if (waiting > 0) {
                        {
                            Text(
                                waiting.toString(), style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 10.dp, vertical = 2.dp),
                            )
                        }
                    } else null,
                )
                SettingsItem(
                    stringResource(R.string.claude_propose), stringResource(R.string.claude_propose_sub),
                    onClick = { link.propose = !link.propose; tick++ },
                    trailing = { Switch(link.propose, { link.propose = it; tick++ }) },
                )
                SettingsItem(
                    stringResource(R.string.claude_act), stringResource(R.string.claude_act_sub),
                    onClick = { link.act = !link.act; tick++ },
                    trailing = { Switch(link.act, { link.act = it; tick++ }) },
                )
                SettingsItem(
                    stringResource(R.string.claude_log_row), stringResource(R.string.claude_log_sub),
                    chevron = true, onClick = onLog,
                )
                SettingsItem(
                    stringResource(R.string.release_title), stringResource(R.string.release_row_sub),
                    chevron = true, onClick = onRelease,
                )
            }
            SettingsSection(null) {
                SettingsItem(
                    stringResource(R.string.claude_auto), stringResource(R.string.claude_auto_sub),
                    onClick = { link.auto = !link.auto; tick++ },
                    trailing = { Switch(link.auto, { link.auto = it; tick++ }) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingsPanel(stringResource(R.string.claude_sends), null) {
            Text(
                stringResource(R.string.claude_sends_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (paired) {
            SettingsSection(null) {
                SettingsItem(
                    stringResource(R.string.claude_unpair), stringResource(R.string.claude_unpair_sub),
                    danger = true, chevron = true, onClick = { asking = true },
                )
            }
        }
    }

    if (asking) {
        ConfirmSheet(
            title = stringResource(R.string.claude_unpair),
            text = stringResource(R.string.claude_unpair_ask),
            confirm = stringResource(R.string.claude_unpair),
            cancel = stringResource(R.string.cancel),
            onConfirm = {
                asking = false
                inBackground({ link.unpair() }) { tick++ }
            },
            onDismiss = { asking = false },
        )
    }
}
