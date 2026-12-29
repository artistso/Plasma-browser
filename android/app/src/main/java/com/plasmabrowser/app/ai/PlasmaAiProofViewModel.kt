package com.plasmabrowser.app.ai

import android.app.ActivityManager
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

internal enum class AiProofWork { Checking, Idle, Importing, Cancelling, Running, Removing }

internal data class AiProofUiState(
    val work: AiProofWork = AiProofWork.Checking,
    val nativeAvailable: Boolean = false,
    val hasCopy: Boolean = false,
    val hasCandidate: Boolean = false,
    val progress: Int = 0,
    val status: String = "Checking local model…",
    val result: String = "Not run on this device in this session.",
)

/** Activity-scoped and memory-only; leaving/reopening Forge does not duplicate an operation. */
internal class PlasmaAiProofViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.applicationContext
    private val mutableUi = MutableStateFlow(AiProofUiState())
    val ui = mutableUi.asStateFlow()
    private var activeImport: PlasmaAiImportRequest? = null

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val available = PlasmaAiNativeProof.version() != null
                mutableUi.update { it.copy(nativeAvailable = available) }
                finish()
            }
        }
    }

    private fun finish(status: String? = null, result: String? = null) {
        val store = PlasmaAiNativeProof.store(app)
        val hasCopy = store.hasCopy()
        val hasCandidate = store.hasCandidate()
        mutableUi.update {
            it.copy(
                work = AiProofWork.Idle,
                hasCopy = hasCopy,
                hasCandidate = hasCandidate,
                progress = 0,
                status = status ?: when {
                    hasCandidate -> "Private model present. Exact SHA-256 is checked before every proof."
                    hasCopy -> "Private copy has the wrong size; replace or remove it."
                    else -> "No model installed. Choose the approved local GGUF."
                },
                result = result ?: it.result,
            )
        }
    }

    fun pickerCancelled() {
        if (mutableUi.value.work == AiProofWork.Idle)
            mutableUi.update { it.copy(status = "No file selected.") }
    }

    fun pickerUnavailable() {
        if (mutableUi.value.work == AiProofWork.Idle)
            mutableUi.update { it.copy(status = "Android's local file picker is unavailable.") }
    }

    fun importSelected(uri: Uri) {
        if (mutableUi.value.work != AiProofWork.Idle) return
        val request = PlasmaAiImportRequest()
        activeImport = request
        mutableUi.update {
            it.copy(work = AiProofWork.Importing, progress = 0,
                status = "Verifying and copying the selected GGUF…",
                result = "Not run with this import.")
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val ctx = coroutineContext
                    val outcome = request.importSelected(app, uri, { ctx.ensureActive() }) { percent ->
                        mutableUi.update {
                            if (it.work == AiProofWork.Importing) it.copy(progress = percent) else it
                        }
                    }
                    val message = when (outcome) {
                        ModelImportResult.Installed -> "Exact Qwen model installed and verified. Ready for the local proof."
                        ModelImportResult.Cancelled -> "Import canceled. No new model was installed."
                        is ModelImportResult.Rejected -> outcome.reason
                    }
                    finish(message)
                }
            } finally {
                if (activeImport === request) activeImport = null
            }
        }
    }

    fun cancelImport() {
        val request = activeImport ?: return
        // The I/O worker can finish at the same instant as this click. A compare-
        // and-set prevents an already completed import from becoming stuck in Cancelling.
        while (true) {
            val before = mutableUi.value
            if (before.work != AiProofWork.Importing) return
            if (mutableUi.compareAndSet(before, before.copy(
                work = AiProofWork.Cancelling,
                status = "Canceling import and closing the selected file…",
            ))) break
        }
        request.cancel()
    }

    fun removeCopy() {
        if (mutableUi.value.work != AiProofWork.Idle || !mutableUi.value.hasCopy) return
        mutableUi.update { it.copy(work = AiProofWork.Removing, status = "Removing the private model copy…") }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val removed = PlasmaAiNativeProof.withModelAccess { PlasmaAiNativeProof.store(app).remove() }
                finish(
                    if (removed == true) "Private copy removed. The original file was not changed."
                    else "Private copy could not be removed; try again when idle.",
                    "Not run on this device in this session.",
                )
            }
        }
    }

    fun runProof() {
        val current = mutableUi.value
        if (current.work != AiProofWork.Idle || !current.nativeAvailable || !current.hasCandidate) return
        mutableUi.update {
            it.copy(work = AiProofWork.Running,
                result = "Checking the exact model and running the fixed synthetic prompt…",
                status = "Local CPU inference. Model loading may take time.")
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val manager = app.getSystemService(ActivityManager::class.java)
                val memory = ActivityManager.MemoryInfo()
                manager?.getMemoryInfo(memory)
                if (manager != null && memory.lowMemory) {
                    finish("Android reports low memory. Close other apps or Cells before retrying.",
                        "ERROR not run: low memory")
                    return@withContext
                }
                val receipt = PlasmaAiNativeProof.runSynthetic(app)
                val match = Regex("^OK tokens=([0-9]+) elapsed_ms=([0-9]+)\\n([\\s\\S]+)$").matchEntire(receipt)
                // An actual receipt, not an assumed benchmark or a synthetic UI result.
                val displayed = if (match != null) {
                    val (tokens, millis, answer) = match.destructured
                    "Native inference on this device\nAnswer: ${answer.trim()}\nTokens: $tokens · ${millis} ms (load + generation)\n$receipt"
                } else receipt
                finish(
                    if (match != null) "The fixed local synthetic proof completed."
                    else "Local proof did not complete successfully.",
                    displayed,
                )
            }
        }
    }

    override fun onCleared() {
        activeImport?.cancel()
        super.onCleared()
    }
}
