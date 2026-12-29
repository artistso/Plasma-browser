package com.plasmabrowser.app.ai

import android.content.Context
import java.io.File
import java.security.MessageDigest

/** Experimental synthetic proof only. No network, prompt input, history, or tool execution. */
object PlasmaAiNativeProof {
    const val MODEL_NAME = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"
    const val MODEL_SHA256 = "cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046"
    private const val MAX_BYTES = 1_500_000_000L

    private val nativeLoaded by lazy {
        try {
            System.loadLibrary("plasma_ai_proof")
            true
        } catch (_: LinkageError) {
            false
        }
    }

    fun version(): String? = if (nativeLoaded) nativeVersion() else null

    // A deliberately fixed local file; no automatic download and no user document ingestion.
    // noBackupFilesDir excludes the explicitly installed model from app backup.
    fun modelFile(context: Context): File = File(File(context.noBackupFilesDir, "plasma-ai"), MODEL_NAME)

    internal fun verifyPinnedModel(file: File): Boolean {
        return try {
            if (!file.isFile || file.canonicalFile != File(file.parentFile?.canonicalFile ?: return false, file.name) ||
                file.length() !in 1L..MAX_BYTES) return false
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered(1024 * 1024).use { input ->
                val buffer = ByteArray(1024 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    total += count
                    if (total > MAX_BYTES) return false
                    digest.update(buffer, 0, count)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) } == MODEL_SHA256
        } catch (_: Exception) {
            false
        }
    }

    /** Run on a worker thread; the test runner invokes it explicitly. */
    @Synchronized
    fun runSynthetic(context: Context): String {
        if (!nativeLoaded) return "ERROR native proof unavailable"
        val model = modelFile(context)
        if (!verifyPinnedModel(model)) return "ERROR exact local model missing or rejected"
        return nativeRun(model.absolutePath)?.toString(Charsets.UTF_8)
            ?: "ERROR JNI returned no receipt"
    }

    private external fun nativeVersion(): String
    private external fun nativeRun(model: String): ByteArray?
}
