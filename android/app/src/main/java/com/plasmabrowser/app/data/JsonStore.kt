package com.plasmabrowser.app.data

import android.content.Context
import com.plasmabrowser.app.browser.Bookmark
import com.plasmabrowser.app.browser.CanvasLayerState
import com.plasmabrowser.app.browser.CustomPuck
import com.plasmabrowser.app.browser.DownloadItem
import com.plasmabrowser.app.browser.HistoryEntry
import com.plasmabrowser.app.browser.WorkspaceSnapshot
import com.plasmabrowser.app.hud.HudOrbState
import com.plasmabrowser.app.engine.EngineSettings
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject

class JsonStore(context: Context) {
    private val prefs = context.getSharedPreferences("plasma_browser", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun loadBookmarks(): List<Bookmark> = readArray(KEY_BOOKMARKS) { obj ->
        Bookmark(
            url = obj.optString("url"),
            title = obj.optString("title"),
            createdAt = obj.optLong("createdAt"),
        )
    }

    fun saveBookmarks(items: List<Bookmark>) {
        writeArray(KEY_BOOKMARKS, items) { item ->
            JSONObject()
                .put("url", item.url)
                .put("title", item.title)
                .put("createdAt", item.createdAt)
        }
    }

    fun loadHistory(): List<HistoryEntry> = readArray(KEY_HISTORY) { obj ->
        HistoryEntry(
            url = obj.optString("url"),
            title = obj.optString("title"),
            visitedAt = obj.optLong("visitedAt"),
        )
    }

    fun saveHistory(items: List<HistoryEntry>) {
        writeArray(KEY_HISTORY, items.take(500)) { item ->
            JSONObject()
                .put("url", item.url)
                .put("title", item.title)
                .put("visitedAt", item.visitedAt)
        }
    }

    fun loadDownloads(): List<DownloadItem> = readArray(KEY_DOWNLOADS) { obj ->
        DownloadItem(
            id = obj.optLong("id"),
            fileName = obj.optString("fileName"),
            url = obj.optString("url"),
            status = obj.optString("status"),
            createdAt = obj.optLong("createdAt"),
        )
    }

    fun saveDownloads(items: List<DownloadItem>) {
        writeArray(KEY_DOWNLOADS, items.take(200)) { item ->
            JSONObject()
                .put("id", item.id)
                .put("fileName", item.fileName)
                .put("url", item.url)
                .put("status", item.status)
                .put("createdAt", item.createdAt)
        }
    }

    fun loadEngineSettings(): EngineSettings {
        val raw = prefs.getString(KEY_ENGINE, null) ?: return EngineSettings()
        return try {
            val obj = JSONObject(raw)
            // Remove legacy plaintext bearer tokens; new tokens live only for this process.
            if (obj.has("token")) {
                obj.remove("token")
                prefs.edit().putString(KEY_ENGINE, obj.toString()).commit()
            }
            EngineSettings(
                host = obj.optString("host", "127.0.0.1"),
                port = obj.optInt("port", 9222),
                token = "",
                useHttps = obj.optBoolean("useHttps", false),
            )
        } catch (_: Exception) {
            EngineSettings()
        }
    }

    fun saveEngineSettings(settings: EngineSettings) {
        val obj = JSONObject()
            .put("host", settings.host)
            .put("port", settings.port)
            .put("useHttps", settings.useHttps)
        prefs.edit().putString(KEY_ENGINE, obj.toString()).apply()
    }

    fun loadWorkspace(): WorkspaceSnapshot {
        val raw = prefs.getString(KEY_WORKSPACE, null) ?: return WorkspaceSnapshot()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            WorkspaceSnapshot()
        }
    }

    fun saveWorkspace(snapshot: WorkspaceSnapshot) {
        prefs.edit().putString(KEY_WORKSPACE, json.encodeToString(snapshot)).apply()
    }

