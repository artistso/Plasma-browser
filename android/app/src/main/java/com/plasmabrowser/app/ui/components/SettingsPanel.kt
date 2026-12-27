package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.modules.PlasmaModule
import com.plasmabrowser.app.ui.theme.PlasmaCyan
import com.plasmabrowser.app.ui.theme.Slate

@Composable
fun SettingsPanel(
    modules: List<PlasmaModule>,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Slate)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, color = PlasmaCyan)
        TextButton(onClick = onClose) { Text("Close") }
        Text("Plasma Browser 0.4.0", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Cytoplasm canvas for Galaxy Tab S10+ and S12+. Every page is a Cell. Pinch to zoom, drag empty space to pan, double-tap a rim to morph circle and pod, and long-press a rim to recolor. Keyboard: Ctrl+T new Cell, Ctrl+W dissolve Cell, Ctrl+L address, Ctrl+R reload.",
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
    }
}
