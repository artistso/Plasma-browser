package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.CustomPuck
import com.plasmabrowser.app.browser.FontFace
import com.plasmabrowser.app.browser.StudioBrush
import com.plasmabrowser.app.google.GoogleHub
import com.plasmabrowser.app.ui.theme.CellAmber
import com.plasmabrowser.app.ui.theme.CellMagenta
import com.plasmabrowser.app.ui.theme.CellViolet
import com.plasmabrowser.app.ui.theme.CopicSwatch
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import com.plasmabrowser.app.ui.theme.PlasmaPalette
import java.util.UUID

@Composable
fun StudioPanel(
    brush: StudioBrush,
    brushSize: Float,
    fingerDraw: Boolean,
    annotateCells: Boolean,
    swatches: List<CopicSwatch>,
    onBrush: (StudioBrush) -> Unit,
    onColor: (Color) -> Unit,
    onSize: (Float) -> Unit,
    onToggleFingerDraw: () -> Unit,
    onToggleAnnotate: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Drawing Studio", style = MaterialTheme.typography.titleLarge, color = palette.accentAlt)
        TextButton(onClick = onClose) { Text("Close") }
        Text("S-Pen draws on the cytoplasm. Theme colors refill this Copic bench. Finger pans unless finger-draw is on. Two-finger tap undoes, three-finger tap redoes.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StudioBrush.entries.forEach { item ->
                GlyphPuck(item.name.take(2), item.name, { onBrush(item) }, active = brush == item, ring = palette.accentAlt)
            }
        }
        swatches.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { swatch ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch.color)
                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                .clickable { onColor(swatch.color) },
                        )
                        Text(swatch.code, color = palette.muted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Text("Brush size ${brushSize.toInt()}")
        Slider(value = brushSize, onValueChange = onSize, valueRange = 2f..48f)
        TextButton(onClick = onToggleFingerDraw) { Text(if (fingerDraw) "Finger draw on" else "Finger draw off") }
        TextButton(onClick = onToggleAnnotate) { Text(if (annotateCells) "Annotating Cells" else "Annotate Cells") }
        Row {
            TextButton(onClick = onUndo) { Text("Undo") }
            TextButton(onClick = onRedo) { Text("Redo") }
        }
    }
}

@Composable
fun FontPanel(
    face: FontFace,
    zoom: Int,
    nerdType: Boolean,
    onFace: (FontFace) -> Unit,
    onZoom: (Int) -> Unit,
    onToggleNerdType: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Font Cell", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            TextButton(onClick = onClose) { Text("Close", color = palette.accent) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Reading size · $zoom%", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            TextButton(onClick = { onZoom(100) }, enabled = zoom != 100) { Text("Reset") }
        }
        // Retain the standard accessible slider and full existing zoom range.
        Slider(value = zoom.toFloat(), onValueChange = { onZoom(it.toInt()) }, valueRange = 50f..300f)
        FontFace.entries.chunked(2).forEach { items ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { item ->
                    FilterChip(
                        selected = item == face,
                        onClick = { onFace(item) },
                        modifier = Modifier.weight(1f),
                        label = { Text(item.label, color = palette.ink) },
                        shape = CircleShape,
                    )
                }
            }
        }
        TextButton(onClick = onToggleNerdType) {
            Text(if (nerdType) "Reading aids on" else "Reading aids off", color = palette.accent)
        }
        Text("Subtle spacing, link underlines and a reading-progress rail. Your selected typeface stays active.",
            style = MaterialTheme.typography.bodySmall, color = palette.muted)
    }
}

@Composable
fun ThemePanel(
    themeId: String,
    palettes: List<PlasmaPalette>,
    onTheme: (String) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Plasma Themes", style = MaterialTheme.typography.titleLarge, color = palette.accent)
        TextButton(onClick = onClose) { Text("Close") }
        Text("Theme colors refill the drawing pucks with that bench of Copic markers.")
        palettes.forEach { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (item.id == themeId) item.accent.copy(alpha = 0.22f) else item.navyRaised)
                    .clickable { onTheme(item.id) }
                    .padding(12.dp),
            ) {
                Text(if (item.id == themeId) "● ${item.label}" else item.label, color = item.accent)
                Text(item.dedication, color = item.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                    item.drawingColors.take(8).forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReadAloudPanel(
    speaking: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    var speed by remember { mutableStateOf(1f) }
    var pitch by remember { mutableStateOf(1f) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Read Aloud", style = MaterialTheme.typography.titleLarge, color = CellMagenta)
        TextButton(onClick = onClose) { Text("Close") }
        Text("Speaks the focused Cell, then follows synapse connectors as a playlist. The spoken sentence is highlighted in magenta.")
        Text("Speed ${"%.1f".format(speed)}x")
        Slider(value = speed, onValueChange = {
            speed = it
            onSpeed(it)
        }, valueRange = 0.5f..3f)
        Text("Pitch ${"%.1f".format(pitch)}")
        Slider(value = pitch, onValueChange = {
            pitch = it
            onPitch(it)
        }, valueRange = 0.5f..2f)
        TextButton(onClick = if (speaking) onStop else onStart) {
            Text(if (speaking) "Stop" else "Speak Cell")
        }
    }
}

@Composable
fun GooglePanel(
    status: String?,
    onOpenService: (String) -> Unit,
    onSignIn: () -> Unit,
    onAuthTab: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Google Hub", style = MaterialTheme.typography.titleLarge, color = CellAmber)
        TextButton(onClick = onClose) { Text("Close") }
        Text("Cells keep Google cookies and WebAuthn where the tablet WebView supports it. Drive backup stays local until a Google Cloud client ID is added.")
        GoogleHub.services.forEach { (label, url) ->
            TextButton(onClick = { onOpenService(url) }) { Text(label) }
        }
        TextButton(onClick = onSignIn) { Text("Credential Manager sign-in") }
        TextButton(onClick = onAuthTab) { Text("Open Google sign-in in a secure tab") }
        status?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
fun ForgePanel(
    onSave: (CustomPuck) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    var name by remember { mutableStateOf("My Puck") }
    var glyph by remember { mutableStateOf("✦") }
    var urls by remember { mutableStateOf("https://en.wikipedia.org") }
    var javascript by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Puck Forge", style = MaterialTheme.typography.titleLarge, color = palette.accentAlt)
        TextButton(onClick = onClose) { Text("Close") }
        BloodProofPanel()
        CompilerVersionProofPanel()
        PlasmaAiProofPanel()
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = glyph, onValueChange = { glyph = it.take(2) }, label = { Text("Glyph") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = urls, onValueChange = { urls = it }, label = { Text("URLs, one per line") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        OutlinedTextField(value = javascript, onValueChange = { javascript = it }, label = { Text("JavaScript bookmarklet") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
        TextButton(
            onClick = {
                onSave(
                    CustomPuck(
                        id = UUID.randomUUID().toString(),
                        name = name.ifBlank { "Custom Puck" },
                        colorHex = palette.accentAltHex,
                        glyph = glyph.ifBlank { "●" },
                        urls = urls.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        javascript = javascript,
                        engineMacro = if (urls.contains("markdown", ignoreCase = true)) "markdown" else "",
                    ),
                )
                onClose()
            },
        ) { Text("Forge puck") }
    }
}
