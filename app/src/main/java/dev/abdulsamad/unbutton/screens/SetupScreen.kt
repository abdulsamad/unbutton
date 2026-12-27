package dev.abdulsamad.unbutton.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.ui.Motion

private enum class Step { BUTTONS, ACCESS, NOTIFICATIONS, DONE }

@Composable
fun SetupScreen(
    accessibilityOn: Boolean,
    shortcutOn: Boolean,
    notificationsOn: Boolean,
    asksForNotifications: Boolean,
    hasRestrictedSettings: Boolean,
    waveSupported: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onAskNotifications: () -> Unit,
    onFinish: (powerBroken: Boolean) -> Unit,
) {
    val steps = Step.entries.filter { it != Step.NOTIFICATIONS || asksForNotifications }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var power by rememberSaveable { mutableStateOf(false) }
    var volumeUp by rememberSaveable { mutableStateOf(false) }
    var volumeDown by rememberSaveable { mutableStateOf(false) }
    val next = { index = (index + 1).coerceAtMost(steps.lastIndex) }

    BackHandler(enabled = index > 0) { index-- }

    Surface(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = index,
            modifier = Modifier.safeDrawingPadding(),
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                val enter = tween<Float>(Motion.ENTER_MS.toInt(), easing = EaseOut)
                (fadeIn(enter) + slideInHorizontally(tween(Motion.MOVE_MS.toInt(), easing = EaseOut)) {
                    direction * it / 8
                }) togetherWith fadeOut(tween(Motion.EXIT_MS.toInt(), easing = EaseOut))
            },
            label = "step",
        ) { shown ->
            val progress = stringResource(R.string.setup_progress, shown + 1, steps.size)
            when (steps[shown]) {
                Step.BUTTONS -> Page(
                    progress, R.string.setup_buttons_title, R.string.setup_buttons_text,
                    footer = { MainButton(R.string.setup_continue, enabled = power || volumeUp || volumeDown, onClick = next) },
                ) {
                    Choice(R.string.setup_power, power) { power = it }
                    Choice(R.string.volume_up, volumeUp) { volumeUp = it }
                    Choice(R.string.volume_down, volumeDown) { volumeDown = it }
                }

                Step.ACCESS -> Page(
                    progress, R.string.setup_access_title, R.string.setup_access_text,
                    footer = { PermissionButtons(accessibilityOn, R.string.open_accessibility, onOpenAccessibility, next) },
                ) {
                    Text(stringResource(R.string.setup_access_privacy), style = MaterialTheme.typography.bodyLarge)
                    if (accessibilityOn) {
                        Granted(R.string.status_on)
                        if (shortcutOn) {
                            Text(stringResource(R.string.status_shortcut_on), style = MaterialTheme.typography.bodyLarge)
                        }
                    } else {
                        Text(stringResource(R.string.setup_access_steps), style = MaterialTheme.typography.bodyLarge)
                        if (hasRestrictedSettings) RestrictedHelp(onOpenAppInfo)
                    }
                }

                Step.NOTIFICATIONS -> Page(
                    progress, R.string.setup_notifications_title, R.string.setup_notifications_text,
                    footer = { PermissionButtons(notificationsOn, R.string.setup_allow_notifications, onAskNotifications, next) },
                ) {
                    if (notificationsOn) Granted(R.string.setup_notifications_on)
                }

                Step.DONE -> Page(
                    progress,
                    if (accessibilityOn) R.string.setup_done_title else R.string.setup_almost_title,
                    if (accessibilityOn) R.string.setup_done_text else R.string.setup_almost_text,
                    footer = { MainButton(R.string.setup_finish) { onFinish(power) } },
                ) {
                    if (power) {
                        val wake = if (waveSupported) R.string.setup_done_wave else R.string.wave_unsupported
                        Text(stringResource(wake), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.setup_done_double_tap), style = MaterialTheme.typography.bodyLarge)
                        Text(stringResource(R.string.setup_done_power), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

/** Text scrolls, so large fonts fit. The buttons stay at the bottom. */
@Composable
private fun Page(
    progress: String,
    @StringRes title: Int,
    @StringRes text: Int,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                progress,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
            content()
        }
        Column(
            Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = footer,
        )
    }
}

@Composable
private fun Choice(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (checked) colors.secondaryContainer else colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .toggleable(checked, role = Role.Checkbox, onValueChange = onChange)
                .heightIn(min = 64.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Checkbox(checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun RestrictedHelp(onOpenAppInfo: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    if (!open) {
        TextButton(onClick = { open = true }) { Text(stringResource(R.string.setup_restricted_title)) }
        return
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.setup_restricted_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.setup_restricted_steps), style = MaterialTheme.typography.bodyLarge)
            FilledTonalButton(onClick = onOpenAppInfo, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.setup_open_app_info))
            }
        }
    }
}

@Composable
private fun Granted(@StringRes text: Int) {
    Text(
        stringResource(text),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
    )
}

/** Asks for one thing. Once it is on, only Continue is left. */
@Composable
private fun PermissionButtons(granted: Boolean, @StringRes ask: Int, onAsk: () -> Unit, onNext: () -> Unit) {
    if (granted) {
        MainButton(R.string.setup_continue, onClick = onNext)
    } else {
        MainButton(ask, onClick = onAsk)
        TextButton(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.setup_not_now))
        }
    }
}

@Composable
private fun MainButton(@StringRes label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}
