package com.plasmabrowser.app.engine

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class EngineTransportTest {
    // Android's Gradle unit-test compile classpath doesn't expose jdk.httpserver.
    // This small loopback-only HTTP fixture uses Android-compatible java.net APIs.
    private data class Request(val path: String, val headers: Map<String, String>, val body: String)
    private data class Response(
        val status: String,
        val body: ByteArray = ByteArray(0),
        val declaredLength: Int = body.size,
        val location: String? = null,
    )

    private fun line(input: InputStream): String {
        val out = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1 || b == 10) break
            check(out.size() < 8192) { "Header line too long for test fixture" }
            if (b != 13) out.write(b)
        }
        return out.toString(StandardCharsets.US_ASCII.name())
    }

    private fun withServer(
        respond: (Request) -> Response,
        block: (PlasmaEngineClient) -> Unit,
    ) {
        val server = ServerSocket(0, 8, InetAddress.getByName("127.0.0.1"))
        val failure = AtomicReference<Throwable?>()
        val worker = thread(isDaemon = true, name = "engine-loopback-test") {
            try {
                while (!server.isClosed) {
                    server.accept().use { socket ->
                        socket.soTimeout = 3000
                        val input = BufferedInputStream(socket.getInputStream())
                        val start = line(input)
                        if (start.isEmpty()) return@use
                        val path = start.split(' ')[1]
                        val headers = mutableMapOf<String, String>()
                        while (true) {
                            val header = line(input)
                            if (header.isEmpty()) break
                            headers[header.substringBefore(':').trim().lowercase()] = header.substringAfter(':').trim()
                        }
                        val length = headers["content-length"]?.toIntOrNull() ?: 0
                        require(length in 0..131072)
                        val body = ByteArray(length)
                        var offset = 0
                        while (offset < length) {
                            val read = input.read(body, offset, length - offset)
                            check(read > 0)
                            offset += read
                        }
                        val response = respond(Request(path, headers, body.toString(StandardCharsets.UTF_8)))
                        val head = buildString {
                            append("HTTP/1.1 ${response.status}\r\n")
                            append("Connection: close\r\n")
                            append("Content-Length: ${response.declaredLength}\r\n")
                            response.location?.let { append("Location: $it\r\n") }
                            append("\r\n")
                        }
                        socket.getOutputStream().apply {
                            write(head.toByteArray(StandardCharsets.US_ASCII))
                            write(response.body)
                            flush()
                        }
                    }
                }
            } catch (e: Throwable) {
                if (!server.isClosed) failure.set(e)
            }
        }
        try {
            block(PlasmaEngineClient { EngineSettings(port = server.localPort) })
        } finally {
            server.close()
            worker.join(5000)
            check(!worker.isAlive) { "Loopback fixture did not terminate" }
            failure.get()?.let { throw AssertionError("Loopback fixture failed", it) }
        }
    }

    @Test fun redirectsNeverFollow() {
        val visited = AtomicInteger()
        withServer(respond = { req ->
            if (req.path == "/health") Response("302 Found", location = "/other")
            else { visited.incrementAndGet(); Response("200 OK") }
        }) { client ->
            val result = client.health()
            assertFalse(result.ok)
            assertEquals("HTTP 302", result.title)
            assertEquals(0, visited.get())
        }
    }

    @Test fun oversizedResponseRejected() {
        withServer(respond = { Response("200 OK", declaredLength = EngineSecurity.MAX_TEXT_BYTES + 1) }) { client ->
            val result = client.health()
            assertFalse(result.ok)
            assertEquals("Engine limit", result.title)
        }
    }

    @Test fun exportContainsOnlyApprovedUrlNoLivePageOrCookies() {
        val payload = AtomicReference<String>()
        val cookie = AtomicReference<String?>()
        withServer(respond = { req ->
            assertEquals("/v1/markdown", req.path)
            payload.set(req.body)
            cookie.set(req.headers["cookie"])
            Response("200 OK", "public result".toByteArray())
        }) { client ->
            assertTrue(client.run(EngineAction.Markdown, "https://example.com/#secret", "").ok)
            val json = JSONObject(payload.get())
            assertEquals(setOf("url"), json.keySet())
            assertEquals("https://example.com/", json.getString("url"))
            assertNull(cookie.get())
        }
    }
}
