package dev.abdulsamad.unbutton.screens

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Easing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.colorResource
import dev.abdulsamad.unbutton.R
import dev.abdulsamad.unbutton.ui.Motion

/** Material 3 theme for the app screens. Always dark, with colors from colors.xml. */
@Composable
fun UnbuttonTheme(content: @Composable () -> Unit) {
    val surface = colorResource(R.color.surface)
    val container = colorResource(R.color.surface_container_high)
    val onSurface = colorResource(R.color.on_surface)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = colorResource(R.color.primary),
            onPrimary = colorResource(R.color.on_primary),
            secondaryContainer = colorResource(R.color.secondary_container),
            onSecondaryContainer = colorResource(R.color.on_secondary_container),
            background = surface,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceContainerHigh = container,
            surfaceContainerHighest = container,
            onSurfaceVariant = colorResource(R.color.on_surface_variant),
            outline = colorResource(R.color.on_surface_variant),
            outlineVariant = colorResource(R.color.outline_variant),
        ),
        content = content,
    )
}

/** Light status and navigation icons, since the app is always dark. */
fun ComponentActivity.drawBehindSystemBars() {
    val bars = SystemBarStyle.dark(Color.TRANSPARENT)
    enableEdgeToEdge(bars, bars)
}

/** The shared easing from [Motion], for Compose animations. */
val EaseOut = Easing { Motion.EASE_OUT.getInterpolation(it) }
