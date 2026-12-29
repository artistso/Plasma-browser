package com.plasmabrowser.app

import android.os.Build
import android.util.Log
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Installed-app execution gate on a clean ARM64 Android test device. */
@RunWith(AndroidJUnit4::class)
class BundledBloodProofTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun forgeRunsTheBundledBloodProgramThroughTheUi() {
        Log.i("PlasmaDeviceProof", "model=${Build.MANUFACTURER} ${Build.MODEL}; sdk=${Build.VERSION.SDK_INT}; abis=${Build.SUPPORTED_ABIS.joinToString(",")}")
        // A non-ARM64 emulator is not proof of the installed arm64 program.
        assertTrue("Requires arm64-v8a Android device", Build.SUPPORTED_ABIS.contains("arm64-v8a"))
        assertTrue("Requires Android 29+", Build.VERSION.SDK_INT >= 29)

        rule.onNodeWithContentDescription("Tools").assertIsDisplayed().performClick()
        rule.onNodeWithText("Forge").assertIsDisplayed().performClick()
        rule.onNodeWithText("Puck Forge").assertIsDisplayed()
        rule.onNodeWithTag("plasma-proof-run").performScrollTo().assertIsDisplayed().performClick()

        val result = hasTestTag("plasma-proof-result")
        val terminal = listOf("Exit ", "Timed out", "Proof unavailable or rejected", "A proof run is already active")
        rule.waitUntil(timeoutMillis = 30_000L) {
            terminal.any { prefix ->
                rule.onAllNodes(result and hasText(prefix, substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
        }
        // Requiring newline directly after Exit 0 rejects truncation/incomplete output.
        rule.onNodeWithTag("plasma-proof-result")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextContains("Exit 0\nhello from hello", substring = true)
        Log.i("PlasmaDeviceProof", "PASS: bundled hello returned Exit 0 and expected stdout through Forge")
    }
}
