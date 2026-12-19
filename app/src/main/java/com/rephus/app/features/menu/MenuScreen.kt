package com.rephus.app.features.menu

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.rephus.app.R
import com.rephus.app.core.Page

/** Everything that is not "the one thing to do now". Each entry is a label and where it goes. */
@Composable
fun MenuScreen(entries: List<Pair<String, () -> Unit>>) {
    Page(stringResource(R.string.menu)) {
        entries.forEach { (label, open) ->
            ListItem(headlineContent = { Text(label) }, modifier = Modifier.clickable(onClick = open))
        }
    }
}
