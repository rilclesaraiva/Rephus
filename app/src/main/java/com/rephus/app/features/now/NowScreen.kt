package com.rephus.app.features.now

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page

@Composable
fun NowScreen(onOpenSettings: () -> Unit) {
    Page(stringResource(R.string.now_title)) {
        Text(stringResource(R.string.now_empty))
        TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.settings_title)) }
    }
}
