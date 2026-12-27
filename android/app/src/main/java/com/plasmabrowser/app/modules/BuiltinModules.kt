package com.plasmabrowser.app.modules

/**
 * Built-in modules shipped with the tablet browser. Future repos should follow
 * the same registration pattern instead of editing browser core classes.
 */
class BookmarksModule : PlasmaModule {
    override val id: String = "plasma.bookmarks"
    override val displayName: String = "Bookmarks"
    override val version: String = "0.1.0"
}

class HistoryModule : PlasmaModule {
    override val id: String = "plasma.history"
    override val displayName: String = "History"
    override val version: String = "0.1.0"
}

class DownloadsModule : PlasmaModule {
    override val id: String = "plasma.downloads"
    override val displayName: String = "Downloads"
    override val version: String = "0.1.0"
}

class EngineBridgeModule : PlasmaModule {
    override val id: String = "plasma.engine"
    override val displayName: String = "Plasma Engine"
    override val version: String = "0.1.0"
}

/**
 * Placeholder modules that reserve the biological-architecture seams.
 * Real implementations will live in the bloodtype, DNA, RNA, and lung repos.
 */
class ReservedSeamModule(
    override val id: String,
    override val displayName: String,
) : PlasmaModule {
    override val version: String = "0.0.0-reserved"
}

fun registerBuiltinModules(registry: PlasmaModuleRegistry) {
    registry.register(BookmarksModule())
    registry.register(HistoryModule())
    registry.register(DownloadsModule())
    registry.register(EngineBridgeModule())
    registry.register(ReservedSeamModule(IntegrationSeams.BLOODTYPE, "bloodtype (reserved)"))
    registry.register(ReservedSeamModule(IntegrationSeams.DNA, "DNA (reserved)"))
    registry.register(ReservedSeamModule(IntegrationSeams.RNA, "RNA (reserved)"))
    registry.register(ReservedSeamModule(IntegrationSeams.LUNG, "lung (reserved)"))
}
