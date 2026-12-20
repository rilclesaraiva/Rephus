package com.rephus.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsSection

/** Reminders and sleep: the routines, the watch on other apps and whether alarms can be heard. */
@Composable
fun RemindSettingsScreen(alarmsBlocked: Boolean, onFixAlarms: () -> Unit, onRoutines: () -> Unit, onFocus: () -> Unit) {
    Page(stringResource(R.string.cat_remind)) {
        SettingsSection(stringResource(R.string.routines)) {
            SettingsItem(
                stringResource(R.string.routines), stringResource(R.string.remind_routines_sub),
                chevron = true, onClick = onRoutines,
            )
            SettingsItem(
                stringResource(R.string.focus_title), stringResource(R.string.remind_focus_sub),
                chevron = true, onClick = onFocus,
            )
        }
        SettingsSection(stringResource(R.string.sec_notices)) {
            SettingsItem(
                stringResource(R.string.alarms_notices),
                stringResource(if (alarmsBlocked) R.string.notices_blocked else R.string.notices_allowed),
                chevron = true, onClick = onFixAlarms,
            )
        }
    }
}
