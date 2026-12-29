package com.plasmabrowser.app.engine

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.TimeUnit

/** A bounded, no-redirect bridge; the caller must explicitly approve each page URL. */
class PlasmaEngineClient(private val settingsProvider: () -> EngineSettings) {
    fun health(): EngineResult {
        val settings = settingsProvider()
        val http = request(settings, EngineEndpoints.HEALTH, EngineAction.Health, null)
        if (http.ok) return http.copy(title = "HTTP API")
        // Do not follow redirects, and do not hide a permission or transport failure.
        if (http.title != "HTTP 404") return http
        val cdp = request(settings, EngineEndpoints.CDP_VERSION, EngineAction.Health, null)
        return if (cdp.ok) cdp.copy(title = "CDP") else cdp
    }

    fun run(action: EngineAction, url: String, spec: String): EngineResult {
        return try {
            if (action == EngineAction.Health) return health()
            val payload = JSONObject().put("url", EngineSecurity.publicSource(url))
            if (action == EngineAction.Extract) {
                require(spec.length <= EngineSecurity.MAX_SPEC_CHARS) { "Extract spec is too long." }
                payload.put("spec", spec)
            }
            if (action == EngineAction.Screenshot) payload.put("full_page", true).put("json", true)
            request(settingsProvider(), EngineEndpoints.pathFor(action), action, payload)
        } catch (error: IllegalArgumentException) {
            EngineResult(false, "Rejected", error.message ?: "Invalid engine request.")
        }
    }

    private fun request(settings: EngineSettings, path: String, action: EngineAction, payload: JSONObject?): EngineResult {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = settings.baseUrl() + path
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60)
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = if (payload == null) "GET" else "POST"
                connectTimeout = 8_000
                readTimeout = 10_000
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Accept-Encoding", "identity")
                if (settings.token.isNotBlank()) setRequestProperty("Authorization", "Bearer ${settings.token}")
            }
            connection = conn
            if (payload != null) {
                val requestBytes = payload.toString().toByteArray(StandardCharsets.UTF_8)
                require(requestBytes.size <= 128 * 1024) { "Engine request exceeds the size limit." }
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setFixedLengthStreamingMode(requestBytes.size)
                conn.outputStream.use { it.write(requestBytes) }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return EngineResult(false, "HTTP $code", if (code in 300..399) "Engine redirects are blocked." else "Engine returned HTTP $code.")
            }
            val contentType = conn.contentType.orEmpty().substringBefore(';').lowercase()
            val limit = if (action == EngineAction.Screenshot) EngineSecurity.MAX_RESPONSE_BYTES else EngineSecurity.MAX_TEXT_BYTES
            check(conn.contentLengthLong <= limit) { "Engine response exceeds the size limit." }
            val bytes = EngineSecurity.readBounded(conn.inputStream, limit, deadline)
            if (action == EngineAction.Screenshot) {
                val image = if (looksLikePng(bytes)) bytes else decodeJsonImage(bytes.toString(StandardCharsets.UTF_8))
                if (image == null || !looksLikePng(image)) return EngineResult(false, "Screenshot", "Engine did not return a PNG screenshot.")
                return EngineResult(true, "Screenshot", "Captured ${image.size} bytes", image, "image/png")
            }
            EngineResult(true, action.name, bytes.toString(StandardCharsets.UTF_8), contentType = contentType.ifBlank { "text/plain" })
        } catch (error: IllegalArgumentException) {
            EngineResult(false, "Rejected", error.message ?: "Invalid engine settings.")
        } catch (error: IllegalStateException) {
            EngineResult(false, "Engine limit", error.message ?: "Engine resource limit reached.")
        } catch (_: Exception) {
            EngineResult(false, "Engine unavailable", "Connection failed or timed out. Check the configured HTTPS endpoint and certificate.")
        } finally {
            connection?.disconnect()
        }
    }

    private fun decodeJsonImage(text: String): ByteArray? = try {
        val obj = JSONObject(text)
        val encoded = when {
            obj.has("base64") -> obj.optString("base64")
            obj.optJSONObject("screenshot")?.has("base64") == true -> obj.getJSONObject("screenshot").optString("base64")
            obj.has("data") -> obj.optString("data")
            else -> ""
        }
        if (encoded.isBlank()) null else Base64.getDecoder().decode(encoded)
    } catch (_: Exception) { null }

    private fun looksLikePng(bytes: ByteArray): Boolean =
        bytes.size >= 8 && bytes.sliceArray(0..7).contentEquals(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a))
}
