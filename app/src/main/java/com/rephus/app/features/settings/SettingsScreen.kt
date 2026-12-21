package com.rephus.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Accent
import com.rephus.app.core.Glyph
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsSection

/** The categories. Every option lives in one of them. */
enum class SettingsPage { LOOK, REMIND, CARE, MAGI, CLAUDE, SYSTEM, ABOUT }

@Composable
fun SettingsScreen(version: String, onOpen: (SettingsPage) -> Unit) {
    Page(stringResource(R.string.settings_title)) {
        SettingsSection(stringResource(R.string.settings_general)) {
            SettingsItem(
                stringResource(R.string.cat_look), stringResource(R.string.cat_look_sub),
                Glyph.THEME, Accent.PURPLE, chevron = true, onClick = { onOpen(SettingsPage.LOOK) },
            )
            SettingsItem(
                stringResource(R.string.cat_remind), stringResource(R.string.cat_remind_sub),
                Glyph.BELL, Accent.ORANGE, chevron = true, onClick = { onOpen(SettingsPage.REMIND) },
            )
            SettingsItem(
                stringResource(R.string.care), stringResource(R.string.cat_care_sub),
                Glyph.DROP, Accent.GREEN, chevron = true, onClick = { onOpen(SettingsPage.CARE) },
            )
            SettingsItem(
                stringResource(R.string.magi_title), stringResource(R.string.magi_settings),
                Glyph.DOTS, Accent.BLUE, chevron = true, onClick = { onOpen(SettingsPage.MAGI) },
            )
            SettingsItem(
                stringResource(R.string.claude_title), stringResource(R.string.claude_sub),
                Glyph.SPARK, Accent.RED, chevron = true, onClick = { onOpen(SettingsPage.CLAUDE) },
            )
            SettingsItem(
                stringResource(R.string.system_section), stringResource(R.string.cat_system_sub),
                Glyph.GEAR, Accent.TEAL, chevron = true, onClick = { onOpen(SettingsPage.SYSTEM) },
            )
        }
        SettingsSection(stringResource(R.string.about_section)) {
            SettingsItem(
                stringResource(R.string.about_title), stringResource(R.string.version_label, version),
                Glyph.INFO, Accent.PINK, chevron = true, onClick = { onOpen(SettingsPage.ABOUT) },
            )
        }
    }
}
