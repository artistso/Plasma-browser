package com.plasmabrowser.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Installed-device acceptance; verifies sandbox identity without opening the existing app. */
@RunWith(AndroidJUnit4::class)
class PreviewIsolationTest {
    @Test fun previewHasItsOwnStorageAndOnlyLauncherEntryPoint() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val id = "com.plasmabrowser.app.preview069"
        assertEquals(id, context.packageName)
        assertEquals("$id.test", instrumentation.context.packageName)
        assertEquals(id, context.applicationInfo.packageName)
        val data = File(context.applicationInfo.dataDir).canonicalFile
        assertEquals(id, data.name)
        assertEquals(data, context.filesDir.canonicalFile.parentFile)
        assertEquals(data, context.noBackupFilesDir.canonicalFile.parentFile)
        assertFalse(context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(id, 0)
        @Suppress("DEPRECATION")
        assertNull(info.sharedUserId)
        assertNotNull(context.packageManager.getLaunchIntentForPackage(id))
        // Resolve a synthetic HTTPS intent only; no request is sent to any network.
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.invalid/"))
            .addCategory(Intent.CATEGORY_BROWSABLE).setPackage(id)
        assertNull(browserIntent.resolveActivity(context.packageManager))
        assertTrue(context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0)
    }
}
