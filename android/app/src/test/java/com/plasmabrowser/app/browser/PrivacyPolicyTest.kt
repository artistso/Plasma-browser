package com.plasmabrowser.app.browser

import org.junit.Assert.*
import org.junit.Test

class PrivacyPolicyTest {
    @Test fun onlyNonprivateCellsAndEdgesAreDurable() {
        val public = BrowserTab("p", url = "https://example.com")
        val private = BrowserTab("s", url = "https://secret.example", isPrivate = true)
        val ids = PrivacyPolicy.durableTabIds(listOf(public, private, BrowserTab("q")))
        assertEquals(setOf("p", "q"), ids)
        val safe = SynapseEdge("public", "p", "q")
        assertEquals(listOf(safe), PrivacyPolicy.durableEdges(listOf(safe, SynapseEdge("leak", "s", "p"), SynapseEdge("bad", "p", "missing")), ids))
        assertTrue(PrivacyPolicy.canExport(public))
        assertFalse(PrivacyPolicy.canExport(private))
        assertFalse(PrivacyPolicy.canExport(null))
    }

    @Test fun modulesCannotNavigatePrivateOrUntrustedSchemes() {
        val public = BrowserTab("p")
        val private = BrowserTab("s", isPrivate = true)
        assertTrue(PrivacyPolicy.canModuleNavigate(public, "https://example.com"))
        assertTrue(PrivacyPolicy.canModuleNavigate(public, UrlResolver.HOME_URL))
        assertFalse(PrivacyPolicy.canModuleNavigate(private, "https://example.com"))
        assertFalse(PrivacyPolicy.canModuleNavigate(null, "https://example.com"))
        listOf("file:///sdcard/private", "javascript:alert(1)", "data:text/html,a", "http://example.com", "https://user:secret@example.com").forEach {
            assertFalse(PrivacyPolicy.canModuleNavigate(public, it))
        }
    }
}
