package com.plasmabrowser.app.browser

import java.net.URI

/** Do not claim incognito isolation until a separate, ephemeral WebView profile exists. */
object PrivacyPolicy {
    const val PRIVATE_PAUSED = "Private Cells are paused until isolated WebView profiles are verified."
    fun canExport(tab: BrowserTab?): Boolean = tab != null && !tab.isPrivate
    fun canModuleNavigate(tab: BrowserTab?, url: String): Boolean {
        if (!canExport(tab)) return false
        if (url == UrlResolver.HOME_URL) return true
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) && uri.host != null && uri.userInfo == null
    }

    fun durableTabIds(tabs: List<BrowserTab>): Set<String> = tabs.filterNot { it.isPrivate }.map { it.id }.toSet()
    fun durableEdges(edges: List<SynapseEdge>, ids: Set<String>): List<SynapseEdge> =
        edges.filter { it.fromId in ids && it.toId in ids }
}
