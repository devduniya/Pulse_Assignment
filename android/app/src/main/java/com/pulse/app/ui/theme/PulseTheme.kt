package com.pulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object PulseColors {
    val Ink = Color(0xFF0C1016)
    val Surface = Color(0xFF151B25)
    val SurfaceRaised = Color(0xFF1D2534)
    val Outline = Color(0xFF2A3446)
    val TextPrimary = Color(0xFFEEF2F8)
    val TextMuted = Color(0xFF8C96A9)
    val Live = Color(0xFF3DDBA0)
    val Danger = Color(0xFFFF6B6B)
    val Amber = Color(0xFFF6B94A)
}

private val PulseDarkScheme = darkColorScheme(
    primary = PulseColors.Live,
    onPrimary = PulseColors.Ink,
    primaryContainer = Color(0xFF123B2E),
    onPrimaryContainer = PulseColors.Live,
    secondary = PulseColors.TextMuted,
    onSecondary = PulseColors.Ink,
    background = PulseColors.Ink,
    onBackground = PulseColors.TextPrimary,
    surface = PulseColors.Surface,
    onSurface = PulseColors.TextPrimary,
    surfaceVariant = PulseColors.SurfaceRaised,
    onSurfaceVariant = PulseColors.TextMuted,
    outline = PulseColors.Outline,
    error = PulseColors.Danger,
    onError = PulseColors.Ink,
)

@Composable
fun PulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PulseDarkScheme, content = content)
}
