package com.plasmabrowser.app.browser

import java.net.URI

/** A failed main-frame load is not a successfully visited page. URL remains the real destination. */
data class NavigationFailure(val url: String, val reason: FailureReason) {
    val canRetry: Boolean get() = (reason == FailureReason.RENDERER && url == UrlResolver.HOME_URL) || runCatching {
        val uri = URI(url)
        uri.host != null && (uri.scheme.equals("http", ignoreCase = true) ||
            uri.scheme.equals("https", ignoreCase = true))
    }.getOrDefault(false)
}

enum class FailureReason(val explanation: String) {
    HOST("The website address could not be resolved."),
    CONNECTION("Plasma could not connect to the website."),
    TIMEOUT("The website did not respond in time."),
    TLS("The secure connection could not be verified. No certificate exception was made."),
    REDIRECT("The website redirected too many times."),
    ADDRESS("This address is not supported or is invalid."),
    RENDERER("The page renderer stopped. Retry opens a fresh renderer; unsaved page state may be lost."),
    OTHER("The website could not be loaded.");

    companion object {
        // android.webkit.WebViewClient's documented ERROR_* values. No untrusted error HTML.
        fun fromWebViewCode(code: Int): FailureReason = when (code) {
            -2 -> HOST
            -6, -7 -> CONNECTION
            -8 -> TIMEOUT
            -9 -> REDIRECT
            -10, -12 -> ADDRESS
            -11 -> TLS
            else -> OTHER
        }
    }
}

/**
 * Keep failure state independent of Chromium's internal error document. A main-frame
 * failure suppresses success/title/progress callbacks until a new real load starts.
 */
class MainFrameNavigation {
    private var awaitingStart = false
    var currentUrl: String? = null
        private set
    var failure: NavigationFailure? = null
        private set

    fun begin(url: String) {
        currentUrl = UrlResolver.canonicalUrl(url)
        failure = null
        awaitingStart = true
    }

    fun started(url: String): Boolean {
        if (isInternalErrorDocument(url) || failure?.url == UrlResolver.canonicalUrl(url)) return false
        begin(url)
        awaitingStart = false
        return true
    }

    fun fail(isMainFrame: Boolean, url: String, reason: FailureReason): NavigationFailure? {
        if (!isMainFrame || isInternalErrorDocument(url) || failure != null) return null
        val destination = UrlResolver.canonicalUrl(url)
        if (awaitingStart && currentUrl != destination) return null // superseded, before new load starts
        awaitingStart = false
        currentUrl = destination
        return NavigationFailure(destination, reason).also { failure = it }
    }

    /** Preserve an existing failure (especially TLS); renderer death never records a visit. */
    fun rendererGone(): NavigationFailure {
        val prior = failure
        if (prior != null) return prior
        val destination = currentUrl ?: UrlResolver.HOME_URL
        return NavigationFailure(destination, FailureReason.RENDERER).also {
            failure = it
            awaitingStart = false
        }
    }

    // SSL callbacks can also originate from subresources and do not expose isForMainFrame.
    fun failTlsIfCurrent(url: String): NavigationFailure? =
        if (UrlResolver.canonicalUrl(url) == currentUrl) fail(true, url, FailureReason.TLS) else null

    fun mayFinish(url: String): Boolean = failure == null && !isInternalErrorDocument(url) &&
        (!awaitingStart || currentUrl == UrlResolver.canonicalUrl(url))

    private fun isInternalErrorDocument(url: String): Boolean =
        url.startsWith("chrome-error:", ignoreCase = true)
}
