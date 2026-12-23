package com.rephus.app.features.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Accent
import com.rephus.app.core.Glyph
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsSection
import com.rephus.app.data.DeveloperAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PROFILE = "https://github.com/rilclesaraiva"
private const val REPO = "$PROFILE/Rephus"
private const val PAGES = "https://rilclesaraiva.github.io/Rephus"

/** Same layout as the BoomListener About: icon, name, version chips, text, then grouped rows with the developer's photo. */
@Composable
fun AboutScreen(version: String, buildType: String) {
    val context = LocalContext.current
    val uris = LocalUriHandler.current
    // The saved photo shows at once; GitHub is only asked now and then, to see whether it changed.
    val photo by produceState<ImageBitmap?>(null) {
        val avatar = DeveloperAvatar(context.applicationContext)
        value = withContext(Dispatchers.IO) { avatar.cached() }?.asImageBitmap()
        withContext(Dispatchers.IO) { avatar.refresh() }?.let { value = it.asImageBitmap() }
    }
    Page(stringResource(R.string.about_title)) {
        Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(112.dp).clip(RoundedCornerShape(28.dp)).background(colorResource(R.color.ic_launcher_background))) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(112.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(version)
                Chip(buildType)
            }
            Text(
                stringResource(R.string.about_description), style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            )
        }
        SettingsSection(stringResource(R.string.developer)) {
            SettingsItem(
                "rilclesaraiva", stringResource(R.string.about_dev_sub), Glyph.PERSON, Accent.PINK,
                onClick = { uris.openUri(PROFILE) }, image = photo,
            )
        }
        SettingsSection(stringResource(R.string.project)) {
            SettingsItem(stringResource(R.string.source_code), stringResource(R.string.about_source_sub), Glyph.CODE, Accent.BLUE, onClick = { uris.openUri(REPO) })
            SettingsItem(stringResource(R.string.whats_new), stringResource(R.string.about_news_sub), Glyph.NEWS, Accent.ORANGE, onClick = { uris.openUri("$REPO/blob/main/CHANGELOG.md") })
            SettingsItem(stringResource(R.string.report_problem), stringResource(R.string.about_bug_sub), Glyph.BUG, Accent.RED, onClick = { uris.openUri("$REPO/issues") })
        }
        SettingsSection(stringResource(R.string.legal)) {
            SettingsItem(stringResource(R.string.privacy), stringResource(R.string.about_privacy_sub), Glyph.SHIELD, Accent.GREEN, onClick = { uris.openUri("$PAGES/privacy") })
            SettingsItem(stringResource(R.string.terms), stringResource(R.string.about_terms_sub), Glyph.DOC, Accent.BLUE, onClick = { uris.openUri("$PAGES/terms") })
            SettingsItem(stringResource(R.string.licenses), stringResource(R.string.about_licenses_sub), Glyph.DOC, Accent.BLUE, onClick = { uris.openUri("$PAGES/licenses") })
        }
        SettingsSection(null) {
            SettingsItem(stringResource(R.string.support), stringResource(R.string.about_support_sub), Glyph.HEART, Accent.RED, onClick = { uris.openUri(REPO) })
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Chip(text: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, contentColor = MaterialTheme.colorScheme.onSurfaceVariant, shape = CircleShape) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
    }
}
