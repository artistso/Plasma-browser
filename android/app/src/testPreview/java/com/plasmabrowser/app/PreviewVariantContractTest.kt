package com.plasmabrowser.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Compiled and run only for the temporary QA variant, never normal debug/release. */
class PreviewVariantContractTest {
    @Test fun separateApplicationId() {
        assertEquals("com.plasmabrowser.app.preview069", BuildConfig.APPLICATION_ID)
        assertEquals("preview", BuildConfig.BUILD_TYPE)
        assertTrue(BuildConfig.DEBUG)
    }
}
