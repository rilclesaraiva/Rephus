package com.rephus.app.features.care

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.rephus.app.R
import com.rephus.app.data.parseCents
import java.text.NumberFormat

/** [lastMealHours] is null when no meal was logged yet; amounts are in cents. */
@Composable
fun FoodSection(
    lastMealHours: Long?,
    week: Long,
    month: Long,
    onMeal: () -> Unit,
    onSpend: (Long) -> Unit,
) {
    var amount by rememberSaveable { mutableStateOf("") }
    val money = NumberFormat.getCurrencyInstance()

    SectionTitle(R.string.food)
    lastMealHours?.let { Text(stringResource(R.string.last_meal, it)) }
    Button(onClick = onMeal) { Text(stringResource(R.string.ate_now)) }
    Text(stringResource(R.string.delivery_total, money.format(week / 100.0), money.format(month / 100.0)))
    OutlinedTextField(
        amount, { amount = it.take(10) }, Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.delivery_amount)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    TextButton(enabled = parseCents(amount) != null, onClick = { parseCents(amount)?.let(onSpend); amount = "" }) {
        Text(stringResource(R.string.save))
    }
}
