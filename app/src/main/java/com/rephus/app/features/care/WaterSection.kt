package com.rephus.app.features.care

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.rephus.app.R
import com.rephus.app.data.WaterPlan
import com.rephus.app.data.goalFor
import com.rephus.app.data.suggestedWater
import java.time.LocalDate

@Composable
fun WaterSection(plan: WaterPlan, drunk: Int, onSave: (WaterPlan) -> Unit, onDrink: () -> Unit) {
    var weight by rememberSaveable { mutableStateOf(if (plan.weight > 0) plan.weight.toString() else "") }
    var goal by rememberSaveable { mutableStateOf(plan.goal.toString()) }
    val today = LocalDate.now()
    val number = KeyboardOptions(keyboardType = KeyboardType.Number)

    SectionTitle(R.string.water)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(stringResource(R.string.water_on))
        Switch(plan.on, { onSave(plan.copy(on = it)) })
    }
    if (!plan.on) return
    Text(stringResource(R.string.water_today, drunk, plan.goalFor(today)))
    LinearProgressIndicator({ (drunk.toFloat() / plan.goalFor(today)).coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
    Button(onClick = onDrink) { Text(stringResource(R.string.drank_glass)) }
    FilterChip(
        plan.hardDay == today,
        { onSave(plan.copy(hardDay = if (plan.hardDay == today) null else today)) },
        label = { Text(stringResource(R.string.hard_day)) },
    )
    OutlinedTextField(
        weight,
        { text ->
            weight = text.filter(Char::isDigit).take(3)
            weight.toIntOrNull()?.takeIf { it in 30..250 }?.let { goal = suggestedWater(it).toString() }
        },
        Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.weight_kg)) }, keyboardOptions = number,
    )
    OutlinedTextField(
        goal, { goal = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.water_goal)) }, keyboardOptions = number,
    )
    Text(stringResource(R.string.water_caution))
    TextButton(
        enabled = (goal.toIntOrNull() ?: 0) in 500..6000,
        onClick = { onSave(plan.copy(weight = weight.toIntOrNull() ?: 0, goal = goal.toInt())) },
    ) { Text(stringResource(R.string.save)) }
}
