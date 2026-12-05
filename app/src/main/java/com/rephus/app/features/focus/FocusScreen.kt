package com.rephus.app.features.focus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.data.FOCUS_COVER
import com.rephus.app.data.FOCUS_OFF
import com.rephus.app.data.FOCUS_WARN
import com.rephus.app.data.InstalledApp

@Composable
fun FocusScreen(
    level: Int,
    canSeeApps: Boolean,
    canCover: Boolean,
    apps: List<InstalledApp>,
    ignored: Set<String>,
    onLevel: (Int) -> Unit,
    onAllowUsage: () -> Unit,
    onAllowCover: () -> Unit,
    onIgnore: (String, Boolean) -> Unit,
    night: Boolean,
    onNight: (Boolean) -> Unit,
) {
    var showApps by remember { mutableStateOf(false) }
    Page(stringResource(R.string.focus_title)) {
        Text(stringResource(R.string.focus_hint))
        listOf(FOCUS_OFF to R.string.focus_off, FOCUS_WARN to R.string.focus_warn, FOCUS_COVER to R.string.focus_cover)
            .forEach { (value, label) ->
                ListItem(
                    headlineContent = { Text(stringResource(label)) },
                    leadingContent = { RadioButton(level == value, { onLevel(value) }) },
                    modifier = Modifier.clickable { onLevel(value) },
                )
            }
        if (level == FOCUS_OFF) return@Page
        if (!canSeeApps) {
            Text(stringResource(R.string.focus_need_usage), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onAllowUsage) { Text(stringResource(R.string.allow)) }
        }
        if (level == FOCUS_COVER && !canCover) {
            Text(stringResource(R.string.focus_need_cover), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onAllowCover) { Text(stringResource(R.string.allow)) }
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.focus_night)) },
            trailingContent = { Switch(night, onNight) },
        )
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = { showApps = !showApps }) { Text(stringResource(R.string.focus_apps, ignored.size)) }
        if (showApps) {
            apps.forEach { app ->
                val checked = app.packageName in ignored
                ListItem(
                    headlineContent = { Text(app.label) },
                    trailingContent = { Checkbox(checked, { onIgnore(app.packageName, it) }) },
                    modifier = Modifier.clickable { onIgnore(app.packageName, !checked) },
                )
            }
        }
    }
}
