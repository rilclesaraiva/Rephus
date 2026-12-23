package com.rephus.app.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rephus.app.R
import com.rephus.app.core.Page
import com.rephus.app.core.RephusCard
import com.rephus.app.data.Autonomy
import com.rephus.app.data.MIN_DECISIONS
import com.rephus.app.data.eligible

/** Which kinds of change Claude may apply by itself. The app only offers; the person decides (contract 13.12.3). */
@Composable
fun ReleaseScreen(onLog: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val autonomy = remember { Autonomy(context) }
    var tick by remember { mutableIntStateOf(0) }
    tick.let { }
    Page(stringResource(R.string.release_title)) {
        Text(stringResource(R.string.release_sub), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        listOf("move" to R.string.kind_move, "step" to R.string.kind_step).forEach { (kind, name) ->
            val tally = autonomy.tally(kind)
            val released = autonomy.released(kind)
            val suspended = !released && autonomy.suspendedAt(kind) > 0
            RephusCard(Modifier.padding(bottom = 10.dp)) {
                Text(stringResource(name), style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        released -> stringResource(R.string.release_on_sub)
                        suspended && tally.total == 0 -> stringResource(R.string.release_suspended_sub)
                        tally.total == 0 -> stringResource(R.string.release_none)
                        else -> stringResource(R.string.release_counts, tally.total, (tally.rate * 100).toInt())
                    },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (!released) {
                    LinearProgressIndicator(
                        progress = { (tally.total.toFloat() / MIN_DECISIONS).coerceAtMost(1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                    if (tally.total < MIN_DECISIONS) {
                        Text(
                            stringResource(R.string.release_learning, tally.total, MIN_DECISIONS),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (released) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ autonomy.revoke(kind); tick++ }, Modifier.weight(1f)) { Text(stringResource(R.string.release_back)) }
                        OutlinedButton(onLog, Modifier.weight(1f)) { Text(stringResource(R.string.release_log)) }
                    }
                } else if (eligible(tally, kind)) {
                    Button({ autonomy.release(kind); tick++ }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.release_do)) }
                }
            }
        }
        RephusCard(Modifier.padding(bottom = 10.dp)) {
            Text(stringResource(R.string.kind_create), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.release_create_sub), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
