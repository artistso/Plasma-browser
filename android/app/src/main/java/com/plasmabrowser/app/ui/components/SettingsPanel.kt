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
        Text("Plasma Browser 0.5.0", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Cytoplasm canvas for Galaxy Tab S10+ and S12+. Every page is a Cell. Theme: $themeLabel. Nerd type overlays: ${if (nerdType) "on" else "off"}. Pinch to zoom, drag empty space to pan, double-tap a rim to morph circle and pod, and long-press a rim to recolor. Keyboard: Ctrl+T new Cell, Ctrl+W dissolve Cell, Ctrl+L address, Ctrl+R reload. Status stays on the canvas. This browser does not raise toaster pop-ups.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
