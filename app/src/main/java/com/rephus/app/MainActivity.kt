package com.rephus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.rephus.app.core.RephusTheme
import com.rephus.app.features.now.NowScreen
import com.rephus.app.features.settings.AboutScreen
import com.rephus.app.features.settings.SettingsScreen

private enum class Route { NOW, SETTINGS, ABOUT }

/** Entry point: the only place that knows every feature and navigates between them. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RephusTheme {
                var route by rememberSaveable { mutableStateOf(Route.NOW) }
                BackHandler(enabled = route != Route.NOW) {
                    route = if (route == Route.ABOUT) Route.SETTINGS else Route.NOW
                }
                when (route) {
                    Route.NOW -> NowScreen(onOpenSettings = { route = Route.SETTINGS })
                    Route.SETTINGS -> SettingsScreen(
                        version = BuildConfig.VERSION_NAME,
                        onOpenAbout = { route = Route.ABOUT },
                    )
                    Route.ABOUT -> AboutScreen(
                        version = BuildConfig.VERSION_NAME,
                        buildType = BuildConfig.BUILD_TYPE.uppercase(),
                    )
                }
            }
        }
    }
}
