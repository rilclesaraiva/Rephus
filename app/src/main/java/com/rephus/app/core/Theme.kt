package com.rephus.app.core

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(primary = Color(0xFFA6461F))
private val Dark = darkColorScheme(primary = Color(0xFFFFB59A))

/** Dark with true black backgrounds, for OLED screens. */
private val Amoled = Dark.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF080808),
    surfaceContainer = Color(0xFF0F0F0F),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF1E1E1E),
)

/** The saved theme name ("system", "light", "dark" or "amoled") says whether the screen is dark. */
fun themeIsDark(name: String, systemDark: Boolean): Boolean = when (name) {
    "light" -> false
    "dark", "amoled" -> true
    else -> systemDark
}

@Composable
fun RephusTheme(name: String = "system", content: @Composable () -> Unit) {
    val dark = themeIsDark(name, isSystemInDarkTheme())
    MaterialTheme(
        colorScheme = when {
            !dark -> Light
            name == "amoled" -> Amoled
            else -> Dark
        },
        content = content,
    )
}
