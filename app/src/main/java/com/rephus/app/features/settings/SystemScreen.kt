package com.rephus.app.features.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.ConfirmSheet
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsPanel
import com.rephus.app.core.SettingsSection
import com.rephus.app.data.AppPrefs
import com.rephus.app.data.Backup
import com.rephus.app.data.Offline
import com.rephus.app.data.Updates
import com.rephus.app.data.inBackground
import java.time.LocalDate

private val backupPaused = true

/** Internet, updates, the person's data (backup, restore) and the danger zone. */
@Composable
fun SystemScreen(version: String) {
    val context = LocalContext.current.applicationContext
    val uris = LocalUriHandler.current
    val prefs = remember { AppPrefs(context) }
    val updates = remember { Updates(context) }
    var offline by remember { mutableStateOf(prefs.offline) }
    var notices by remember { mutableStateOf(updates.notices) }
    var status by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var message by remember { mutableStateOf(0) }
    var restoring by remember { mutableStateOf<Uri?>(null) }
    var wiping by remember { mutableStateOf(false) }

    val checking = stringResource(R.string.checking)
    val failed = stringResource(R.string.check_failed)
    val current = stringResource(R.string.up_to_date)
    val available = stringResource(R.string.update_available)
    val offlineText = stringResource(R.string.offline_is_on)

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            inBackground({
                runCatching { context.contentResolver.openOutputStream(uri)!!.use { Backup.export(context, it, version) } }
                    .getOrDefault(false)
            }) { message = if (it) R.string.backup_done else R.string.backup_failed }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoring = uri }

    Page(stringResource(R.string.system_section)) {
        SettingsSection(stringResource(R.string.sec_internet)) {
            SettingsItem(
                stringResource(R.string.offline_mode), stringResource(R.string.offline_sub),
                onClick = { offline = !offline; prefs.offline = offline },
                trailing = { Switch(offline, { offline = it; prefs.offline = it }) },
            )
        }
        SettingsSection(stringResource(R.string.updates)) {
            SettingsItem(
                stringResource(R.string.check_updates), status.ifEmpty { stringResource(R.string.check_sub) },
                onClick = {
                    url = ""
                    if (Offline.on) {
                        status = offlineText
                    } else {
                        status = checking
                        inBackground({ updates.check(version) }) { release ->
                            status = when {
                                release == null -> failed
                                release.version.isEmpty() -> current
                                else -> available.format(release.version)
                            }
                            url = release?.url.orEmpty()
                        }
                    }
                },
            )
            if (url.isNotEmpty()) SettingsItem(stringResource(R.string.download), chevron = true, onClick = { uris.openUri(url) })
            SettingsPanel(
                stringResource(R.string.update_notices),
                stringResource(if (notices) R.string.on else R.string.off_short),
            ) {
                SettingsItemRow(stringResource(R.string.notices_switch), notices) { notices = it; updates.notices = it }
            }
        }
        // Backup is paused for now (20/12/2026): the code stays, the rows are hidden.
        if (!backupPaused) SettingsSection(stringResource(R.string.sec_data)) {
            SettingsItem(
                stringResource(R.string.backup_make), stringResource(R.string.backup_make_sub),
                onClick = { save.launch("rephus_backup_${LocalDate.now()}.zip") },
            )
            SettingsItem(
                stringResource(R.string.backup_restore), stringResource(R.string.backup_restore_sub),
                onClick = { open.launch(arrayOf("*/*")) },
            )
        }
        if (message != 0) Text(stringResource(message))
        SettingsSection(stringResource(R.string.sec_danger)) {
            SettingsItem(
                stringResource(R.string.wipe), stringResource(R.string.wipe_sub), danger = true,
                onClick = { wiping = true },
            )
        }
    }

    restoring?.let { uri ->
        ConfirmSheet(
            title = stringResource(R.string.backup_restore),
            text = stringResource(R.string.restore_ask),
            confirm = stringResource(R.string.backup_restore),
            cancel = stringResource(R.string.cancel),
            danger = false,
            onConfirm = {
                restoring = null
                inBackground({
                    runCatching { context.contentResolver.openInputStream(uri)!!.use { Backup.restore(context, it) } }
                        .getOrDefault(false)
                }) { ok -> if (ok) Backup.restart(context) else message = R.string.restore_bad }
            },
            onDismiss = { restoring = null },
        )
    }
    if (wiping) {
        ConfirmSheet(
            title = stringResource(R.string.wipe),
            text = stringResource(R.string.wipe_ask),
            confirm = stringResource(R.string.wipe),
            cancel = stringResource(R.string.cancel),
            onConfirm = {
                wiping = false
                inBackground({ Backup.wipe(context) }) { Backup.restart(context) }
            },
            onDismiss = { wiping = false },
        )
    }
}

@Composable
private fun SettingsItemRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}
