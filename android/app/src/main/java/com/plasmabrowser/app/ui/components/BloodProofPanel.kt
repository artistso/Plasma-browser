package com.plasmabrowser.app.ui.components

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.artistso.blood.rna.BloodRuntime
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex

private val proofRunMutex = Mutex()

/** Explicit, local execution of a bundled and verified proof only; no downloads or editor-supplied code. */
@Composable
fun BloodProofPanel() {
    val context = LocalContext.current.applicationContext
    val palette = LocalPlasmaPalette.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("Not tested on this device.") }
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Plasma IV · DNA → RNA", color = palette.accent, style = MaterialTheme.typography.titleMedium)
        Text("Run the precompiled Blood hello proof, locally. This is not the on-device compiler or arbitrary code execution.",
            style = MaterialTheme.typography.bodySmall)
        TextButton(
            modifier = Modifier.testTag("plasma-proof-run"),
            enabled = !busy,
            onClick = {
                busy = true
                result = "Verifying packaged artifact…"
                scope.launch {
                    try {
                        result = withContext(Dispatchers.IO) {
                            if (!proofRunMutex.tryLock()) return@withContext "A proof run is already active."
                            try {
                                val artifact = context.assets.open(BloodRuntime.MANIFEST_ASSET).use {
                                    BloodRuntime.verify(File(context.applicationInfo.nativeLibraryDir), it,
                                        Build.VERSION.SDK_INT, Build.SUPPORTED_ABIS)
                                }
                                val work = File(context.filesDir, "blood-proof").also {
                                    if (!it.isDirectory && !it.mkdirs()) error("Cannot create local proof workspace")
                                }
                                val run = BloodRuntime.runPackaged(artifact, work)
                                run.diagnostic().take(2048)
                            } catch (e: Exception) {
                                "Proof unavailable or rejected: ${e.message ?: e.javaClass.simpleName}"
                            } finally { proofRunMutex.unlock() }
                        }
                    } finally { busy = false }
                }
            },
            shape = RoundedCornerShape(percent = 50),
        ) { Text(if (busy) "Verifying…" else "Run bundled hello proof") }
        Text(result, modifier = Modifier.testTag("plasma-proof-result"), style = MaterialTheme.typography.bodySmall)
    }
}
