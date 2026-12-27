package com.plasmabrowser.app.engine

import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.Base64

class PlasmaEngineClient(
    private val settingsProvider: () -> EngineSettings,
) {
    fun health(): EngineResult {
        val settings = settingsProvider()
        val http = get(settings, EngineEndpoints.HEALTH)
        if (http.ok) return http.copy(title = "HTTP API")
        val cdp = get(settings, EngineEndpoints.CDP_VERSION)
        if (cdp.ok) return cdp.copy(title = "CDP")
        return EngineResult(
            ok = false,
            title = "Unreachable",
            body = http.body.ifBlank { cdp.body }.ifBlank { "Could not reach ${settings.baseUrl()}" },
        )
    }

    fun markdown(url: String, html: String?): EngineResult =
        post(EngineAction.Markdown, pagePayload(url, html))

    fun html(url: String, html: String?): EngineResult =
        post(EngineAction.Html, pagePayload(url, html))

    fun extract(url: String, html: String?, spec: String): EngineResult {
        val payload = pagePayload(url, html).put("spec", spec)
        return post(EngineAction.Extract, payload)
    }

    fun screenshot(url: String, html: String?): EngineResult {
        val payload = pagePayload(url, html)
            .put("full_page", true)
            .put("json", true)
        return post(EngineAction.Screenshot, payload)
    }

    private fun pagePayload(url: String, html: String?): JSONObject {
        val payload = JSONObject()
        if (!html.isNullOrBlank() && (url.startsWith("plasma://") || url.startsWith("data:") || url == "about:blank")) {
            payload.put("html", html)
        } else if (url.startsWith("http://") || url.startsWith("https://")) {
            payload.put("url", url)
            if (!html.isNullOrBlank()) payload.put("html", html)
        } else if (!html.isNullOrBlank()) {
            payload.put("html", html)
        } else {
            payload.put("url", url)
        }
        return payload
    }

    private fun post(action: EngineAction, payload: JSONObject): EngineResult {
        val settings = settingsProvider()
        val endpoint = settings.baseUrl() + EngineEndpoints.pathFor(action)
        return try {
            val connection = open(endpoint, settings, "POST")
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { stream ->
                stream.write(payload.toString().toByteArray(StandardCharsets.UTF_8))
            }
            read(connection, action)
        } catch (error: Exception) {
            EngineResult(false, action.name, error.message ?: "Engine request failed")
        }
    }

    private fun get(settings: EngineSettings, path: String): EngineResult {
        return try {
            val connection = open(settings.baseUrl() + path, settings, "GET")
            read(connection, EngineAction.Health)
        } catch (error: Exception) {
            EngineResult(false, "Health", error.message ?: "Health check failed")
        }
    }

    private fun open(endpoint: String, settings: EngineSettings, method: String): HttpURLConnection {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 60_000
            instanceFollowRedirects = true
        }
        if (settings.token.isNotBlank()) {
            connection.setRequestProperty("Authorization", "Bearer ${settings.token}")
        }
        return connection
    }

    private fun read(connection: HttpURLConnection, action: EngineAction): EngineResult {
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val contentType = connection.contentType.orEmpty()
        val bytes = stream?.readBytes() ?: ByteArray(0)
        connection.disconnect()
        if (code !in 200..299) {
            val text = bytes.toString(StandardCharsets.UTF_8)
            return EngineResult(false, "HTTP $code", text.ifBlank { "Engine returned HTTP $code" })
        }
        if (contentType.contains("image/") || action == EngineAction.Screenshot && looksLikePng(bytes)) {
            return EngineResult(
                ok = true,
                title = "Screenshot",
                body = "Captured ${bytes.size} bytes",
                imageBytes = bytes,
                contentType = contentType.ifBlank { "image/png" },
            )
        }
        val text = bytes.toString(StandardCharsets.UTF_8)
        val image = decodeJsonImage(text)
        return if (image != null) {
            EngineResult(true, "Screenshot", "Captured ${image.size} bytes", image, "image/png")
        } else {
            EngineResult(true, action.name, pretty(text), contentType = contentType.ifBlank { "text/plain" })
        }
    }

    private fun decodeJsonImage(text: String): ByteArray? {
        return try {
            val obj = JSONObject(text)
            val base64 = when {
                obj.has("base64") -> obj.optString("base64")
                obj.optJSONObject("screenshot")?.has("base64") == true ->
                    obj.getJSONObject("screenshot").optString("base64")
                obj.has("data") && obj.optString("data").length > 64 -> obj.optString("data")
                else -> ""
            }
            if (base64.isBlank()) null else Base64.getDecoder().decode(base64)
        } catch (_: Exception) {
            null
        }
    }

    private fun pretty(text: String): String {
        val trimmed = text.trim()
        return try {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                else -> text
            }
        } catch (_: Exception) {
            text
        }
    }

    private fun looksLikePng(bytes: ByteArray): Boolean =
        bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()

    @Suppress("unused")
    private fun readText(connection: HttpURLConnection): String {
        val stream = connection.inputStream ?: return ""
        return BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
    }
}
