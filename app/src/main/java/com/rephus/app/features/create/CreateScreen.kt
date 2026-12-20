package com.rephus.app.features.create

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.RephusCard
import com.rephus.app.core.TaskBadge
import com.rephus.app.core.TaskColor
import com.rephus.app.core.TaskIcon

/** What the "+" button can start. The first two open the task form; the rest go where those things are set up. */
enum class CreateTarget { ONCE, REPEAT, WAKE, LEAVE, SLEEP, DECIDE }

@Composable
fun CreateScreen(onPick: (CreateTarget) -> Unit) {
    Page(stringResource(R.string.create_title)) {
        Choice(CreateTarget.ONCE, TaskIcon.CHECK, TaskColor.RED, R.string.create_once, R.string.create_once_sub, onPick)
        Spacer(Modifier.height(12.dp))
        Choice(CreateTarget.REPEAT, TaskIcon.CLOCK, TaskColor.BLUE, R.string.create_repeat, R.string.create_repeat_sub, onPick)
        Text(
            stringResource(R.string.create_templates).uppercase(), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 28.dp, bottom = 12.dp),
        )
        Choice(CreateTarget.WAKE, TaskIcon.SUN, TaskColor.ORANGE, R.string.on_waking, R.string.create_wake_sub, onPick)
        Spacer(Modifier.height(12.dp))
        Choice(CreateTarget.LEAVE, TaskIcon.WORK, TaskColor.BLUE, R.string.get_ready, R.string.create_leave_sub, onPick)
        Spacer(Modifier.height(12.dp))
        Choice(CreateTarget.SLEEP, TaskIcon.MOON, TaskColor.PURPLE, R.string.going_to_bed, R.string.create_sleep_sub, onPick)
        Spacer(Modifier.height(12.dp))
        Choice(CreateTarget.DECIDE, TaskIcon.BOLT, TaskColor.RED, R.string.decide_magi, R.string.create_decide_sub, onPick)
    }
}

@Composable
private fun Choice(
    target: CreateTarget, icon: TaskIcon, color: TaskColor, title: Int, subtitle: Int, onPick: (CreateTarget) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onPick(target) }.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TaskBadge(icon, color, 44.dp)
        androidx.compose.foundation.layout.Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
