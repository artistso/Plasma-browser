package com.plasmabrowser.app.ai

import android.content.Context
import java.io.File
import java.util.concurrent.locks.ReentrantLock

/** Experimental synthetic proof only. No network, prompt input, history, or tool execution. */
object PlasmaAiNativeProof {
    const val MODEL_NAME = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"
    const val MODEL_BYTES = 1_117_320_768L
    const val MODEL_SHA256 = "cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046"
    const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/$MODEL_NAME"
    internal val pin = ModelPin(MODEL_NAME, MODEL_BYTES, MODEL_SHA256)
    private val modelAccess = ReentrantLock()

    private val nativeLoaded by lazy {
        try {
            System.loadLibrary("plasma_ai_proof")
            true
        } catch (_: LinkageError) {
            false
        }
    }

    fun version(): String? = try {
        if (nativeLoaded) nativeVersion() else null
    } catch (_: LinkageError) {
        null
    }

    // noBackupFilesDir excludes the explicitly installed model from app backup.
    internal fun store(context: Context) = PinnedModelStore(File(context.noBackupFilesDir, "plasma-ai"), pin)
    fun modelFile(context: Context): File = store(context).file

    /** Import, removal and use are mutually exclusive, even across different Forge panels. */
    internal fun <T> withModelAccess(action: () -> T): T? {
        if (!modelAccess.tryLock()) return null
        return try { action() } finally { modelAccess.unlock() }
    }

    internal fun verifyPinnedModel(file: File): Boolean {
        if (file.name != MODEL_NAME) return false
        return PinnedModelStore(file.parentFile ?: return false, pin).verify()
    }

    /** Run on a worker thread; only the fixed synthetic proof. Rehash every run. */
    fun runSynthetic(context: Context): String = withModelAccess {
        if (!nativeLoaded) return@withModelAccess "ERROR native proof unavailable"
        val store = store(context)
        if (!store.verify()) return@withModelAccess "ERROR exact local model missing or rejected"
        try {
            nativeRun(store.file.absolutePath)?.toString(Charsets.UTF_8)
                ?: "ERROR JNI returned no receipt"
        } catch (_: LinkageError) {
            "ERROR native proof bridge unavailable"
        }
    } ?: "ERROR another local model operation is running"

    private external fun nativeVersion(): String
    private external fun nativeRun(model: String): ByteArray?
}
