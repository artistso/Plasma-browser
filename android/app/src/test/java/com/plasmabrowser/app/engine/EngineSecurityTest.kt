package com.plasmabrowser.app.engine

import java.io.ByteArrayInputStream
import org.junit.Assert.*
import org.junit.Test

class EngineSecurityTest {
    @Test fun onlyLiteralLoopbackMayUseHttpWithoutToken() {
        assertEquals("http://127.0.0.1:9222", EngineSettings().baseUrl())
        assertThrows(IllegalArgumentException::class.java) { EngineSettings(host = "localhost").baseUrl() }
        assertThrows(IllegalArgumentException::class.java) { EngineSettings(host = "192.168.0.2").baseUrl() }
        assertThrows(IllegalArgumentException::class.java) { EngineSettings(token = "secret").baseUrl() }
        assertEquals("https://engine.example.com:443", EngineSettings(host = "engine.example.com", port = 443, token = "secret", useHttps = true).baseUrl())
    }

    @Test fun rejectsMaliciousOrMalformedHosts() {
        listOf("https://engine.example", "myhost/path", "myhost@evil.example", "myhost?x=y", "myhost#hash", "myhost:443", "myhost\n", "-myhost", "a..b", "999.999.999.999").forEach {
            assertThrows("accepted $it", IllegalArgumentException::class.java) { EngineSettings(host = it, useHttps = true).baseUrl() }
        }
        assertThrows(IllegalArgumentException::class.java) { EngineSettings(port = 65536).baseUrl() }
        assertThrows(IllegalArgumentException::class.java) { EngineSettings(token = "x\r\nInjected: yes", useHttps = true).baseUrl() }
    }

    @Test fun publicHttpsPageOnlyAndFragmentsAreNotExported() {
        assertEquals("https://example.com/doc?q=x", EngineSecurity.publicSource("https://example.com/doc?q=x#token"))
        listOf("http://example.com", "data:text/html,test", "file:///sdcard/private", "https://user:password@example.com", "https://127.0.0.1", "https://0x7f.0.0.1", "https://localhost", "https://foo.local", "https://[::1]", "about:blank").forEach {
            assertThrows("accepted $it", IllegalArgumentException::class.java) { EngineSecurity.publicSource(it) }
        }
    }

    @Test fun capsResponseBytesAndDeadline() {
        assertArrayEquals(byteArrayOf(1, 2), EngineSecurity.readBounded(ByteArrayInputStream(byteArrayOf(1, 2)), 2, Long.MAX_VALUE))
        assertThrows(IllegalStateException::class.java) { EngineSecurity.readBounded(ByteArrayInputStream(ByteArray(3)), 2, Long.MAX_VALUE) }
        assertThrows(IllegalStateException::class.java) { EngineSecurity.readBounded(ByteArrayInputStream(byteArrayOf(1)), 2, 0L) }
    }
}
