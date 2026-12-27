package com.plasmabrowser.app.modules

/**
 * Snapshot of a tab that future modules can observe without touching WebView internals.
 */
data class TabSnapshot(
    val id: String,
    val url: String,
    val title: String,
    val isPrivate: Boolean,
)

/**
 * Page context handed to modules after navigation or load.
 */
data class PageContext(
    val tabId: String,
    val url: String,
    val title: String,
    val isPrivate: Boolean,
    val html: String? = null,
)

/**
 * Network event seam. bloodtype / DNA / RNA / lung modules can filter or annotate traffic later.
 */
data class NetworkEvent(
    val tabId: String,
    val url: String,
    val method: String = "GET",
    val isMainFrame: Boolean = true,
)

/**
 * Automation request a module may issue through the registry.
 */
data class AutomationRequest(
    val tabId: String,
    val action: String,
    val payload: String = "",
)

/**
 * Host surfaces the browser core exposes to modules.
 */
interface TabHost {
    fun currentTab(): TabSnapshot?
    fun tabs(): List<TabSnapshot>
    fun openTab(url: String, privateTab: Boolean = false)
    fun closeTab(tabId: String)
    fun selectTab(tabId: String)
}

interface PageHost {
    fun currentPage(): PageContext?
    fun evaluate(tabId: String, script: String, callback: (String?) -> Unit)
    fun loadUrl(tabId: String, url: String)
}

interface NetworkHost {
    fun observe(listener: (NetworkEvent) -> Unit)
}

interface AutomationHost {
    fun run(request: AutomationRequest)
}

/**
 * A Plasma module plugs into tabs, page context, network, and automation.
 * Upcoming repos register through [PlasmaModuleRegistry] using the ids in [IntegrationSeams].
 */
interface PlasmaModule {
    val id: String
    val displayName: String
    val version: String get() = "0.0.0"

    fun onRegister(registry: PlasmaModuleRegistry) {}
    fun onUnregister() {}
    fun onTabOpened(tab: TabSnapshot) {}
    fun onTabClosed(tab: TabSnapshot) {}
    fun onTabSelected(tab: TabSnapshot) {}
    fun onPageStarted(context: PageContext) {}
    fun onPageFinished(context: PageContext) {}
    fun onNetwork(event: NetworkEvent) {}
    fun onAutomation(request: AutomationRequest) {}
}
