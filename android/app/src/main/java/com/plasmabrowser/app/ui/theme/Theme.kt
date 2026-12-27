package com.plasmabrowser.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Obsidian = Color(0xFF07080D)
val Slate = Color(0xFF12151F)
val SlateRaised = Color(0xFF1A1E2B)
val PlasmaViolet = Color(0xFFB56BFF)
val PlasmaCyan = Color(0xFF3EE0FF)
val Ink = Color(0xFFECEAF6)
val Muted = Color(0xFF9B96B0)
val Danger = Color(0xFFFF6B8A)

private val PlasmaColors = darkColorScheme(
    primary = PlasmaViolet,
    onPrimary = Color.White,
    secondary = PlasmaCyan,
    onSecondary = Obsidian,
    background = Obsidian,
    onBackground = Ink,
    surface = Slate,
    onSurface = Ink,
    surfaceVariant = SlateRaised,
    onSurfaceVariant = Muted,
    outline = Color(0xFF2C2740),
    error = Danger,
)

@Composable
fun PlasmaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PlasmaColors,
        content = content,
    )
}
