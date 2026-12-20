package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.SettingsItem
import com.rephus.app.core.SettingsPanel
import com.rephus.app.core.SettingsSection
import com.rephus.app.data.Nudges
import com.rephus.app.data.Offline
import com.rephus.app.data.Weather
import com.rephus.app.data.inBackground
import java.util.Locale

/** Water reminder, the care tools and the city for the automatic rain check. */
@Composable
fun CareSettingsScreen(waterOn: Boolean, waterGoal: Int, onWater: (Boolean) -> Unit, onOpenCare: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val weather = remember { Weather(context) }
    var city by remember { mutableStateOf(weather.city()?.name) }
    Page(stringResource(R.string.care)) {
        SettingsSection(stringResource(R.string.water)) {
            SettingsItem(
                stringResource(R.string.water_on),
                stringResource(if (waterOn) R.string.water_goal_short else R.string.off, waterGoal),
                onClick = { onWater(!waterOn) },
                trailing = { Switch(waterOn, onWater) },
            )
            SettingsItem(
                stringResource(R.string.care_tools), stringResource(R.string.care_tools_sub),
                chevron = true, onClick = onOpenCare,
            )
        }
        SettingsSection(stringResource(R.string.weather)) {
            SettingsPanel(stringResource(R.string.weather_panel), city ?: stringResource(R.string.weather_none)) {
                WeatherBlock(weather) { city = it }
            }
        }
    }
}

/** The city for the automatic rain check. */
@Composable
private fun WeatherBlock(weather: Weather, onCity: (String?) -> Unit) {
    val context = LocalContext.current.applicationContext
    var city by remember { mutableStateOf(weather.city()?.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val uris = LocalUriHandler.current

    Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.weather_auto))
        if (city == null) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.city_hint)) })
            OutlinedButton(enabled = query.isNotBlank() && !busy, onClick = {
                busy = true
                inBackground({ weather.choose(query.trim(), Locale.getDefault().language) }) {
                    city = it?.name
                    failed = it == null
                    busy = false
                    onCity(city)
                    Nudges.schedule(context)
                }
            }) { Text(stringResource(R.string.use_city)) }
        } else {
            Text(city.orEmpty())
            if (weather.status.isNotEmpty()) Text(weather.status)
            TextButton(onClick = { weather.forget(); city = null; onCity(null); Nudges.schedule(context) }) {
                Text(stringResource(R.string.forget_city))
            }
        }
        if (failed) Text(stringResource(if (Offline.on) R.string.offline_is_on else R.string.weather_failed))
        TextButton(onClick = { uris.openUri("https://open-meteo.com/") }) { Text(stringResource(R.string.weather_credit)) }
    }
}
