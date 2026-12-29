package com.plasmabrowser.app.ai

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.CancellationException

/** One immutable approved file, never a general model/document ingestion mechanism. */
internal data class ModelPin(val name: String, val bytes: Long, val sha256: String) {
    init {
        require(name == File(name).name && name.isNotBlank() && name !in listOf(".", ".."))
        require(bytes >= 4L && bytes < Long.MAX_VALUE - PinnedModelStore.RESERVE_BYTES)
        require(sha256.matches(Regex("[0-9a-f]{64}")))
    }
}

internal sealed interface ModelImportResult {
    data object Installed : ModelImportResult
    data object Cancelled : ModelImportResult
    data class Rejected(val reason: String) : ModelImportResult
}

/** Cancellation and final same-filesystem rename are serialized. A completed rename wins. */
internal class ModelImportControl {
    @Volatile private var cancelled = false

    @Synchronized
    fun cancel() { cancelled = true }

    fun check() {
        if (cancelled) throw CancellationException("Import cancelled")
    }

    @Synchronized
    fun publish(action: () -> Unit) {
        check()
        action()
    }
}

/**
 * The caller serializes all install/remove/inference operations. Files are private to the app.
 * No source URI, filenames, bytes, or rejected hashes are logged. Only a digest-verified
 * exact GGUF may replace the previous approved file; interrupted imports leave it intact.
 */
internal class PinnedModelStore(
    private val directory: File,
    private val pin: ModelPin,
    private val freeBytes: (File) -> Long = { it.usableSpace },
) {
    companion object {
        const val RESERVE_BYTES = 128L * 1024L * 1024L
        private const val BLOCK_BYTES = 1024 * 1024
        private const val TEMP_PREFIX = ".plasma-model-"
        private const val TEMP_SUFFIX = ".partial"

        private fun hex(bytes: ByteArray): String =
            bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    val file: File get() = File(directory, pin.name)

    private fun direct(file: File): Boolean = try {
        file.canonicalFile == File(directory.canonicalFile, file.name)
    } catch (_: Exception) {
        false
    }

    fun hasCopy(): Boolean = direct(file) && file.isFile
    fun hasCandidate(): Boolean = hasCopy() && file.length() == pin.bytes

    fun verify(): Boolean {
        return try {
            if (!hasCandidate()) return false
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered(BLOCK_BYTES).use { input ->
                val buf = ByteArray(BLOCK_BYTES)
                var total = 0L
                while (true) {
                    val count = input.read(buf)
                    if (count < 0) break
                    if (count == 0) return false
                    total += count
                    if (total > pin.bytes) return false
                    digest.update(buf, 0, count)
                }
                total == pin.bytes && hex(digest.digest()) == pin.sha256
            }
        } catch (_: Exception) {
            false
        }
    }

    private class Rejected(message: String) : Exception(message)

    fun install(
        declaredSize: Long?,
        open: () -> InputStream,
        control: ModelImportControl,
        checkActive: () -> Unit = {},
        progress: (Int) -> Unit = {},
    ): ModelImportResult {
        var temp: File? = null
        fun check() { control.check(); checkActive() }
        try {
            check()
            if (declaredSize != null && declaredSize != pin.bytes)
                throw Rejected("Wrong size. Select the exact Qwen Q4_K_M GGUF.")
            if (!directory.isDirectory && !directory.mkdirs())
                throw Rejected("Cannot create private model storage.")
            // A previous force-stop may leave our own temporary files. Never touch
            // the chosen provider file or anything outside this private directory.
            directory.listFiles()?.filter {
                it.name.startsWith(TEMP_PREFIX) && it.name.endsWith(TEMP_SUFFIX) && direct(it) && it.isFile
            }?.forEach { it.delete() }
            if (!direct(file)) throw Rejected("Private model path rejected.")
            if (freeBytes(directory) < pin.bytes + RESERVE_BYTES)
                throw Rejected("Not enough private storage. Free about 1.26 GB before importing.")
            val digest = MessageDigest.getInstance("SHA-256")
            open().use { input ->
                // Reject a non-GGUF without saving any of its contents.
                val header = ByteArray(4)
                var headerRead = 0
                while (headerRead < 4) {
                    check()
                    val count = input.read(header, headerRead, 4 - headerRead)
                    if (count <= 0) throw Rejected("Not a complete GGUF model.")
                    headerRead += count
                }
                if (!header.contentEquals(byteArrayOf(0x47, 0x47, 0x55, 0x46)))
                    throw Rejected("Not a GGUF model.")
                check()
                val candidate = File.createTempFile(TEMP_PREFIX, TEMP_SUFFIX, directory)
                temp = candidate
                FileOutputStream(candidate).use { output ->
                    output.write(header)
                    digest.update(header)
                    val buf = ByteArray(BLOCK_BYTES)
                    var total = 4L
                    var lastPercent = -1
                    while (total < pin.bytes) {
                        check()
                        val wanted = minOf(buf.size.toLong(), pin.bytes - total).toInt()
                        val count = input.read(buf, 0, wanted)
                        check()
                        if (count <= 0) throw Rejected("Incomplete model. Download it again.")
                        output.write(buf, 0, count)
                        digest.update(buf, 0, count)
                        total += count
                        // Avoid emitting one event per buffer on a >1 GB copy.
                        val percent = (total.toDouble() / pin.bytes * 100).toInt().coerceIn(0, 100)
                        if (percent != lastPercent) {
                            progress(percent)
                            lastPercent = percent
                        }
                    }
                    check()
                    if (input.read() != -1) throw Rejected("File is larger than the exact pinned model.")
                    check()
                    if (hex(digest.digest()) != pin.sha256)
                        throw Rejected("SHA-256 mismatch. No model was installed.")
                    output.fd.sync()
                }
                check()
                if (candidate.length() != pin.bytes) throw Rejected("Incomplete private copy.")
            }
            check()
            val candidate = temp ?: throw Rejected("Incomplete private copy.")
            // Source closed successfully before publication. Same directory, atomic replace.
            control.publish {
                checkActive()
                Files.move(candidate.toPath(), file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            }
            temp = null
            return ModelImportResult.Installed
        } catch (_: CancellationException) {
            return ModelImportResult.Cancelled
        } catch (e: Rejected) {
            try { check() } catch (_: CancellationException) { return ModelImportResult.Cancelled }
            return ModelImportResult.Rejected(e.message ?: "Model rejected.")
        } catch (_: Exception) {
            // A cancelled provider may surface IOException rather than CancellationException.
            try { check() } catch (_: CancellationException) { return ModelImportResult.Cancelled }
            return ModelImportResult.Rejected("Cannot read or save the selected model. The previous copy was left unchanged.")
        } finally {
            runCatching { temp?.delete() }
        }
    }

    /** Only the fixed private model filename, never the original provider document. */
    fun remove(): Boolean = try {
        !Files.isSymbolicLink(file.toPath()) && (!file.exists() || (hasCopy() && file.delete()))
    } catch (_: Exception) {
        false
    }
}
