package com.rephus.app.features.magi

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.rephus.app.data.MagiProfileStore
import java.util.Locale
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
import com.rephus.app.core.PanelChoice
import com.rephus.app.core.SettingsPanel
import com.rephus.app.core.SettingsSection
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
    val context = LocalContext.current
    val lang = if (Locale.getDefault().language == "pt") "pt" else "en"
    val profiles = remember { MagiProfileStore(context.applicationContext) }
    var active by remember { mutableStateOf(profiles.activeId) }
    var message by remember { mutableStateOf(0) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = profiles.import(context, uri, lang)
            message = if (ok) R.string.profile_done else R.string.profile_bad
            if (ok) active = profiles.activeId
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) message = if (profiles.export(context, uri, lang)) R.string.profile_exported else R.string.profile_bad
    }

    Page(stringResource(R.string.magi_title)) {
        Text(stringResource(R.string.magi_privacy))
        val providers = listOf(PROVIDER_ANTHROPIC to R.string.provider_anthropic, PROVIDER_OPENAI to R.string.provider_openai)
        SettingsSection(null) {
            SettingsPanel(
                stringResource(R.string.magi_provider),
                stringResource(providers.firstOrNull { it.first == provider }?.second ?: R.string.provider_anthropic),
            ) {
                providers.forEach { (value, label) ->
                    PanelChoice(stringResource(label), provider == value) { provider = value; base = defaultBase(value) }
                }
            }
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
        val choices = listOf("default" to stringResource(R.string.profile_default), "life" to stringResource(R.string.profile_life)).plus(
            profiles.custom()?.let { listOf("custom" to stringResource(R.string.profile_custom, it.name)) }.orEmpty(),
        )
        SettingsSection(null) {
            SettingsPanel(stringResource(R.string.magi_profile), choices.firstOrNull { it.first == active }?.second) {
                choices.forEach { (id, label) -> PanelChoice(label, active == id) { profiles.activeId = id; active = id } }
            }
        }
        TextButton(onClick = { import.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.profile_import)) }
        TextButton(onClick = { export.launch("magi_profile.json") }) { Text(stringResource(R.string.profile_export)) }
        if (message != 0) Text(stringResource(message))
        Button(
            enabled = base.startsWith("https://") && model.isNotBlank() && (timeout.toIntOrNull() ?: 0) in 5..300,
            onClick = { onSave(MagiConfig(provider, base, model, key.ifBlank { config.key }, timeout.toInt())) },
        ) { Text(stringResource(R.string.save)) }
    }
}