    fun loadCustomPucks(): List<CustomPuck> {
        val raw = prefs.getString(KEY_PUCKS, null) ?: return emptyList()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCustomPucks(pucks: List<CustomPuck>) {
        prefs.edit().putString(KEY_PUCKS, json.encodeToString(pucks)).apply()
    }

    fun loadThemeId(): String = prefs.getString(KEY_THEME, "chrono") ?: "chrono"

    fun saveThemeId(themeId: String) {
        prefs.edit().putString(KEY_THEME, themeId).apply()
    }

    fun loadNerdType(): Boolean = prefs.getBoolean(KEY_NERD_TYPE, true)

    fun saveNerdType(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NERD_TYPE, enabled).apply()
    }

    fun loadHud(): List<HudOrbState> {
        val raw = prefs.getString(KEY_HUD, null) ?: return emptyList()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHud(orbs: List<HudOrbState>) {
        prefs.edit().putString(KEY_HUD, json.encodeToString(orbs)).apply()
    }

    fun loadLayers(): List<CanvasLayerState> {
        val raw = prefs.getString(KEY_LAYERS, null) ?: return emptyList()
        return try {
            json.decodeFromString(raw)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveLayers(layers: List<CanvasLayerState>) {
        prefs.edit().putString(KEY_LAYERS, json.encodeToString(layers)).apply()
    }

    fun loadCircularRestyle(): Boolean = prefs.getBoolean(KEY_RESTYLE, false)

    fun saveCircularRestyle(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RESTYLE, enabled).apply()
    }

    fun loadCanvasRotation(): Float = prefs.getFloat(KEY_ROTATION, 0f)

    fun saveCanvasRotation(degrees: Float) {
        prefs.edit().putFloat(KEY_ROTATION, degrees).apply()
    }

    fun loadDefaultCircular(): Boolean = prefs.getBoolean(KEY_DEFAULT_CIRCULAR, true)

    fun saveDefaultCircular(circular: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_CIRCULAR, circular).apply()
    }

    fun loadDockExpanded(): Boolean = prefs.getBoolean(KEY_DOCK, false)

    fun saveDockExpanded(expanded: Boolean) {
        prefs.edit().putBoolean(KEY_DOCK, expanded).apply()
    }

    fun loadOnionSkin(): Boolean = prefs.getBoolean(KEY_ONION, true)

    fun saveOnionSkin(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ONION, enabled).apply()
    }

    fun loadBrushColor(): Long = prefs.getLong(KEY_BRUSH, 0xFF00A3E0)

    fun saveBrushColor(colorHex: Long) {
        prefs.edit().putLong(KEY_BRUSH, colorHex).apply()
    }

    private fun <T> readArray(key: String, map: (JSONObject) -> T): List<T> {
        val raw = prefs.getString(key, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    add(map(array.getJSONObject(i)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun <T> writeArray(key: String, items: List<T>, map: (T) -> JSONObject) {
        val array = JSONArray()
        items.forEach { array.put(map(it)) }
        prefs.edit().putString(key, array.toString()).apply()
    }

    companion object {
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_HISTORY = "history"
        private const val KEY_DOWNLOADS = "downloads"
        private const val KEY_ENGINE = "engine"
        private const val KEY_WORKSPACE = "workspace"
        private const val KEY_PUCKS = "custom_pucks"
        private const val KEY_THEME = "theme_id"
        private const val KEY_NERD_TYPE = "nerd_type"
        private const val KEY_BRUSH = "brush_color"
        private const val KEY_HUD = "hud_orbs"
        private const val KEY_LAYERS = "canvas_layers"
        private const val KEY_RESTYLE = "circular_restyle"
        private const val KEY_ONION = "onion_skin"
        private const val KEY_ROTATION = "canvas_rotation"
        private const val KEY_DEFAULT_CIRCULAR = "default_circular"
        private const val KEY_DOCK = "dock_expanded"
    }
}
