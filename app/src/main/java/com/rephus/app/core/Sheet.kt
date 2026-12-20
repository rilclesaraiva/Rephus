package com.rephus.app.core

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** The sheet never reaches the top of the screen: the strip left over shows it can be pulled down. */
private const val MAX_SHEET_FRACTION = 0.88f

/**
 * The bottom sheet used for every pop-up in the app (never AlertDialog). It closes by
 * pulling down, without an X, and "back" also slides it down instead of using the
 * system shrink animation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RephusSheet(onDismiss: () -> Unit, content: @Composable RephusSheetScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val dismiss by rememberUpdatedState(onDismiss)
    // Slides the sheet down and only then runs [then].
    val closeThen: (() -> Unit) -> Unit = { then -> scope.launch { state.hide() }.invokeOnCompletion { then() } }
    ModalBottomSheet(
        onDismissRequest = { dismiss() },
        sheetState = state,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false),
    ) {
        BackHandler { closeThen { dismiss() } }
        val maxHeight = LocalConfiguration.current.screenHeightDp.dp * MAX_SHEET_FRACTION
        Column(
            Modifier
                .heightIn(max = maxHeight)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            RephusSheetScopeImpl { then -> closeThen(then ?: { dismiss() }) }.content()
        }
    }
}

/**
 * What the content of a [RephusSheet] can do: close the sheet sliding down. It is not a
 * ColumnScope on purpose: that scope is a layout DSL marker and would forbid calling these
 * from inside a Row or a CollapsePanel.
 */
interface RephusSheetScope {
    /** Slides the sheet down, then calls the dismiss callback. */
    fun dismiss()

    /** Slides the sheet down, then runs [action]. The action is responsible for hiding the sheet's state. */
    fun closeThen(action: () -> Unit)
}

private class RephusSheetScopeImpl(private val close: ((() -> Unit)?) -> Unit) : RephusSheetScope {
    override fun dismiss() = close(null)
    override fun closeThen(action: () -> Unit) = close(action)
}

@Composable
fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
}

/** One tappable option row inside a sheet. */
@Composable
fun SheetAction(text: String, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
    )
}

/** Confirmation in a bottom sheet. [onConfirm] must also hide the sheet's state. */
@Composable
fun ConfirmSheet(
    title: String?,
    text: String?,
    confirm: String,
    cancel: String,
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    RephusSheet(onDismiss) {
        if (title != null) SheetTitle(title)
        if (text != null) Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 16.dp))
        Button(
            onClick = { closeThen(onConfirm) },
            modifier = Modifier.fillMaxWidth(),
            colors = if (danger) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError) else ButtonDefaults.buttonColors(),
        ) { Text(confirm) }
        TextButton(onClick = { dismiss() }, modifier = Modifier.fillMaxWidth()) { Text(cancel) }
    }
}

/**
 * A collapsible row: always starts closed, shows the title and what is chosen ([summary]),
 * turns the arrow and opens the options right below. The state is not saved on purpose,
 * so leaving the screen closes it.
 */
@Composable
fun CollapsePanel(title: String, summary: String? = null, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 180f else 0f, label = "panelArrow")
    val arrow = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().animateContentSize()) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = arrow)
            }
            Canvas(Modifier.size(24.dp).rotate(rotation)) {
                val w = size.width
                val h = size.height
                val stroke = 2.dp.toPx()
                drawLine(arrow, Offset(w * 0.25f, h * 0.4f), Offset(w * 0.5f, h * 0.65f), stroke, StrokeCap.Round)
                drawLine(arrow, Offset(w * 0.5f, h * 0.65f), Offset(w * 0.75f, h * 0.4f), stroke, StrokeCap.Round)
            }
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(content = content)
        }
    }
}
