package com.plasmabrowser.app.browser

/** Do not claim incognito isolation until a separate, ephemeral WebView profile exists. */
object PrivacyPolicy {
    const val PRIVATE_PAUSED = "Private Cells are paused until isolated WebView profiles are verified."
    fun canExport(tab: BrowserTab?): Boolean = tab != null && !tab.isPrivate
    fun durableTabIds(tabs: List<BrowserTab>): Set<String> = tabs.filterNot { it.isPrivate }.map { it.id }.toSet()
    fun durableEdges(edges: List<SynapseEdge>, ids: Set<String>): List<SynapseEdge> =
        edges.filter { it.fromId in ids && it.toId in ids }
}
