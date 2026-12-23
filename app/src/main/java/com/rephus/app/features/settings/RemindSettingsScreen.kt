package com.rephus.app.features.settings

import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.rephus.app.core.RephusCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsSection

/** Reminders and sleep: the routines, the watch on other apps and whether alarms can be heard. */
@Composable
fun RemindSettingsScreen(
    alarmsBlocked: Boolean, onFixAlarms: () -> Unit, onRoutines: () -> Unit, onFocus: () -> Unit,
    waterOn: Boolean, waterGoal: Int, onWater: (Boolean) -> Unit,
    warnBefore: Boolean = true, onWarnBefore: (Boolean) -> Unit = {},
    warnEnd: Boolean = true, onWarnEnd: (Boolean) -> Unit = {},
    dayPlan: Boolean = true, onDayPlan: (Boolean) -> Unit = {},
    nightSummary: Boolean = true, onNightSummary: (Boolean) -> Unit = {},
) {
    Page(stringResource(R.string.cat_remind)) {
        RephusCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.water_on), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(if (waterOn) R.string.water_goal_short else R.string.off, waterGoal),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(waterOn, onWater)
            }
        }
        Spacer(Modifier.height(16.dp))
        RephusCard {
            listOf(
                Triple(R.string.warn_before, warnBefore, onWarnBefore),
                Triple(R.string.warn_end, warnEnd, onWarnEnd),
                Triple(R.string.day_plan_switch, dayPlan, onDayPlan),
                Triple(R.string.night_summary_switch, nightSummary, onNightSummary),
            ).forEach { (label, on, change) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(label), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(on, change)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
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
