package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page

/** [status] is a message about the last manual check; [url] is set when there is something to download. */
@Composable
fun UpdatesScreen(notices: Boolean, status: String, url: String, onNotices: (Boolean) -> Unit, onCheck: () -> Unit) {
    val uris = LocalUriHandler.current
    Page(stringResource(R.string.updates)) {
        Button(onClick = onCheck) { Text(stringResource(R.string.check_updates)) }
        if (status.isNotEmpty()) Text(status)
        if (url.isNotEmpty()) TextButton(onClick = { uris.openUri(url) }) { Text(stringResource(R.string.download)) }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(stringResource(R.string.update_notices))
            Switch(notices, onNotices)
        }
    }
}
