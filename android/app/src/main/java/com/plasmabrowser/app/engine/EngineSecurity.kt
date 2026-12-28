package com.plasmabrowser.app.engine

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URI

/** Release-alpha policy: only explicit public HTTPS page jobs; no live WebView DOM. */
object EngineSecurity {
    const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024
    const val MAX_TEXT_BYTES = 512 * 1024
    const val MAX_SPEC_CHARS = 16_384
    const val MAX_SOURCE_CHARS = 8_192
    const val LOOPBACK = "127.0.0.1"

    fun endpoint(settings: EngineSettings): String {
        val host = settings.host.trim()
        require(settings.host.none { it.isISOControl() } && host.isNotEmpty() && host.length <= 253 &&
            host.matches(Regex("[A-Za-z0-9.-]+")) &&
            host.split('.').all { it.isNotEmpty() && it.length <= 63 && it.first().isLetterOrDigit() && it.last().isLetterOrDigit() }) {
            "Enter a DNS name or IPv4 address, without a URL, port, path or credentials."
        }
        require(settings.port in 1..65535) { "Port must be 1–65535." }
        require(settings.useHttps || host == LOOPBACK) { "Remote engine connections require HTTPS." }
        require(settings.useHttps || settings.token.isBlank()) { "Bearer tokens require HTTPS." }
        require(settings.token.length <= 4096 && settings.token.none { it.isISOControl() }) { "Invalid bearer token." }
        val uri = try { URI(if (settings.useHttps) "https" else "http", null, host, settings.port, null, null, null) }
        catch (_: Exception) { throw IllegalArgumentException("Invalid engine host.") }
        require(uri.host != null) { "Invalid engine host." }
        return uri.toASCIIString()
    }

    fun publicSource(url: String): String {
        require(url.length <= MAX_SOURCE_CHARS) { "Page URL is too long." }
        val uri = try { URI(url) } catch (_: Exception) { throw IllegalArgumentException("Invalid page URL.") }
        require(uri.scheme.equals("https", ignoreCase = true) && uri.host != null && uri.userInfo == null) {
            "Engine jobs require a public HTTPS page URL with no embedded credentials."
        }
        val host = uri.host.lowercase().trimEnd('.')
        val tld = host.substringAfterLast('.')
        val dnsSuffix = tld.matches(Regex("[a-z]{2,63}|xn--[a-z0-9-]{2,59}"))
        require(host.contains('.') && !host.endsWith(".local") && !host.endsWith(".localhost") &&
            !host.endsWith(".internal") && !host.endsWith(".lan") && dnsSuffix &&
            ':' !in host) { "Engine jobs require a public DNS hostname; local and literal IP URLs are blocked." }
        // This is only a client-side check, not a server-side DNS or SSRF sandbox.
        // URL fragments can contain authentication tokens and do not affect HTTP retrieval.
        return url.substringBefore('#')
    }

    fun readBounded(input: InputStream, limit: Int, deadlineNanos: Long): ByteArray {
        val result = ByteArrayOutputStream(minOf(limit, 8192))
        val buffer = ByteArray(8192)
        input.use {
            while (true) {
                check(System.nanoTime() < deadlineNanos) { "Engine response timed out." }
                val count = it.read(buffer)
                if (count < 0) break
                check(count <= limit - result.size()) { "Engine response exceeds the size limit." }
                result.write(buffer, 0, count)
            }
        }
        return result.toByteArray()
    }
}
