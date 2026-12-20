package com.rephus.app.features.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.CollapsePanel
import com.rephus.app.core.RephusSheet
import com.rephus.app.core.SheetAction
import com.rephus.app.core.SheetTitle

@Composable
fun UpdateNotice(
    version: String,
    url: String,
    onLater: () -> Unit,
    onSnoozeWeek: () -> Unit,
    onSnoozeMonth: () -> Unit,
    onSkip: () -> Unit,
) {
    val uris = LocalUriHandler.current
    RephusSheet(onDismiss = onLater) {
        SheetTitle(stringResource(R.string.update_available, version))
        Button(onClick = { closeThen { uris.openUri(url); onLater() } }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.download))
        }
        TextButton(onClick = { dismiss() }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.not_now)) }
        CollapsePanel(stringResource(R.string.remind_options)) {
            SheetAction(stringResource(R.string.in_a_week)) { closeThen(onSnoozeWeek) }
            SheetAction(stringResource(R.string.in_a_month)) { closeThen(onSnoozeMonth) }
            SheetAction(stringResource(R.string.skip_version)) { closeThen(onSkip) }
        }
    }
}
