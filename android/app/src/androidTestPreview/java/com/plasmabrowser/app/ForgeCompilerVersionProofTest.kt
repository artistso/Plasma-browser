package com.plasmabrowser.app

import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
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

/** Actual installed-candidate acceptance, never passes from build/ELF evidence alone. */
@RunWith(AndroidJUnit4::class)
class ForgeCompilerVersionProofTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun explicitForgeCompilerVersionProof() {
        assertTrue("Requires ARM64 Android", Build.SUPPORTED_ABIS.contains("arm64-v8a"))
        rule.onNodeWithContentDescription("Tools").assertIsDisplayed().performClick()
        rule.onNodeWithText("Forge").assertIsDisplayed().performClick()
        rule.onNodeWithTag("plasma-compiler-version-run").performScrollTo()
            .assertIsDisplayed().assertIsEnabled().performClick()
        val result = hasTestTag("plasma-compiler-version-result")
        rule.waitUntil(30_000) {
            rule.onAllNodes(result and (hasText("PASS compiler version proof", substring = true)
                or hasText("NOT VERIFIED:", substring = true))).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("plasma-compiler-version-result").performScrollTo()
            .assertTextContains("PASS compiler version proof", substring = true)
            .assertTextContains("Exit 0\nblood 0.0.24", substring = true)
    }
}
