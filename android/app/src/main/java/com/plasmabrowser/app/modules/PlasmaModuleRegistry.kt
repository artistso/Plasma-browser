package com.plasmabrowser.app.modules

/**
 * Central plugin registry. Built-in features and future bloodtype / DNA / RNA / lung
 * modules share this surface so the browser core stays stable.
 */
class PlasmaModuleRegistry(
    val tabs: TabHost,
    val page: PageHost,
    val network: NetworkHost,
    val automation: AutomationHost,
) {
    private val modules = linkedMapOf<String, PlasmaModule>()
    private val networkListeners = mutableListOf<(NetworkEvent) -> Unit>()

    @Synchronized
    fun register(module: PlasmaModule) {
        require(module.id.isNotBlank()) { "Module id must not be blank" }
        modules[module.id]?.onUnregister()
        modules[module.id] = module
        module.onRegister(this)
    }

    @Synchronized
    fun unregister(id: String) {
        modules.remove(id)?.onUnregister()
    }

    @Synchronized
    fun modules(): List<PlasmaModule> = modules.values.toList()

    @Synchronized
    fun module(id: String): PlasmaModule? = modules[id]

    fun dispatchTabOpened(tab: TabSnapshot) = snapshot().forEach { it.onTabOpened(tab) }
    fun dispatchTabClosed(tab: TabSnapshot) = snapshot().forEach { it.onTabClosed(tab) }
    fun dispatchTabSelected(tab: TabSnapshot) = snapshot().forEach { it.onTabSelected(tab) }
    fun dispatchPageStarted(context: PageContext) = snapshot().forEach { it.onPageStarted(context) }
    fun dispatchPageFinished(context: PageContext) = snapshot().forEach { it.onPageFinished(context) }
    fun dispatchAutomation(request: AutomationRequest) = snapshot().forEach { it.onAutomation(request) }

    fun dispatchNetwork(event: NetworkEvent) {
        snapshot().forEach { it.onNetwork(event) }
        networkListeners.toList().forEach { it(event) }
    }

    fun addNetworkListener(listener: (NetworkEvent) -> Unit) {
        networkListeners += listener
    }

    @Synchronized
    private fun snapshot(): List<PlasmaModule> = modules.values.toList()
}
