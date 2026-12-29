package com.plasmabrowser.app.browser

import org.junit.Assert.*
import org.junit.Test

class ReadingFlowTest {
    private val token = "0123456789abcdef0123456789abcdef"

    @Test fun nativeEndpointGateIsConservative() {
        assertTrue(ReadingFlow.allowsUrl("https://example.com/articles/one"))
        listOf("http://example.com", "https://example.com/login", "https://accounts.example.com/",
            "https://example.com/checkout", "https://example.com/%61uth", "https://example.com/a?code=abc",
            "https://user:secret@example.com", "https://plasma.browser/home", "about:blank",
            "file:///private.html", "javascript:alert(1)", "https://").forEach {
            assertFalse(it, ReadingFlow.allowsUrl(it))
        }
    }

    @Test fun entryAndCleanupScriptsFailClosedOnInvalidInputs() {
        assertEquals("'blocked'", ReadingFlow.enterScript("", token, "https://example.com"))
        assertEquals("'blocked'", ReadingFlow.enterScript("(function(){})", "x');alert(1);", "https://example.com"))
        assertEquals("'blocked'", ReadingFlow.enterScript("(function(){})", token, "https://example.com/login"))
        assertEquals("'blocked'", ReadingFlow.exitScript("", token))
        assertEquals("'blocked'", ReadingFlow.exitScript("(function(){})", "invalid"))
        assertEquals("(function(){})", ReadingFlow.enterScript("(function(){})", token, "https://example.com").substringBeforeLast("("))
        assertTrue(ReadingFlow.exitScript("(function(){})", token).endsWith("(\"$token\")"))
    }

    @Test fun nativeAcceptsOnlyConstantAppliedResult() {
        assertTrue(ReadingFlow.wasApplied("\"applied\""))
        assertFalse(ReadingFlow.wasApplied("\"blocked\""))
        assertFalse(ReadingFlow.wasApplied("applied"))
        assertFalse(ReadingFlow.wasApplied(null))
        assertFalse(ReadingFlow.wasApplied("{\"state\":\"applied\"}"))
    }
}
