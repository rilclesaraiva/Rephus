package com.rephus.app.features.care

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page

/** Optional self-care tools; each section is independent. */
@Composable
fun CareScreen(content: @Composable ColumnScope.() -> Unit) {
    Page(stringResource(R.string.care), content)
}

@Composable
internal fun SectionTitle(text: Int) {
    Spacer(Modifier.height(24.dp))
    Text(stringResource(text), style = MaterialTheme.typography.titleLarge)
}
