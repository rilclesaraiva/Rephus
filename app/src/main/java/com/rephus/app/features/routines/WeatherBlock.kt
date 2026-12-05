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
import com.rephus.app.data.Forecast
import com.rephus.app.data.RAIN_EXTRA_MINUTES
import com.rephus.app.data.RAIN_WORTH_WARNING
import com.rephus.app.data.Weather
import com.rephus.app.data.inBackground
import com.rephus.app.data.nextOccurrence
import java.time.ZonedDateTime
import java.util.Locale

/** Rain check for the departure typed above. [onAddMinutes] adds time to get ready. */
@Composable
internal fun WeatherBlock(hour: Int, minute: Int, onAddMinutes: (Int) -> Unit) {
    val context = LocalContext.current
    val weather = remember { Weather(context.applicationContext) }
    var city by remember { mutableStateOf(weather.city()?.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var forecast by remember(hour, minute, city) { mutableStateOf<Forecast?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val uris = LocalUriHandler.current

    if (city == null) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.city_hint)) })
        OutlinedButton(enabled = query.isNotBlank() && !busy, onClick = {
            busy = true
            inBackground({ weather.choose(query.trim(), Locale.getDefault().language) }) {
                city = it?.name
                failed = it == null
                busy = false
            }
        }) { Text(stringResource(R.string.use_city)) }
    } else {
        Text(city.orEmpty())
        OutlinedButton(enabled = !busy, onClick = {
            busy = true
            val departure = nextOccurrence(ZonedDateTime.now(), hour, minute, emptySet()).toLocalDateTime()
            inBackground({ weather.forecast(departure) }) {
                forecast = it
                failed = it == null
                busy = false
            }
        }) { Text(stringResource(R.string.check_rain)) }
        TextButton(onClick = { weather.forget(); city = null }) { Text(stringResource(R.string.forget_city)) }
    }
    if (failed) Text(stringResource(R.string.weather_failed))
    forecast?.let { result ->
        Text(stringResource(R.string.rain_chance, result.rain))
        result.maxTemperature?.let { Text(stringResource(R.string.max_temperature, Math.round(it))) }
        if (result.rain >= RAIN_WORTH_WARNING) {
            TextButton(onClick = { onAddMinutes(RAIN_EXTRA_MINUTES); forecast = null }) {
                Text(stringResource(R.string.add_rain_minutes, RAIN_EXTRA_MINUTES))
            }
        }
    }
    TextButton(onClick = { uris.openUri("https://open-meteo.com/") }) { Text(stringResource(R.string.weather_credit)) }
}
