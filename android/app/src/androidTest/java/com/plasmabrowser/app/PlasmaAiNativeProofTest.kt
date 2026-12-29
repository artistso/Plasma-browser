package com.plasmabrowser.app

import android.os.Build
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.plasmabrowser.app.ai.PlasmaAiNativeProof
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PlasmaAiNativeProofTest {
    @Test
    fun nativeLibraryLoadsOnArm64() {
        assertTrue(Build.SUPPORTED_ABIS.contains("arm64-v8a"))
        assertEquals("llama.cpp b6000 CPU / Android ARM64", PlasmaAiNativeProof.version())
    }

    @Test
    fun rejectsNonModelFile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("synthetic-", ".gguf", context.cacheDir)
        try {
            file.writeText("not the pinned weights")
            assertFalse(PlasmaAiNativeProof.verifyPinnedModel(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun pinnedModelGeneratesSyntheticAnswer() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue("Requires Android ARM64", Build.SUPPORTED_ABIS.contains("arm64-v8a"))
        val result = PlasmaAiNativeProof.runSynthetic(context)
        assertTrue("Proof failed: $result", result.startsWith("OK tokens="))
        assertTrue("No synthetic output", result.substringAfter('\n', "").isNotBlank())
        Log.i("PlasmaAiProof", "model=${Build.MANUFACTURER} ${Build.MODEL}; sdk=${Build.VERSION.SDK_INT}; abi=${Build.SUPPORTED_ABIS.joinToString()}; gguf_sha256=${PlasmaAiNativeProof.MODEL_SHA256}; $result")
    }
}
