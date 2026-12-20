package com.rephus.app.features.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.formatTime
import com.rephus.app.data.Task

/** Where each row of the menu goes. */
enum class MenuTarget { INBOX, ALL_TASKS, ROUTINES, CARE, FOCUS, DECIDE, SETTINGS, ABOUT }

private val AnchorColors = mapOf(
    "wake" to Color(0xFFF0A030), "leave" to Color(0xFF4A90E2),
    "commute" to Color(0xFF4A90E2), "sleep" to Color(0xFF9B6BE0),
)

/** Everything that is not "the one thing to do now", in rounded blocks. */
@Composable
fun MenuScreen(inbox: Int, tasks: List<Task>, onOpen: (MenuTarget) -> Unit, onEdit: (Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    Page(stringResource(R.string.menu)) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(stringResource(R.string.search_tasks)) },
            shape = RoundedCornerShape(50),
        )
        Spacer(Modifier.height(16.dp))
        if (query.isNotBlank()) {
            val found = tasks.filter { it.title.contains(query.trim(), ignoreCase = true) }
            if (found.isEmpty()) Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Block {
                found.forEach { MenuRow(it.title, formatTime(context, it.hour, it.minute)) { onEdit(it.id) } }
            }
            return@Page
        }
        Block {
            MenuRow(stringResource(R.string.inbox_count, inbox)) { onOpen(MenuTarget.INBOX) }
            MenuRow(stringResource(R.string.all_tasks)) { onOpen(MenuTarget.ALL_TASKS) }
            MenuRow(stringResource(R.string.routines)) { onOpen(MenuTarget.ROUTINES) }
        }
        Spacer(Modifier.height(16.dp))
        Block {
            MenuRow(stringResource(R.string.care)) { onOpen(MenuTarget.CARE) }
            MenuRow(stringResource(R.string.focus_title)) { onOpen(MenuTarget.FOCUS) }
            MenuRow(stringResource(R.string.decide_magi)) { onOpen(MenuTarget.DECIDE) }
        }
        val anchors = tasks.filter { it.area in AnchorColors }.sortedWith(compareBy({ it.hour }, { it.minute }))
        if (anchors.isNotEmpty()) {
            Text(
                stringResource(R.string.today_routines), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
            )
            Block {
                anchors.forEach { MenuRow(it.title, formatTime(context, it.hour, it.minute), AnchorColors[it.area]) { onEdit(it.id) } }
            }
        }
        Spacer(Modifier.height(16.dp))
        Block {
            MenuRow(stringResource(R.string.settings_title)) { onOpen(MenuTarget.SETTINGS) }
            MenuRow(stringResource(R.string.about_title)) { onOpen(MenuTarget.ABOUT) }
        }
    }
}

@Composable
private fun Block(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
        content()
    }
}

@Composable
private fun MenuRow(label: String, detail: String? = null, dot: Color? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dot != null) Box(Modifier.padding(end = 12.dp).size(10.dp).clip(CircleShape).background(dot))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
        if (detail != null) Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
}
