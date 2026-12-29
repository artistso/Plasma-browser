package com.plasmabrowser.app

import android.content.Intent
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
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
import com.plasmabrowser.app.ai.PlasmaAiNativeProof
import com.plasmabrowser.app.ai.plasmaAiModelPickerIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Installed UI smoke; never erases an existing model or picks personal files. */
@RunWith(AndroidJUnit4::class)
class PlasmaAiForgeUiTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun openForge() {
        rule.onNodeWithContentDescription("Tools").assertIsDisplayed().performClick()
        rule.onNodeWithText("Forge").assertIsDisplayed().performClick()
        rule.onNodeWithText("Puck Forge").assertIsDisplayed()
        rule.onNodeWithTag("plasma-ai-model-pick").performScrollTo().assertIsDisplayed()
    }

    @Test fun pickerUsesLocalOpenDocumentWithoutPersistentGrant() {
        val intent = plasmaAiModelPickerIntent()
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_OPENABLE))
        assertTrue(intent.getBooleanExtra(Intent.EXTRA_LOCAL_ONLY, false))
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertFalse(intent.flags and Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION != 0)
    }

    @Test fun forgeExposesPickerAndDoesNotRunWithoutModel() {
        assumeFalse(PlasmaAiNativeProof.modelFile(rule.activity).isFile)
        openForge()
        rule.waitUntil(15_000) {
            rule.onAllNodes(hasTestTag("plasma-ai-model-status") and hasText("No model installed", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("plasma-ai-model-pick").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("plasma-ai-run").performScrollTo().assertIsDisplayed().assertIsNotEnabled()
        rule.onNodeWithTag("plasma-ai-result").performScrollTo().assertTextContains("Not run", substring = true)
    }

    /** Explicit device acceptance after owner chooses the exact model in the actual SAF picker. */
    @Test fun runsImportedModelThroughForge() {
        assumeTrue(Build.SUPPORTED_ABIS.contains("arm64-v8a"))
        val model = PlasmaAiNativeProof.modelFile(rule.activity)
        assumeTrue("Import the exact model via Forge first", model.length() == PlasmaAiNativeProof.MODEL_BYTES)
        openForge()
        rule.waitUntil(15_000) {
            rule.onAllNodes(hasTestTag("plasma-ai-model-status") and hasText("Private model present", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("plasma-ai-run").performScrollTo().assertIsDisplayed().performClick()
        rule.waitUntil(180_000) {
            rule.onAllNodes(hasTestTag("plasma-ai-result") and hasText("OK tokens=", substring = true))
                .fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("plasma-ai-result").performScrollTo()
            .assertTextContains("Native inference on this device", substring = true)
            .assertTextContains("OK tokens=", substring = true)
    }
}
