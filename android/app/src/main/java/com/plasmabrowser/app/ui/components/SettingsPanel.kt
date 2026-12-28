package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.PlasmaCredits
import com.plasmabrowser.app.modules.PlasmaModule
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette

@Composable
fun SettingsPanel(
    modules: List<PlasmaModule>,
    themeLabel: String,
    nerdType: Boolean,
    circularRestyle: Boolean = false,
    onionSkin: Boolean = true,
    desktopSite: Boolean = false,
    onToggleRestyle: () -> Unit = {},
    onToggleOnion: () -> Unit = {},
    onToggleDesktop: () -> Unit = {},
    defaultCircular: Boolean = true,
    canvasRotation: Float = 0f,
    onToggleDefaultCircular: () -> Unit = {},
    onResetRotation: () -> Unit = {},
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(palette.navy)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, color = palette.accent)
        TextButton(onClick = onClose) { Text("Close") }
        Text("Plasma Browser 0.6.1-alpha", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Cytoplasm canvas for Galaxy Tab S10+ and S12+. Every page is a circular Cell. Theme: $themeLabel. Nerd type overlays: ${if (nerdType) "on" else "off"}. Every orb and Cell starts unpinned: drag the center to move, drag the bottom quadrant to scale, and use the other labeled quadrants for distinct actions. Pin an orb to lock it. Keyboard: Ctrl+T new Cell, Ctrl+W close Cell, Ctrl+L address, Ctrl+R reload. Status stays on the canvas.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onToggleDesktop) { Text(if (desktopSite) "Desktop site on" else "Desktop site off") }
        TextButton(onClick = onToggleRestyle) { Text(if (circularRestyle) "Circular page restyle on" else "Circular page restyle off") }
        TextButton(onClick = onToggleOnion) { Text(if (onionSkin) "Onion skin on" else "Onion skin off") }
        TextButton(onClick = onToggleDefaultCircular) {
            Text(if (defaultCircular) "New Cells start circular" else "New Cells start rounded-square")
        }
        TextButton(onClick = onResetRotation) { Text("Reset canvas rotation (${canvasRotation.toInt()}°)") }
        Text(
            "Double-tap a Cell rim to switch that Cell between circle and rounded-square. Two-finger twist rotates the canvas like a drawing board. The dock stays compact until you expand it.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            "Circular restyle only rounds eligible buttons, inputs, cards, avatars, and badges. Canvas, video, WebGL, iframes, and blocked pages stay untouched and the change reverses without a reload.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("Privacy: Private Cells are paused until isolated profiles have been tested. This build does not offer incognito browsing. Engine exports are explicit and public-URL-only.")
        Text("Registered modules", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
        modules.forEach { module ->
            Text("${module.displayName}  ·  ${module.id}  ·  ${module.version}")
        }
        Text(
            "Reserved seams: bloodtype, DNA, RNA, and lung. Those repositories register PlasmaModule implementations without rewriting the browser core.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(PlasmaCredits.HEADING, style = MaterialTheme.typography.titleMedium, color = palette.accentAlt)
        PlasmaCredits.dedications.forEach { line ->
            Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Socials and substrate", style = MaterialTheme.typography.titleMedium, color = palette.accent)
        PlasmaCredits.socials.forEach { link ->
            Text(
                text = "${link.label}  ·  ${link.href}",
                color = palette.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openUri(link.href) }
                    .padding(vertical = 4.dp),
            )
        }
    }
}
