package com.plasmabrowser.app.engine

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class EngineTransportTest {
    private fun server(block: (HttpServer, PlasmaEngineClient) -> Unit) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.start()
        try { block(server, PlasmaEngineClient { EngineSettings(port = server.address.port) }) }
        finally { server.stop(0) }
    }

    @Test fun redirectsNeverFollow() = server { server, client ->
        val visited = AtomicInteger()
        server.createContext("/health") { req ->
            req.responseHeaders.add("Location", "/other")
            req.sendResponseHeaders(302, -1)
            req.close()
        }
        server.createContext("/other") { req -> visited.incrementAndGet(); req.sendResponseHeaders(200, -1); req.close() }
        val result = client.health()
        assertFalse(result.ok)
        assertEquals("HTTP 302", result.title)
        assertEquals(0, visited.get())
    }

    @Test fun oversizedResponseRejected() = server { server, client ->
        server.createContext("/health") { req ->
            req.sendResponseHeaders(200, EngineSecurity.MAX_TEXT_BYTES.toLong() + 1L)
            req.close()
        }
        assertFalse(client.health().ok)
    }

    @Test fun exportContainsOnlyApprovedUrlNoLivePageOrCookies() = server { server, client ->
        val payload = AtomicReference<String>()
        val cookie = AtomicReference<String?>()
        server.createContext("/v1/markdown") { req ->
            payload.set(req.requestBody.bufferedReader().use { it.readText() })
            cookie.set(req.requestHeaders.getFirst("Cookie"))
            val response = "public result".toByteArray()
            req.sendResponseHeaders(200, response.size.toLong())
            req.responseBody.use { it.write(response) }
        }
        assertTrue(client.run(EngineAction.Markdown, "https://example.com/#secret", "").ok)
        val json = JSONObject(payload.get())
        assertEquals(setOf("url"), json.keySet())
        assertEquals("https://example.com/", json.getString("url"))
        assertNull(cookie.get())
    }
}
