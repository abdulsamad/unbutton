package dev.abdulsamad.unbutton.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.settings.SettingsStore
import dev.abdulsamad.unbutton.update.AppVersion
import dev.abdulsamad.unbutton.update.UpdateChecks
import dev.abdulsamad.unbutton.update.UpdateInstaller
import kotlin.math.roundToInt

/** Status with a Fix button for each problem, then the settings and tests. [log] is null in release builds. */
@Composable
fun MainScreen(
    access: SystemAccess,
    updates: UpdateStatus,
    settings: SettingsStore,
    waveSupported: Boolean,
    log: String?,
    onOverlayChange: () -> Unit,
    onWaveChange: () -> Unit,
    onUpdateChecksChange: () -> Unit,
    onOpenGuide: () -> Unit,
    onTestWake: () -> Unit,
    onLock: () -> Unit,
    onClearLog: () -> Unit,
) {
    var wave by remember { mutableStateOf(settings.waveEnabled) }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            updates.available?.let { UpdateCard(it, updates) }
            Heading(R.string.status_title)
            Status(R.string.status_accessibility, R.string.status_accessibility_off, access.accessibilityOn, access::openAccessibility)
            if (access.shortcutOn) {
                Status(R.string.status_shortcut, R.string.status_shortcut_on, ok = false, access::openAccessibility)
            }
            Status(R.string.status_notifications, R.string.status_notifications_off, access.notificationsOn, access::allowNotifications)
            Status(R.string.status_battery, R.string.status_battery_off, access.batteryUnrestricted, access::openBattery)
            // Listed even when off, so using the switch below does not move the settings.
            if (waveSupported) {
                Status(R.string.wave_to_wake, R.string.status_wake_off, !access.wakeBlocked, onWaveChange, enabled = wave)
            }

            FilledTonalButton(onOpenGuide, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.guide_title))
            }

            Heading(R.string.settings_title, Modifier.padding(top = 16.dp))
            Setting(R.string.show_handle, settings.handleEnabled) { settings.handleEnabled = it; onOverlayChange() }
            Setting(R.string.hide_on_lock, settings.hideOnLockScreen) { settings.hideOnLockScreen = it; onOverlayChange() }
            Level(R.string.handle_size, settings.handleSize, 0..2, steps = 1) { settings.handleSize = it; onOverlayChange() }
            Level(R.string.handle_opacity, settings.handleOpacity, 20..100) { settings.handleOpacity = it; onOverlayChange() }
            Setting(R.string.wave_to_wake, wave && waveSupported, enabled = waveSupported) {
                wave = it
                settings.waveEnabled = it
                onWaveChange()
            }
            Setting(R.string.slow_waves, settings.slowWaves, enabled = wave && waveSupported, note = R.string.slow_waves_note) {
                settings.slowWaves = it
            }
            if (!waveSupported) Text(stringResource(R.string.wave_unsupported))
            Setting(R.string.power_button_broken, settings.powerButtonBroken) { settings.powerButtonBroken = it; onOverlayChange() }
            Setting(R.string.loud_alert, settings.loudCriticalAlert) { settings.loudCriticalAlert = it }

            Heading(R.string.updates_title, Modifier.padding(top = 16.dp))
            Setting(R.string.update_checks, settings.updateChecks, note = R.string.update_checks_note) {
                settings.updateChecks = it
                onUpdateChecksChange()
            }
            CheckNow(updates)

            Heading(R.string.test_title, Modifier.padding(top = 16.dp))
            FilledTonalButton(onLock, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = access.accessibilityOn) {
                Text(stringResource(R.string.action_lock))
            }
            if (waveSupported) {
                FilledTonalButton(
                    onTestWake,
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    enabled = access.accessibilityOn && wave && !access.wakeBlocked,
                ) {
                    Text(stringResource(R.string.test_wake_title))
                }
            }
            if (log != null) {
                FilledTonalButton(onClearLog, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.clear_log))
                }
                SelectionContainer {
                    Text(
                        log.ifEmpty { stringResource(R.string.log_empty) },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateCard(version: AppVersion, updates: UpdateStatus) {
    val downloading = updates.install == UpdateInstaller.State.DOWNLOADING
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.update_available),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                when {
                    updates.install == UpdateInstaller.State.FAILED -> stringResource(R.string.update_failed)
                    !updates.canInstall -> stringResource(R.string.update_allow, version.toString())
                    else -> stringResource(R.string.update_ready, version.toString())
                },
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyLarge,
            )
            Button(updates::update, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = !downloading) {
                Text(stringResource(if (downloading) R.string.update_downloading else R.string.update_install))
            }
        }
    }
}

@Composable
private fun CheckNow(updates: UpdateStatus) {
    val installed = UpdateChecks.installed(LocalContext.current)
    Text(
        when (updates.check) {
            UpdateStatus.Check.NEWEST -> stringResource(R.string.update_newest, installed)
            UpdateStatus.Check.FAILED -> stringResource(R.string.update_check_failed)
            else -> stringResource(R.string.update_version, installed)
        },
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val running = updates.check == UpdateStatus.Check.RUNNING
    FilledTonalButton(updates::checkNow, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = !running) {
        Text(stringResource(if (running) R.string.update_checking else R.string.update_check_now))
    }
}

@Composable
internal fun Heading(@StringRes text: Int, modifier: Modifier = Modifier) {
    Text(
        stringResource(text),
        modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineSmall,
    )
}

@Composable
private fun Status(@StringRes title: Int, @StringRes problem: Int, ok: Boolean, onFix: () -> Unit, enabled: Boolean = true) {
    val name = stringResource(title)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                if (!ok) {
                    Text(
                        stringResource(problem),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (ok) {
                Text(
                    stringResource(if (enabled) R.string.status_ok else R.string.status_not_used),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val label = stringResource(R.string.status_fix_label, name)
                Button(onFix, Modifier.heightIn(min = 48.dp).semantics { contentDescription = label }) {
                    Text(stringResource(R.string.status_fix))
                }
            }
        }
    }
}

@Composable
private fun Setting(
    @StringRes label: Int,
    initial: Boolean,
    enabled: Boolean = true,
    @StringRes note: Int? = null,
    onChange: (Boolean) -> Unit,
) {
    var on by remember { mutableStateOf(initial) }
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(on, enabled = enabled, role = Role.Switch) {
                on = it
                onChange(it)
            }
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            if (note != null) {
                Text(
                    stringResource(note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(on, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun Level(@StringRes label: Int, initial: Int, range: IntRange, steps: Int = 0, onChange: (Int) -> Unit) {
    val state = remember { SliderState(initial.toFloat(), steps, range.first.toFloat()..range.last.toFloat()) }
    val name = stringResource(label)
    Column {
        Text(name, style = MaterialTheme.typography.titleMedium)
        Slider(
            state = state,
            onValueChange = {
                val changed = it.roundToInt() != state.value.roundToInt()
                state.value = it
                if (changed) onChange(it.roundToInt())
            },
            modifier = Modifier.semantics { contentDescription = name },
        )
    }
}
