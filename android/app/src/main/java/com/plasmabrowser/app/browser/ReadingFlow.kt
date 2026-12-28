package com.plasmabrowser.app.browser

import org.json.JSONObject
import java.net.URI
import java.util.Locale

/** Native-selected, one-document preview. No document-start injection, persistence or page bridge. */
object ReadingFlow {
    private val tokenPattern = Regex("[a-f0-9]{32}")
    private val sensitive = Regex("login|log-in|signin|sign-in|signout|logout|oauth|auth|account|checkout|payment|billing|password|verify|verification|captcha|challenge|two-factor|2fa|mfa|sso")
    private val secretQuery = Regex("(^|&)(token|access_token|id_token|code|session|password|credential|secret)=")

    fun allowsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return runCatching {
            val uri = URI(url)
            val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
            val path = uri.path?.lowercase(Locale.ROOT).orEmpty()
            val query = uri.query?.lowercase(Locale.ROOT).orEmpty()
            uri.scheme.equals("https", ignoreCase = true) &&
                host.isNotBlank() && host.contains('.') && uri.rawUserInfo == null &&
                host != "plasma.browser" && host != "localhost" &&
                !sensitive.containsMatchIn(host + path) && !secretQuery.containsMatchIn(query)
        }.getOrDefault(false)
    }

    fun enterScript(engine: String, token: String, url: String): String =
        if (engine.isBlank() || !tokenPattern.matches(token) || !allowsUrl(url)) "'blocked'"
        else engine.trim() + "(" + JSONObject.quote(token) + "," + JSONObject.quote(url) + ")"

    fun exitScript(engine: String, token: String): String =
        if (engine.isBlank() || !tokenPattern.matches(token)) "'blocked'"
        else engine.trim() + "(" + JSONObject.quote(token) + ")"

    fun wasApplied(result: String?): Boolean = result == "\"applied\""
}
