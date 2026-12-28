package com.plasmabrowser.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

val Cytoplasm = Color(0xFF07060F)
val DeepNavy = Cytoplasm
val Navy = Color(0xFF101428)
val NavyRaised = Color(0xFF1A2140)
val PlasmaBlue = Color(0xFF2F7BFF)
val IceBlue = Color(0xFF7EC8FF)
val CellCyan = Color(0xFF00F0FF)
val CellMagenta = Color(0xFFFF2A85)
val CellAmber = Color(0xFFFFB800)
val CellEmerald = Color(0xFF00FF9D)
val CellViolet = Color(0xFF9D4EDD)
val Ink = Color(0xFFE8F2FF)
val Muted = Color(0xFF9BB0D0)
val Danger = Color(0xFFFF6B8A)
val GridLine = Color(0x3300F0FF)

val Obsidian = DeepNavy
val Slate = Navy
val SlateRaised = NavyRaised
val PlasmaViolet = CellViolet
val PlasmaCyan = CellCyan

@Composable
fun PlasmaTheme(
    palette: PlasmaPalette = PlasmaPalettes.CHRONO,
    content: @Composable () -> Unit,
) {
    val colors = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.cytoplasm,
        secondary = palette.accentAlt,
        onSecondary = palette.cytoplasm,
        background = palette.cytoplasm,
        onBackground = palette.ink,
        surface = palette.navy,
        onSurface = palette.ink,
        surfaceVariant = palette.navyRaised,
        onSurfaceVariant = palette.muted,
        outline = palette.accent.copy(alpha = 0.45f),
        error = Danger,
    )
    CompositionLocalProvider(LocalPlasmaPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = PlasmaTypography,
            content = content,
        )
    }
}
