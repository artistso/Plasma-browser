package com.plasmabrowser.app.ui.components

import android.app.Activity
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.plasmabrowser.app.ai.AiProofWork
import com.plasmabrowser.app.ai.PlasmaAiNativeProof
import com.plasmabrowser.app.ai.PlasmaAiProofViewModel
import com.plasmabrowser.app.ai.plasmaAiModelPickerIntent
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette

/** Local model import and fixed synthetic proof, within the existing Forge glass Cell. */
@Composable
internal fun PlasmaAiProofPanel(model: PlasmaAiProofViewModel = viewModel()) {
    val state by model.ui.collectAsStateWithLifecycle()
    val palette = LocalPlasmaPalette.current
    val clipboard = LocalClipboardManager.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response ->
        val uri = response.data?.data
        if (response.resultCode == Activity.RESULT_OK && uri != null) model.importSelected(uri)
        else model.pickerCancelled()
    }
    val idle = state.work == AiProofWork.Idle
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Plasma IV · AI Proof", color = palette.accent, style = MaterialTheme.typography.titleMedium)
        Text(
            "Experimental local CPU inference. Only the fixed synthetic question ‘What is 2 + 2?’ runs. No chat or personal-file ingestion, browser data, training, or network inference.",
            color = palette.ink, style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Download Qwen's exact Apache-2.0 model separately (1.12 GB). Choose its local Downloads copy. Plasma stores one verified private copy, requiring about 1.26 GB additional free space.",
            color = palette.muted, style = MaterialTheme.typography.bodySmall,
        )
        Text(PlasmaAiNativeProof.MODEL_NAME, color = palette.ink, style = MaterialTheme.typography.labelMedium)
        TextButton(
            onClick = { clipboard.setText(AnnotatedString(PlasmaAiNativeProof.MODEL_URL)) },
            shape = CircleShape,
        ) { Text("Copy official model download link") }
        TextButton(
            modifier = Modifier.testTag("plasma-ai-model-pick"),
            enabled = idle && state.nativeAvailable,
            shape = CircleShape,
            onClick = {
                try { picker.launch(plasmaAiModelPickerIntent()) }
                catch (_: ActivityNotFoundException) { model.pickerUnavailable() }
                catch (_: SecurityException) { model.pickerUnavailable() }
            },
        ) { Text("Choose exact local model") }
        if (state.work == AiProofWork.Importing || state.work == AiProofWork.Cancelling) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(
                    progress = { state.progress / 100f },
                    modifier = Modifier.size(30.dp),
                    color = palette.accent,
                )
                Text("${state.progress}% copied", color = palette.ink)
            }
            TextButton(
                modifier = Modifier.testTag("plasma-ai-model-cancel"),
                enabled = state.work == AiProofWork.Importing,
                onClick = model::cancelImport,
                shape = CircleShape,
            ) { Text("Cancel import") }
        }
        if (state.hasCopy) {
            TextButton(
                modifier = Modifier.testTag("plasma-ai-model-remove"),
                enabled = idle,
                onClick = model::removeCopy,
                shape = CircleShape,
            ) { Text("Remove private model copy") }
        }
        Text(
            state.status,
            modifier = Modifier.testTag("plasma-ai-model-status")
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = palette.ink,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            if (state.nativeAvailable) "Native ARM64 bridge available."
            else "Native proof bridge not available yet.",
            color = palette.muted, style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Model loading uses device memory and cannot be interrupted mid-load. Decode is bounded. Close other heavy apps if memory is low.",
            color = palette.muted, style = MaterialTheme.typography.bodySmall,
        )
        TextButton(
            modifier = Modifier.testTag("plasma-ai-run"),
            enabled = idle && state.nativeAvailable && state.hasCandidate,
            onClick = model::runProof,
            shape = CircleShape,
        ) { Text(if (state.work == AiProofWork.Running) "Running local proof…" else "Run synthetic AI proof") }
        Text(
            state.result,
            modifier = Modifier.testTag("plasma-ai-result")
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = palette.ink,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
