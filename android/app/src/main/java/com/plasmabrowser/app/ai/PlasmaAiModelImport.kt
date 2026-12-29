package com.plasmabrowser.app.ai

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.InputStream
import java.util.concurrent.atomic.AtomicReference

/** Android system picker. Local-only is a provider hint; no persistent URI permission. */
internal fun plasmaAiModelPickerIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
    .addCategory(Intent.CATEGORY_OPENABLE)
    .setType("*/*")
    .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

internal class PlasmaAiImportRequest {
    val control = ModelImportControl()
    private val signal = CancellationSignal()
    private val stream = AtomicReference<InputStream?>()
    private fun check() = control.check()

    // Mark cancellation synchronously, then release blocked provider I/O off the UI thread.
    // Providers may not honor cancellation immediately; the temp can never publish afterward.
    fun cancel() {
        control.cancel()
        Thread({
            runCatching { stream.getAndSet(null)?.close() }
            runCatching { signal.cancel() }
        }, "plasma-ai-import-cancel").apply { isDaemon = true }.start()
    }

    fun importSelected(context: Context, uri: Uri, checkActive: () -> Unit, progress: (Int) -> Unit): ModelImportResult {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT)
            return ModelImportResult.Rejected("Select the local model with Android's file picker.")
        val result = PlasmaAiNativeProof.withModelAccess {
            val resolver = context.contentResolver
            try {
                check()
                checkActive()
                val size = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null, signal)?.use { cursor ->
                    val column = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst() && column >= 0 && !cursor.isNull(column))
                        cursor.getLong(column).takeIf { it >= 0L }
                    else null
                }
                PlasmaAiNativeProof.store(context).install(
                    declaredSize = size,
                    open = {
                        check()
                        val descriptor = resolver.openFileDescriptor(uri, "r", signal)
                            ?: throw IllegalStateException("Document cannot be opened")
                        val input = ParcelFileDescriptor.AutoCloseInputStream(descriptor)
                        stream.set(input)
                        try {
                            check()
                            input
                        } catch (e: Exception) {
                            input.close()
                            throw e
                        }
                    },
                    control = control,
                    checkActive = checkActive,
                    progress = progress,
                )
            } catch (_: Exception) {
                try {
                    check()
                    checkActive()
                    ModelImportResult.Rejected("Cannot open the selected model. Choose its local downloaded copy.")
                } catch (_: java.util.concurrent.CancellationException) {
                    ModelImportResult.Cancelled
                }
            } finally {
                stream.set(null)
            }
        }
        return result ?: ModelImportResult.Rejected("Another local model operation is running.")
    }
}
