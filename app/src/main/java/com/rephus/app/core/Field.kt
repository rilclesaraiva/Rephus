package com.rephus.app.core

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape

/** Rounded corners for every field of the app. */
private val FieldShape = RoundedCornerShape(16.dp)

/**
 * The app's text field (rule taken from BoomListener): rounded, and it loses focus when the
 * keyboard closes, so the cursor stops blinking while the keyboard is not in use.
 */
@Composable
fun RephusTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = false,
    minLines: Int = 1,
    shape: Shape = FieldShape,
) {
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    LaunchedEffect(focused) {
        if (!focused) return@LaunchedEffect
        var wasShown = false
        snapshotFlow { ime.getBottom(density) > 0 }.collect { shown ->
            // Keyboard went away (back, gesture): leave the field.
            if (wasShown && !shown) focus.clearFocus(force = true)
            wasShown = shown
        }
    }
    OutlinedTextField(
        value, onValueChange, modifier.onFocusChanged { focused = it.isFocused },
        enabled = enabled, label = label, placeholder = placeholder, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, singleLine = singleLine, minLines = minLines, shape = shape,
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
        ),
    )
}

/** A tap outside any field takes the focus away (and so closes the keyboard); events are not consumed. */
fun Modifier.clearFocusOnTapOutside(): Modifier = composed {
    val focus = LocalFocusManager.current
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitPointerEvent(PointerEventPass.Initial)
                if (down.changes.all { it.pressed && !it.previousPressed }) {
                    val up = awaitPointerEvent(PointerEventPass.Initial)
                    if (up.changes.all { !it.pressed }) focus.clearFocus()
                }
            }
        }
    }
}

/** The system time input focuses its hour field by itself, which opens the keyboard; this one stays quiet until touched. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun QuietTimeInput(state: androidx.compose.material3.TimePickerState) {
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(120)
        focus.clearFocus(force = true)
    }
    androidx.compose.material3.TimeInput(state)
}
