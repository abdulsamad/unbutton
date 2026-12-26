package dev.abdulsamad.unbutton.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.wake.WakeResult
import dev.abdulsamad.unbutton.wake.WakeResult.Outcome

@Composable
fun TestWakeScreen(result: WakeResult?, slowWaves: Boolean, onStart: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(24.dp)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Heading(R.string.test_wake_title)
                if (result != null) Result(result, slowWaves)
                Text(stringResource(R.string.test_wake_steps), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.test_wake_safety),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onStart, Modifier.padding(top = 16.dp).fillMaxWidth().heightIn(min = 56.dp)) {
                Text(
                    stringResource(if (result == null) R.string.test_wake_start else R.string.test_wake_again),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun Result(result: WakeResult, slowWaves: Boolean) {
    val woke = result.outcome == Outcome.WOKE
    val title = when (result.outcome) {
        Outcome.WOKE -> stringResource(R.string.result_woke, result.wokeAfterMs / 1000f)
        Outcome.TOO_SLOW -> stringResource(R.string.result_slow)
        Outcome.TOO_SOON -> stringResource(R.string.result_soon)
        Outcome.NOT_SEEN -> stringResource(R.string.result_not_seen)
        Outcome.SCREEN_STAYED_OFF -> stringResource(R.string.result_stayed_off)
    }
    val text = when (result.outcome) {
        Outcome.WOKE -> R.string.result_woke_text
        Outcome.TOO_SLOW -> if (slowWaves) R.string.result_slow_text_3 else R.string.result_slow_text
        Outcome.TOO_SOON -> R.string.result_soon_text
        Outcome.NOT_SEEN -> R.string.result_not_seen_text
        Outcome.SCREEN_STAYED_OFF -> R.string.result_stayed_off_text
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp).semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                color = if (woke) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
