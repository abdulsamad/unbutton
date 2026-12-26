package dev.abdulsamad.unbutton.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.abdulsamad.unbutton.R

/** What to do about a phone that is off, which the app itself cannot help with. */
@Composable
fun GuideScreen() {
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Heading(R.string.guide_title)
            Text(stringResource(R.string.guide_text), style = MaterialTheme.typography.bodyLarge)
            Tip(R.string.guide_charge_title, R.string.guide_charge_text)
            Tip(R.string.guide_double_tap_title, R.string.guide_double_tap_text, dependsOnPhone = true)
            Tip(R.string.guide_schedule_title, R.string.guide_schedule_text, dependsOnPhone = true)
            Tip(R.string.guide_plug_title, R.string.guide_plug_text, dependsOnPhone = true)
            Tip(R.string.guide_repair_title, R.string.guide_repair_text)
        }
    }
}

@Composable
private fun Tip(@StringRes title: Int, @StringRes text: Int, dependsOnPhone: Boolean = false) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (dependsOnPhone) {
                Text(
                    stringResource(R.string.guide_depends),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
