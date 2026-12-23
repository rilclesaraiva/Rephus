package com.rephus.app.features.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rephus.app.core.formatTime
import com.rephus.app.data.Task
import com.rephus.app.data.endMinute
import com.rephus.app.data.layoutSlots
import com.rephus.app.data.minutes
import com.rephus.app.data.overlapsAny
import com.rephus.app.data.snapped
import com.rephus.app.data.startMinute
import kotlin.math.roundToInt

private const val MIN_LENGTH = 15
private val LABEL = 44.dp

/**
 * The day as a grid of hours (1 dp per minute). Hold a block and drag to move it, drag its bottom edge to
 * change how long it takes. A change that would touch another task goes back to where it was.
 */
@Composable
fun DayTimeline(
    tasks: List<Task>,
    nowMinute: Int?,
    onOpen: (Int) -> Unit,
    onChange: (Task, Int, Int, Int) -> Unit,
) {
    val density = LocalDensity.current
    val perMinute = with(density) { 1.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val line = MaterialTheme.colorScheme.outlineVariant
    BoxWithConstraints(Modifier.fillMaxWidth().height(1440.dp)) {
        val blocksWidth: Dp = maxWidth - LABEL
        for (h in 0..23) {
            Text(
                "%02d:00".format(h), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.offset(y = (h * 60).dp).width(LABEL),
            )
            Box(Modifier.offset(x = LABEL, y = (h * 60).dp + 7.dp).width(blocksWidth).height(1.dp).background(line))
        }
        nowMinute?.let {
            Box(Modifier.offset(x = LABEL, y = it.dp + 7.dp).width(blocksWidth).height(2.dp).background(MaterialTheme.colorScheme.primary))
        }
        layoutSlots(tasks).forEach { slot ->
            val task = slot.task
            var moveBy by remember(task.id, task.hour, task.minute, task.durationMin) { mutableFloatStateOf(0f) }
            var growBy by remember(task.id, task.hour, task.minute, task.durationMin) { mutableFloatStateOf(0f) }
            var refused by remember(task.id) { mutableStateOf(false) }
            val length = (task.minutes() + growBy / perMinute).roundToInt().coerceAtLeast(MIN_LENGTH)
            val start = (task.startMinute() + moveBy / perMinute).roundToInt()
            val width = blocksWidth / slot.columns
            val color = if (refused) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
            Box(
                Modifier
                    .offset(x = LABEL + width * slot.column, y = start.dp + 7.dp)
                    .width(width - 2.dp).height(length.dp)
                    .clip(RoundedCornerShape(12.dp)).background(color)
                    .clickable { onOpen(task.id) }
                    .pointerInput(task.id, task.hour, task.minute, task.durationMin) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
                            onDrag = { change, amount -> change.consume(); moveBy += amount.y },
                            onDragEnd = {
                                val to = snapped(task.startMinute() + (moveBy / perMinute).roundToInt(), task.minutes())
                                moveBy = 0f
                                if (to != task.startMinute()) {
                                    if (overlapsAny(tasks, task.id, to, to + task.minutes())) refused = true
                                    else { refused = false; onChange(task, to / 60, to % 60, task.durationMin) }
                                }
                            },
                            onDragCancel = { moveBy = 0f },
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(task.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 2)
                if (length >= 40) {
                    Text(
                        formatTime(LocalContext.current, start / 60, start % 60) + " · " + length + " min",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.align(Alignment.BottomStart),
                    )
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(18.dp).pointerInput(task.id, task.hour, task.minute, task.durationMin) {
                        detectDragGestures(
                            onDrag = { change, amount -> change.consume(); growBy += amount.y },
                            onDragEnd = {
                                val newLength = ((task.minutes() + growBy / perMinute).roundToInt() / 5 * 5).coerceIn(MIN_LENGTH, 1440 - task.startMinute())
                                growBy = 0f
                                if (newLength != task.minutes()) {
                                    if (overlapsAny(tasks, task.id, task.startMinute(), task.startMinute() + newLength)) refused = true
                                    else { refused = false; onChange(task, task.hour, task.minute, newLength) }
                                }
                            },
                            onDragCancel = { growBy = 0f },
                        )
                    },
                ) {
                    Box(Modifier.align(Alignment.Center).size(width = 32.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f)))
                }
            }
        }
    }
}
