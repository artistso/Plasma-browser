package com.plasmabrowser.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DeepNavy = Color(0xFF04101F)
val Navy = Color(0xFF0A1C33)
val NavyRaised = Color(0xFF123056)
val PlasmaBlue = Color(0xFF2F7BFF)
val IceBlue = Color(0xFF7EC8FF)
val Ink = Color(0xFFE8F2FF)
val Muted = Color(0xFF8EADC9)
val Danger = Color(0xFFFF6B8A)
val GridLine = Color(0x332F7BFF)

// Kept so older panel files still compile against the blue palette.
val Obsidian = DeepNavy
val Slate = Navy
val SlateRaised = NavyRaised
val PlasmaViolet = PlasmaBlue
val PlasmaCyan = IceBlue

private val PlasmaColors = darkColorScheme(
    primary = PlasmaBlue,
    onPrimary = Color.White,
    secondary = IceBlue,
    onSecondary = DeepNavy,
    background = DeepNavy,
    onBackground = Ink,
    surface = Navy,
    onSurface = Ink,
    surfaceVariant = NavyRaised,
    onSurfaceVariant = Muted,
    outline = Color(0xFF1E4A7A),
    error = Danger,
)

@Composable
fun PlasmaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlasmaColors,
        content = content,
    )
}
