package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.compiler.CompilerVersionProof
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Explicit proof of version startup only. No input fields, arbitrary commands or compiler execution elsewhere. */
@Composable
internal fun CompilerVersionProofPanel() {
    val context = LocalContext.current.applicationContext
    val palette = LocalPlasmaPalette.current
    val scope = rememberCoroutineScope()
    val available = remember(context) { CompilerVersionProof.available(context) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Not run on this device.") }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Plasma IV · Compiler version proof", color = palette.accent, style = MaterialTheme.typography.titleMedium)
        Text("Experimental Android ARM64 compiler candidate, cross-linked and pinned. Only its fixed --version command will run from Android's installed native-library directory. No source check, compilation, user arguments, or generated code execution.",
            color = palette.ink, style = MaterialTheme.typography.bodySmall)
        Text(if (available) "Packaged candidate present; full SHA-256 and ELF checks run on your explicit request."
            else "Compiler candidate is not packaged or supported in this preview.",
            color = palette.muted, style = MaterialTheme.typography.bodySmall)
        TextButton(
            modifier = Modifier.testTag("plasma-compiler-version-run"),
            enabled = available && !busy,
            shape = CircleShape,
            onClick = {
                busy = true
                result = "Verifying packaged compiler, then running only --version…"
                scope.launch {
                    try {
                        result = withContext(Dispatchers.IO) { CompilerVersionProof.run(context) }
                    } finally { busy = false }
                }
            },
        ) { Text(if (busy) "Running compiler version proof…" else "Run compiler version proof") }
        Text(result, modifier = Modifier.testTag("plasma-compiler-version-result")
            .semantics { liveRegion = LiveRegionMode.Polite },
            color = palette.ink, style = MaterialTheme.typography.bodySmall)
    }
}
