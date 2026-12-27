package com.plasmabrowser.app.modules

/**
 * Documented integration seams for the biological-architecture ecosystem.
 *
 * These ids are reserved. Future repositories register a [PlasmaModule] with the
 * matching id; the browser core never imports those repos directly.
 *
 * - [BLOODTYPE]: identity, session typing, and profile boundaries across tabs.
 * - [DNA]: durable page memory, bookmarks graph, and long-lived extract archives.
 * - [RNA]: transient page signals, live extract streams, and short-lived workers.
 * - [LUNG]: reserved for the upcoming lung repo. The product name is still open;
 *   keep this seam stable until that repository chooses its public name.
 */
object IntegrationSeams {
    const val BLOODTYPE = "bloodtype"
    const val DNA = "dna"
    const val RNA = "rna"
    const val LUNG = "lung"

    val reservedIds: Set<String> = setOf(BLOODTYPE, DNA, RNA, LUNG)

    fun isReserved(id: String): Boolean = id in reservedIds
}
