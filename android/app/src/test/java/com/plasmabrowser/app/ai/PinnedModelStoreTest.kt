package com.plasmabrowser.app.ai

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest

class PinnedModelStoreTest {
    @get:Rule val temp = TemporaryFolder()
    private val bytes = "GGUFsynthetic model fixture".toByteArray()
    private val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    private val pin = ModelPin("approved.gguf", bytes.size.toLong(), digest)
    private fun store(free: Long = Long.MAX_VALUE) =
        PinnedModelStore(temp.newFolder(), pin) { free }
    private fun install(
        target: PinnedModelStore,
        source: ByteArray = bytes,
        size: Long? = source.size.toLong(),
        control: ModelImportControl = ModelImportControl(),
        progress: (Int) -> Unit = {},
    ) = target.install(size, { ByteArrayInputStream(source) }, control, progress = progress)

    private fun noPartial(target: PinnedModelStore) =
        assertFalse(target.file.parentFile!!.listFiles()!!.any { it.name.endsWith(".partial") })

    @Test fun exactModelCopiesAndVerifies() {
        val target = store()
        val updates = mutableListOf<Int>()
        assertEquals(ModelImportResult.Installed, install(target, progress = { updates += it }))
        assertArrayEquals(bytes, target.file.readBytes())
        assertTrue(target.hasCandidate())
        assertTrue(target.verify())
        assertEquals(100, updates.last())
        assertTrue(updates.all { it in 0..100 })
        noPartial(target)
    }

    @Test fun wrongDeclaredSizeRejectedBeforeOpening() {
        val target = store()
        var opened = false
        val result = target.install(42L, { opened = true; ByteArrayInputStream(bytes) }, ModelImportControl())
        assertTrue(result is ModelImportResult.Rejected)
        assertFalse(opened)
        assertFalse(target.file.exists())
        noPartial(target)
    }

    @Test fun unknownSizeStillEnforcesExactLengthAndDigest() {
        val target = store()
        assertTrue(install(target, bytes.copyOf(bytes.size - 1), size = null) is ModelImportResult.Rejected)
        assertTrue(install(target, bytes + 1.toByte(), size = null) is ModelImportResult.Rejected)
        assertFalse(target.file.exists())
        assertEquals(ModelImportResult.Installed, install(target, size = null))
        assertTrue(target.verify())
        noPartial(target)
    }

    @Test fun wrongHeaderNeverInstalls() {
        val target = store()
        val nonModel = bytes.copyOf().also { it[0] = 0 }
        assertTrue(install(target, nonModel) is ModelImportResult.Rejected)
        assertFalse(target.file.exists())
        noPartial(target)
    }

    @Test fun digestMismatchPreservesExistingCopy() {
        val target = store()
        assertEquals(ModelImportResult.Installed, install(target))
        val wrong = bytes.copyOf().also { it[it.lastIndex] = 0 }
        assertTrue(install(target, wrong) is ModelImportResult.Rejected)
        assertTrue(target.verify())
        assertArrayEquals(bytes, target.file.readBytes())
        noPartial(target)
    }

    @Test fun lowDiskDoesNotOpenSource() {
        val target = store(free = pin.bytes + PinnedModelStore.RESERVE_BYTES - 1)
        var opened = false
        assertTrue(target.install(null, { opened = true; ByteArrayInputStream(bytes) }, ModelImportControl())
            is ModelImportResult.Rejected)
        assertFalse(opened)
        noPartial(target)
    }

    @Test fun cancellationBeforeReadingNeverOpensSource() {
        val target = store()
        val control = ModelImportControl().also { it.cancel() }
        var opened = false
        assertEquals(ModelImportResult.Cancelled, target.install(null,
            { opened = true; ByteArrayInputStream(bytes) }, control))
        assertFalse(opened)
        noPartial(target)
    }

    @Test fun cancellationDuringCopyCannotPublishOrReplace() {
        val target = store()
        assertEquals(ModelImportResult.Installed, install(target))
        val oldBytes = target.file.readBytes()
        val control = ModelImportControl()
        assertEquals(ModelImportResult.Cancelled, install(target, control = control, progress = { control.cancel() }))
        assertArrayEquals(oldBytes, target.file.readBytes())
        assertTrue(target.verify())
        noPartial(target)
    }

    @Test fun sourceCloseFailureCannotPublish() {
        val target = store()
        val result = target.install(null, {
            object : ByteArrayInputStream(bytes) {
                override fun close() { throw IOException("synthetic close failure") }
            }
        }, ModelImportControl())
        assertTrue(result is ModelImportResult.Rejected)
        assertFalse(target.file.exists())
        noPartial(target)
    }

    @Test fun cancellationDuringSourceCloseCannotPublish() {
        val target = store()
        val control = ModelImportControl()
        val result = target.install(null, {
            object : ByteArrayInputStream(bytes) {
                override fun close() { control.cancel() }
            }
        }, control)
        assertEquals(ModelImportResult.Cancelled, result)
        assertFalse(target.file.exists())
        noPartial(target)
    }

    @Test fun staleOwnPartialsCleanedBeforeSpaceCheck() {
        val target = store()
        val stale = File(target.file.parentFile, ".plasma-model-old.partial").apply { writeText("fixture") }
        val other = File(target.file.parentFile, "other.partial").apply { writeText("fixture") }
        assertEquals(ModelImportResult.Installed, install(target))
        assertFalse(stale.exists())
        assertTrue(other.exists())
    }

    @Test fun symlinkDestinationRejectedWithoutTouchingTarget() {
        val target = store()
        val elsewhere = temp.newFile().apply { writeText("unrelated file") }
        Files.createSymbolicLink(target.file.toPath(), elsewhere.toPath())
        assertFalse(target.hasCopy())
        assertFalse(target.verify())
        assertTrue(install(target) is ModelImportResult.Rejected)
        assertEquals("unrelated file", elsewhere.readText())
        assertTrue(Files.isSymbolicLink(target.file.toPath()))
        noPartial(target)
    }

    @Test fun removalOnlyRemovesPrivateCopyAndTamperFailsHash() {
        val target = store()
        val original = temp.newFile().apply { writeBytes(bytes) }
        assertEquals(ModelImportResult.Installed,
            target.install(original.length(), { original.inputStream() }, ModelImportControl()))
        target.file.writeBytes(bytes.copyOf().also { it[it.lastIndex] = 0 })
        assertTrue(target.hasCandidate())
        assertFalse(target.verify())
        assertTrue(target.remove())
        assertFalse(target.file.exists())
        assertArrayEquals(bytes, original.readBytes())
    }

    @Test fun exactUpstreamPinIsStable() {
        assertEquals(1_117_320_768L, PlasmaAiNativeProof.MODEL_BYTES)
        assertEquals("cc324af070c2ecbfd324a30884d2f951a7ff756aba85cb811a6ec436933bb046",
            PlasmaAiNativeProof.MODEL_SHA256)
    }
}
