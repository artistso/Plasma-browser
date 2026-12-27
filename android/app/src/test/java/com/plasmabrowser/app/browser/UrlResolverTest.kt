package com.plasmabrowser.app.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlResolverTest {
    @Test
    fun emptyInputOpensHome() {
        assertEquals(UrlResolver.HOME_URL, UrlResolver.resolve("  "))
    }

    @Test
    fun bareDomainGetsHttps() {
        assertEquals("https://example.com", UrlResolver.resolve("example.com"))
        assertEquals("https://news.ycombinator.com/item?id=1", UrlResolver.resolve("news.ycombinator.com/item?id=1"))
    }

    @Test
    fun keepsExplicitScheme() {
        assertEquals("http://example.com", UrlResolver.resolve("http://example.com"))
        assertEquals("https://example.com/a", UrlResolver.resolve("https://example.com/a"))
    }

    @Test
    fun searchQueriesAreEncoded() {
        val resolved = UrlResolver.resolve("plasma browser tablets")
        assertTrue(resolved.startsWith("https://duckduckgo.com/?q="))
        assertTrue(resolved.contains("plasma"))
    }

    @Test
    fun localhostAndIpLookLikeUrls() {
        assertTrue(UrlResolver.looksLikeUrl("localhost:9222"))
        assertTrue(UrlResolver.looksLikeUrl("127.0.0.1:9222/health"))
        assertFalse(UrlResolver.looksLikeUrl("plasma browser"))
    }

    @Test
    fun httpsDetection() {
        assertTrue(UrlResolver.isSecure("https://example.com"))
        assertFalse(UrlResolver.isSecure("http://example.com"))
    }
}
