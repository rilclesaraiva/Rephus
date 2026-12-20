package com.rephus.app.features.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.PanelChoice
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsPanel
import com.rephus.app.core.SettingsSection
import java.util.Locale

@Composable
fun AppearanceScreen(theme: String, onTheme: (String) -> Unit) {
    val context = LocalContext.current
    val themes = listOf(
        "system" to R.string.theme_system,
        "light" to R.string.theme_light,
        "dark" to R.string.theme_dark,
        "amoled" to R.string.theme_amoled,
    )
    // The Android 13+ system has a language choice for each app; before that the app follows the phone.
    val perApp = Build.VERSION.SDK_INT >= 33
    Page(stringResource(R.string.cat_look)) {
        SettingsSection(stringResource(R.string.colors)) {
            SettingsPanel(
                stringResource(R.string.theme),
                stringResource(themes.firstOrNull { it.first == theme }?.second ?: R.string.theme_system),
            ) {
                themes.forEach { (id, label) -> PanelChoice(stringResource(label), theme == id) { onTheme(id) } }
            }
        }
        SettingsSection(stringResource(R.string.language)) {
            SettingsItem(
                title = stringResource(R.string.language_app),
                subtitle = if (perApp) {
                    Locale.getDefault().let { it.getDisplayLanguage(it).replaceFirstChar(Char::titlecase) }
                } else {
                    stringResource(R.string.language_follows_phone)
                },
                enabled = perApp,
                chevron = perApp,
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_LOCALE_SETTINGS)
                                .setData(Uri.fromParts("package", context.packageName, null)),
                        )
                    }
                },
            )
        }
    }
}
