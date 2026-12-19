package com.rephus.app.features.magi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.data.MagiConfig
import com.rephus.app.data.PROVIDER_ANTHROPIC
import com.rephus.app.data.PROVIDER_OPENAI
import com.rephus.app.data.defaultBase

@Composable
fun MagiSettingsScreen(config: MagiConfig, onSave: (MagiConfig) -> Unit) {
    var provider by rememberSaveable { mutableStateOf(config.provider) }
    var base by rememberSaveable { mutableStateOf(config.baseUrl) }
    var model by rememberSaveable { mutableStateOf(config.model) }
    var key by rememberSaveable { mutableStateOf("") }
    var timeout by rememberSaveable { mutableStateOf(config.timeoutSec.toString()) }
    val full = Modifier.fillMaxWidth()

    Page(stringResource(R.string.magi_title)) {
        Text(stringResource(R.string.magi_privacy))
        listOf(PROVIDER_ANTHROPIC to R.string.provider_anthropic, PROVIDER_OPENAI to R.string.provider_openai)
            .forEach { (value, label) ->
                ListItem(
                    headlineContent = { Text(stringResource(label)) },
                    leadingContent = { RadioButton(provider == value, { provider = value; base = defaultBase(value) }) },
                    modifier = Modifier.clickable { provider = value; base = defaultBase(value) },
                )
            }
        OutlinedTextField(base, { base = it.trim() }, full, label = { Text(stringResource(R.string.magi_base)) })
        OutlinedTextField(model, { model = it.trim() }, full, label = { Text(stringResource(R.string.magi_model)) })
        OutlinedTextField(
            key, { key = it.trim() }, full, label = { Text(stringResource(R.string.magi_key)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        if (config.key.isNotBlank()) Text(stringResource(R.string.magi_key_saved))
        OutlinedTextField(
            timeout, { timeout = it.filter(Char::isDigit).take(3) }, full,
            label = { Text(stringResource(R.string.magi_timeout)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Button(
            enabled = base.startsWith("https://") && model.isNotBlank() && (timeout.toIntOrNull() ?: 0) in 5..300,
            onClick = { onSave(MagiConfig(provider, base, model, key.ifBlank { config.key }, timeout.toInt())) },
        ) { Text(stringResource(R.string.save)) }
    }
}
