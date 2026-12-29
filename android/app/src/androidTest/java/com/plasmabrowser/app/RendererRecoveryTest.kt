package com.plasmabrowser.app

import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.plasmabrowser.app.browser.UrlResolver
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Deliberately exits only our own synthetic home renderer on a clean throwaway
 * test install. Does not send traffic, inject JS, or browse a real account.
 */
@RunWith(AndroidJUnit4::class)
class RendererRecoveryTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rendererExitLeavesRetryableHomeCellAndCreatesNewWebView() {
        lateinit var oldView: WebView
        rule.waitUntil(timeoutMillis = 20_000L) {
            rule.runOnIdle {
                val view = findWebView(rule.activity.window.decorView)
                if (view != null && UrlResolver.isHome(view.url) &&
                    !view.url.isNullOrBlank() && view.progress == 100 &&
                    view.webViewRenderProcess != null) {
                    oldView = view
                    true
                } else false
            }
        }
        rule.runOnIdle {
            assertTrue("Requires multiprocess Android WebView on a clean test installation",
                oldView.webViewRenderProcess?.terminate() == true)
        }
        rule.waitUntil(timeoutMillis = 20_000L) {
            rule.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Retry").assertIsDisplayed().performClick()
        rule.waitUntil(timeoutMillis = 20_000L) {
            rule.runOnIdle {
                val next = findWebView(rule.activity.window.decorView)
                next != null && next !== oldView && !next.url.isNullOrBlank() &&
                    UrlResolver.isHome(next.url) && next.progress == 100
            }
        }
        rule.runOnIdle {
            assertNotSame(oldView, findWebView(rule.activity.window.decorView))
            assertNull(oldView.parent)
        }
    }

    private fun findWebView(root: View): WebView? {
        if (root is WebView) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findWebView(root.getChildAt(index))?.let { return it }
            }
        }
        return null
    }
}
