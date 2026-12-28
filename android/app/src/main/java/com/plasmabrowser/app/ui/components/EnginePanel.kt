package com.plasmabrowser.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.engine.EngineAction
import com.plasmabrowser.app.engine.EngineResult
import com.plasmabrowser.app.engine.EngineSettings
import com.plasmabrowser.app.ui.theme.PlasmaCyan
import com.plasmabrowser.app.ui.theme.Slate

@Composable
fun EnginePanel(
    settings: EngineSettings,
    extractSpec: String,
    busy: Boolean,
    result: EngineResult?,
    onSettingsChange: (EngineSettings) -> Boolean,
    onExtractSpecChange: (String) -> Unit,
    onRun: (EngineAction) -> Unit,
    onClose: () -> Unit,
) {
    var host by remember(settings.host) { mutableStateOf(settings.host) }
    var port by remember(settings.port) { mutableStateOf(settings.port.toString()) }
    var token by remember(settings.token) { mutableStateOf(settings.token) }
    var https by remember(settings.useHttps) { mutableStateOf(settings.useHttps) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Slate)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Plasma Engine", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), color = PlasmaCyan)
            TextButton(onClick = onClose) { Text("Close") }
        }
        Text(
            "Experimental, unaudited engine. Use HTTPS for remote servers; HTTP is only allowed at 127.0.0.1 without a token. Only explicitly approved public HTTPS URLs are sent. No live page HTML or cookies. Tokens are session-only.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(value = host, onValueChange = { if (host != it) token = ""; host = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = port, onValueChange = { val digits = it.filter(Char::isDigit); if (port != digits) token = ""; port = digits }, label = { Text("Port") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = token, onValueChange = { token = it }, label = { Text("Bearer token (session only)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HTTPS", modifier = Modifier.weight(1f))
            Switch(checked = https, onCheckedChange = { if (https != it) token = ""; https = it })
        }
        Button(
            onClick = {
                val saved = onSettingsChange(
                    EngineSettings(
                        host = host.ifBlank { "127.0.0.1" },
                        port = port.toIntOrNull() ?: 9222,
                        token = token,
                        useHttps = https,
                    ),
                )
                if (saved) onRun(EngineAction.Health)
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Save and test connection") }
        OutlinedTextField(
            value = extractSpec,
            onValueChange = onExtractSpecChange,
            label = { Text("Structured extract spec") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { onRun(EngineAction.Markdown) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Markdown") }
            Button(onClick = { onRun(EngineAction.Html) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("HTML") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { onRun(EngineAction.Extract) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Extract") }
            Button(onClick = { onRun(EngineAction.Screenshot) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text("Screenshot") }
        }
        if (busy) {
            CircularProgressIndicator(color = PlasmaCyan, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        result?.let { engineResult ->
            Text(engineResult.title, color = if (engineResult.ok) PlasmaCyan else MaterialTheme.colorScheme.error)
            engineResult.imageBytes?.let { bytes ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                val pixels = bounds.outWidth.toLong() * bounds.outHeight.toLong()
                val bitmap = if (bounds.outWidth in 1..4096 && bounds.outHeight in 1..4096 && pixels <= 8_000_000L) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else null
                if (bitmap != null) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = "Engine screenshot", modifier = Modifier.fillMaxWidth())
                } else Text("Preview exceeds safe image dimensions or is invalid.")
            }
            Text(engineResult.body, style = MaterialTheme.typography.bodySmall)
        }
    }
}
