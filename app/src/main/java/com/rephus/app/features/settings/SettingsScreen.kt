package com.rephus.app.features.settings

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page

@Composable
fun SettingsScreen(version: String, onOpenUpdates: () -> Unit, onOpenMagi: () -> Unit, onOpenAbout: () -> Unit) {
    Page(stringResource(R.string.settings_title)) {
        // "System" is a category; today it holds only updates.
        Text(stringResource(R.string.system_section))
        ListItem(
            headlineContent = { Text(stringResource(R.string.updates)) },
            modifier = Modifier.clickable(onClick = onOpenUpdates),
        )
        Text(stringResource(R.string.magi_title))
        ListItem(
            headlineContent = { Text(stringResource(R.string.magi_settings)) },
            modifier = Modifier.clickable(onClick = onOpenMagi),
        )
        Text(stringResource(R.string.about_section))
        ListItem(
            headlineContent = { Text(stringResource(R.string.about_title)) },
            supportingContent = { Text(stringResource(R.string.version_label, version)) },
            modifier = Modifier.clickable(onClick = onOpenAbout),
        )
    }
}
