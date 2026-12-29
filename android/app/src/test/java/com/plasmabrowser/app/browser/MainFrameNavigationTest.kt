package com.plasmabrowser.app.browser

import org.junit.Assert.*
import org.junit.Test

class MainFrameNavigationTest {
    @Test fun subresourceDoesNotReplaceMainFrame() {
        val state = MainFrameNavigation()
        state.begin("https://example.com")
        assertNull(state.fail(false, "https://cdn.example.com/image", FailureReason.TIMEOUT))
        assertTrue(state.mayFinish("https://example.com"))
        assertNull(state.failure)
    }

    @Test fun failureRetainsDestinationAndBlocksSyntheticSuccess() {
        val state = MainFrameNavigation()
        val url = "https://example.invalid/path?q=one"
        state.begin(url)
        val failure = state.fail(true, url, FailureReason.fromWebViewCode(-2))
        assertEquals(url, failure?.url)
        assertEquals(FailureReason.HOST, failure?.reason)
        assertTrue(failure!!.canRetry)
        assertFalse(state.mayFinish(url))
        assertFalse(state.started("chrome-error://chromewebdata/"))
        assertFalse(state.mayFinish("chrome-error://chromewebdata/"))
        assertEquals(failure, state.failure)
        assertNull(state.fail(true, url, FailureReason.OTHER))
        state.begin(url)
        assertNull(state.failure)
        assertTrue(state.mayFinish(url))
    }

    @Test fun supersededRequestCannotReplaceNewPendingLoad() {
        val state = MainFrameNavigation()
        state.begin("https://old.example")
        state.begin("https://new.example")
        assertNull(state.fail(true, "https://old.example", FailureReason.CONNECTION))
        assertFalse(state.mayFinish("https://old.example"))
        assertTrue(state.started("https://new.example"))
        // A main-frame redirect failure still identifies the actual failed destination.
        assertEquals("https://new.example/redirect", state.fail(true, "https://new.example/redirect", FailureReason.HOST)?.url)
    }

    @Test fun tlsFailureOnlyReplacesMatchingMainFrame() {
        val state = MainFrameNavigation()
        state.begin("https://example.com/")
        assertNull(state.failTlsIfCurrent("https://cdn.example.com/asset"))
        assertEquals(FailureReason.TLS, state.failTlsIfCurrent("https://example.com/")?.reason)
        assertFalse(state.mayFinish("https://example.com/"))
    }

    @Test fun retryNeverLoadsNonWebScheme() {
        assertFalse(NavigationFailure("javascript:alert(1)", FailureReason.ADDRESS).canRetry)
        assertFalse(NavigationFailure("file:///tmp/a", FailureReason.ADDRESS).canRetry)
        assertFalse(NavigationFailure("https://", FailureReason.ADDRESS).canRetry)
        assertTrue(NavigationFailure("http://example.com", FailureReason.CONNECTION).canRetry)
    }

    @Test fun rendererDeathPreservesOriginalDestinationAndBlocksSuccess() {
        val state = MainFrameNavigation()
        state.begin("https://example.com/article")
        val failure = state.rendererGone()
        assertEquals(FailureReason.RENDERER, failure.reason)
        assertEquals("https://example.com/article", failure.url)
        assertTrue(failure.canRetry)
        assertFalse(state.mayFinish(failure.url))
        assertEquals(failure, state.rendererGone())
        state.begin(failure.url)
        assertNull(state.failure)
        assertTrue(state.mayFinish(failure.url))
    }

    @Test fun rendererDeathDoesNotEraseTlsFailure() {
        val state = MainFrameNavigation()
        state.begin("https://example.com")
        val tls = state.failTlsIfCurrent("https://example.com")
        assertEquals(tls, state.rendererGone())
        assertEquals(FailureReason.TLS, state.failure?.reason)
    }

    @Test fun rendererHomeRetryIsLocalAndOtherSchemesStayBlocked() {
        assertEquals(UrlResolver.HOME_URL, MainFrameNavigation().rendererGone().url)
        assertTrue(NavigationFailure(UrlResolver.HOME_URL, FailureReason.RENDERER).canRetry)
        assertFalse(NavigationFailure(UrlResolver.HOME_URL, FailureReason.ADDRESS).canRetry)
        assertFalse(NavigationFailure("data:text/html,hidden", FailureReason.RENDERER).canRetry)
        assertFalse(NavigationFailure("javascript:alert(1)", FailureReason.RENDERER).canRetry)
    }

    @Test fun homeIsCanonicalAndNewPageResetsFailure() {
        val state = MainFrameNavigation()
        state.begin("https://example.invalid")
        state.fail(true, "https://example.invalid", FailureReason.HOST)
        assertTrue(state.started(UrlResolver.HOME_BASE_URL))
        assertEquals(UrlResolver.HOME_URL, state.currentUrl)
        assertNull(state.failure)
    }
}
