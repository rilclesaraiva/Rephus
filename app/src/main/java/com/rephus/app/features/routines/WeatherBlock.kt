package com.rephus.app.features.routines

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.rephus.app.R
import com.rephus.app.data.Nudges
import com.rephus.app.data.Weather
import com.rephus.app.data.inBackground
import java.util.Locale

/** The city for the automatic rain check. */
@Composable
internal fun WeatherBlock() {
    val context = LocalContext.current.applicationContext
    val weather = remember { Weather(context) }
    var city by remember { mutableStateOf(weather.city()?.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val uris = LocalUriHandler.current

    Text(stringResource(R.string.weather_auto))
    if (city == null) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.city_hint)) })
        OutlinedButton(enabled = query.isNotBlank() && !busy, onClick = {
            busy = true
            inBackground({ weather.choose(query.trim(), Locale.getDefault().language) }) {
                city = it?.name
                failed = it == null
                busy = false
                Nudges.schedule(context)
            }
        }) { Text(stringResource(R.string.use_city)) }
    } else {
        Text(city.orEmpty())
        if (weather.status.isNotEmpty()) Text(weather.status)
        TextButton(onClick = { weather.forget(); city = null; Nudges.schedule(context) }) {
            Text(stringResource(R.string.forget_city))
        }
    }
    if (failed) Text(stringResource(R.string.weather_failed))
    TextButton(onClick = { uris.openUri("https://open-meteo.com/") }) { Text(stringResource(R.string.weather_credit)) }
}
