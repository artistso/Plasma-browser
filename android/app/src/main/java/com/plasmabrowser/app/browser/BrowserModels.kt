package com.plasmabrowser.app.browser

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

enum class CellCategory(val hex: Long, val label: String) {
    WEB(0xFF00F0FF, "Web Cell"),
    MEDIA_TTS(0xFFFF2A85, "Media / Read Aloud"),
    GOOGLE(0xFFFFB800, "Google Workspace"),
    ENGINE_DATA(0xFF00FF9D, "Plasma Engine"),
    CUSTOM_STUDIO(0xFF9D4EDD, "Studio / Custom");

    val color: Color get() = Color(hex)

    fun next(): CellCategory {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromUrl(url: String, speaking: Boolean = false): CellCategory {
            if (speaking) return MEDIA_TTS
            val host = url.lowercase()
            return when {
                host.contains("youtube.") || host.contains("youtu.be") ||
                    host.contains("spotify.") || host.contains("music.") ||
                    host.contains("soundcloud.") -> MEDIA_TTS
                host.contains("google.") || host.contains("gmail.") ||
                    host.contains("youtube.com") || host.contains("drive.google") ||
                    host.contains("docs.google") || host.contains("calendar.google") ||
                    host.contains("accounts.google") -> GOOGLE
                else -> WEB
            }
        }
    }
}

data class BrowserTab(
    val id: String,
    val title: String = "New Cell",
    val url: String = UrlResolver.HOME_URL,
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val desktopSite: Boolean = false,
    val category: CellCategory = CellCategory.WEB,
    val circular: Boolean = true,
    val speaking: Boolean = false,
    val pinned: Boolean = false,
    val navigationFailure: NavigationFailure? = null,
)

data class Bookmark(
    val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

data class DownloadItem(
    val id: Long,
    val fileName: String,
    val url: String,
    val status: String,
    val createdAt: Long = System.currentTimeMillis(),
)

enum class LibraryPane { Bookmarks, History, Downloads }

enum class SidePanel { None, Engine, Settings, Forge, Font, ReadAloud, Google, Studio, Theme }

enum class CanvasMode { Focus, Overview }

enum class StudioBrush { PressurePen, Marker, Highlighter, Neon, Eraser }

enum class FontFace(val css: String, val label: String) {
    SANS("system-ui, sans-serif", "Sans"),
    SERIF("Georgia, 'Times New Roman', serif", "Serif"),
    MONO("'JetBrains Mono', ui-monospace, monospace", "Mono"),
    HYPERLEGIBLE("Atkinson Hyperlegible, sans-serif", "Hyperlegible"),
}

@Serializable
data class SynapseEdge(
    val id: String,
    val fromId: String,
    val toId: String,
    val kind: String = "link",
)

@Serializable
data class StickyNode(
    val id: String,
    val x: Double,
    val y: Double,
    val text: String,
    val sourceUrl: String,
    val category: String = CellCategory.CUSTOM_STUDIO.name,
)

@Serializable
data class CustomPuck(
    val id: String,
    val name: String,
    val colorHex: Long,
    val glyph: String,
    val urls: List<String> = emptyList(),
    val javascript: String = "",
    val engineMacro: String = "",
)

@Serializable
data class WorldStroke(
    val id: String,
    val colorHex: Long,
    val width: Float,
    val points: List<WorldPoint>,
    val layer: Int = 0,
    val neon: Boolean = false,
)

@Serializable
data class WorldPoint(
    val x: Double,
    val y: Double,
    val pressure: Float = 1f,
)

@Serializable
data class WorkspaceSnapshot(
    val cells: List<WorkspaceCell> = emptyList(),
    val edges: List<SynapseEdge> = emptyList(),
    val stickies: List<StickyNode> = emptyList(),
    val strokes: List<WorldStroke> = emptyList(),
    val pucks: List<CustomPuck> = emptyList(),
    val hud: List<com.plasmabrowser.app.hud.HudOrbState> = emptyList(),
    val layers: List<CanvasLayerState> = emptyList(),
    val circularRestyle: Boolean = false,
    val onionSkin: Boolean = true,
)

@Serializable
data class WorkspaceCell(
    val id: String,
    val url: String,
    val title: String,
    val category: String,
    val x: Double,
    val y: Double,
    val width: Double,
    val height: Double,
    val circular: Boolean,
    val pinned: Boolean = false,
)
