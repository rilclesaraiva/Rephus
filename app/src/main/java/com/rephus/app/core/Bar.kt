package com.rephus.app.core

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rephus.app.R

/** The four places the person lives in; every other screen is reached from one of them. */
enum class Tab { NOW, TODAY, RESULTS, MENU }

@Composable
fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.navigationBars).padding(top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            val color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            val label = stringResource(
                when (tab) {
                    Tab.NOW -> R.string.now_title
                    Tab.TODAY -> R.string.today_title
                    Tab.RESULTS -> R.string.results
                    Tab.MENU -> R.string.menu
                },
            )
            Column(
                Modifier.selectable(on, role = Role.Tab, onClick = { onSelect(tab) }).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(if (on) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Canvas(Modifier.size(24.dp)) { drawTab(tab, color) }
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}

private fun DrawScope.drawTab(tab: Tab, color: Color) {
    val w = size.width
    val line = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
    when (tab) {
        Tab.NOW -> {
            drawCircle(color, radius = w * 0.42f, style = line)
            drawCircle(color, radius = w * 0.14f)
        }
        Tab.TODAY -> {
            drawRoundRect(color, Offset(w * 0.1f, w * 0.18f), Size(w * 0.8f, w * 0.72f), CornerRadius(w * 0.12f), style = line)
            drawLine(color, Offset(w * 0.1f, w * 0.42f), Offset(w * 0.9f, w * 0.42f), line.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.3f, w * 0.06f), Offset(w * 0.3f, w * 0.26f), line.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.7f, w * 0.06f), Offset(w * 0.7f, w * 0.26f), line.width, StrokeCap.Round)
        }
        Tab.RESULTS -> {
            listOf(0.2f to 0.45f, 0.45f to 0.85f, 0.7f to 0.62f).forEach { (x, h) ->
                drawRoundRect(color, Offset(w * x, w * (0.95f - h)), Size(w * 0.18f, w * h), CornerRadius(w * 0.05f))
            }
        }
        Tab.MENU -> listOf(0.25f, 0.5f, 0.75f).forEach {
            drawLine(color, Offset(w * 0.15f, w * it), Offset(w * 0.85f, w * it), line.width, StrokeCap.Round)
        }
    }
}

/** The round "+" that starts a new task. */
@Composable
fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.new_task)
    Box(
        modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            val w = size.width
            drawLine(Color.White, Offset(w * 0.15f, w / 2), Offset(w * 0.85f, w / 2), w * 0.1f, StrokeCap.Round)
            drawLine(Color.White, Offset(w / 2, w * 0.15f), Offset(w / 2, w * 0.85f), w * 0.1f, StrokeCap.Round)
        }
    }
}

/**
 * The four top-level screens side by side: dragging sideways shows the neighbour while the finger moves
 * and settles on it. [route] and the pager follow each other.
 */
@Composable
fun <R> TabPager(route: R, onRoute: (R) -> Unit, order: List<R>, screen: @Composable (R) -> Unit) {
    val state = androidx.compose.foundation.pager.rememberPagerState(initialPage = order.indexOf(route).coerceAtLeast(0)) { order.size }
    androidx.compose.runtime.LaunchedEffect(route) {
        val page = order.indexOf(route)
        if (page >= 0 && page != state.currentPage) state.animateScrollToPage(page)
    }
    androidx.compose.runtime.LaunchedEffect(state) {
        androidx.compose.runtime.snapshotFlow { state.settledPage }.collect { onRoute(order[it]) }
    }
    androidx.compose.foundation.pager.HorizontalPager(state, Modifier.fillMaxSize()) { screen(order[it]) }
}
