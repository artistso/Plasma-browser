package com.plasmabrowser.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Cytoplasm = Color(0xFF050B14)
val DeepNavy = Cytoplasm
val Navy = Color(0xFF0A1C33)
val NavyRaised = Color(0xFF123056)
val PlasmaBlue = Color(0xFF2F7BFF)
val IceBlue = Color(0xFF7EC8FF)
val CellCyan = Color(0xFF00F0FF)
val CellMagenta = Color(0xFFFF2A85)
val CellAmber = Color(0xFFFFB800)
val CellEmerald = Color(0xFF00FF9D)
val CellViolet = Color(0xFF9D4EDD)
val Ink = Color(0xFFE8F2FF)
val Muted = Color(0xFF8EADC9)
val Danger = Color(0xFFFF6B8A)
val GridLine = Color(0x3300F0FF)

val Obsidian = DeepNavy
val Slate = Navy
val SlateRaised = NavyRaised
val PlasmaViolet = CellViolet
val PlasmaCyan = CellCyan

private val PlasmaColors = darkColorScheme(
    primary = CellCyan,
    onPrimary = Cytoplasm,
    secondary = IceBlue,
    onSecondary = Cytoplasm,
    background = Cytoplasm,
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
