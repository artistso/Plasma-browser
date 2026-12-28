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
}
