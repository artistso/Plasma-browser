package com.plasmabrowser.app.browser

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Turns address-bar input into a navigable URL or a search query.
 * Pure Kotlin so unit tests can run on the JVM without Android.
 */
object UrlResolver {
    const val HOME_URL = "plasma://home"
    const val HOME_BASE_URL = "https://plasma.browser/home"
    const val SEARCH_TEMPLATE = "https://duckduckgo.com/?q=%s"

    private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")
    private val ipv4Regex = Regex("""^(\d{1,3}\.){3}\d{1,3}(:\d+)?(/.*)?$""")
    private val hostPortRegex = Regex("""^[a-zA-Z0-9.-]+:\d+(/.*)?$""")

    fun resolve(raw: String): String {
        val input = raw.trim()
        if (input.isEmpty()) return HOME_URL
        if (input.equals("home", ignoreCase = true) || isHome(input)) return HOME_URL
        if (schemeRegex.containsMatchIn(input)) {
            return input
        }
        if (looksLikeUrl(input)) {
            return "https://$input"
        }
        val encoded = URLEncoder.encode(input, StandardCharsets.UTF_8.name())
        return SEARCH_TEMPLATE.format(encoded)
    }

    fun looksLikeUrl(input: String): Boolean {
        val value = input.trim()
        if (value.isEmpty() || value.contains(' ')) return false
        if (value.startsWith("localhost", ignoreCase = true)) return true
        if (ipv4Regex.matches(value)) return true
        if (hostPortRegex.matches(value) && value.contains('.')) return true
        if (!value.contains('.')) return false
        val host = value.substringBefore('/').substringBefore('?').substringBefore('#')
        if (host.startsWith('.') || host.endsWith('.') || host.contains("..")) return false
        return host.any { it.isLetter() }
    }

    fun isSecure(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun displayHost(url: String): String {
        if (isHome(url)) return "Plasma"
        return try {
            val host = URI(url).host
            if (host.isNullOrBlank()) url else host
        } catch (_: Exception) {
            url
        }
    }

    fun isHome(url: String?): Boolean = url.isNullOrBlank() || url.startsWith("plasma://", ignoreCase = true) || url == HOME_BASE_URL

    fun canonicalUrl(url: String): String = if (isHome(url)) HOME_URL else url
}
