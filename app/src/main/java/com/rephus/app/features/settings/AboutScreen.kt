package com.rephus.app.features.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page

private const val PROFILE = "https://github.com/rilclesaraiva"
private const val REPO = "$PROFILE/Rephus"
private const val PAGES = "https://rilclesaraiva.github.io/Rephus"

@Composable
fun AboutScreen(version: String, buildType: String) {
    Page(stringResource(R.string.about_title)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(108.dp).clip(RoundedCornerShape(28.dp))
                    .background(colorResource(R.color.ic_launcher_background)),
            ) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(108.dp))
            }
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(version) })
                AssistChip(onClick = {}, label = { Text(buildType) })
            }
            Text(stringResource(R.string.about_description), textAlign = TextAlign.Center)
        }
        Section(R.string.developer)
        Link("rilclesaraiva · Brasil", PROFILE)
        Section(R.string.project)
        Link(stringResource(R.string.source_code), REPO)
        Link(stringResource(R.string.whats_new), "$REPO/blob/main/CHANGELOG.md")
        Link(stringResource(R.string.report_problem), "$REPO/issues")
        Section(R.string.legal)
        Link(stringResource(R.string.privacy), "$PAGES/privacy")
        Link(stringResource(R.string.terms), "$PAGES/terms")
        Link(stringResource(R.string.licenses), "$PAGES/licenses")
        Link(stringResource(R.string.support), REPO)
    }
}

@Composable
private fun Section(title: Int) = Text(
    stringResource(title),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 24.dp),
)

@Composable
private fun Link(label: String, url: String) {
    val uris = LocalUriHandler.current
    ListItem(headlineContent = { Text(label) }, modifier = Modifier.clickable { uris.openUri(url) })
}
