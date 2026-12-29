package com.plasmabrowser.app.hud

import com.plasmabrowser.app.canvas.OrbScaleMath
import kotlinx.serialization.Serializable

@Serializable
data class HudOrbState(
    val id: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val pinned: Boolean = false,
    val visible: Boolean = true,
)

enum class HudOrbId(val key: String, val label: String) {
    COUNT("count", "Cells"),
    BACK("back", "Back"),
    FORWARD("forward", "Forward"),
    RELOAD("reload", "Reload"),
    ADDRESS("address", "Address"),
    NEW_CELL("new", "New Cell"),
    STUDIO("studio", "Studio"),
    TOOLS("tools", "Tools"),
    RADAR("radar", "Radar"),
    FONT("font", "Font"),
    LAYERS("layers", "Layers"),
    TIMELINE("timeline", "Timeline"),
    RESTYLE("restyle", "Restyle"),
    DESKTOP("desktop", "Desktop"),
    STATUS("status", "Status"),
    PANEL("panel", "Panel"),
    LIBRARY("library", "Library"),
    DOCK("dock", "Dock"),
    ;

    companion object {
        fun fromKey(key: String): HudOrbId? = entries.firstOrNull { it.key == key }
    }
}

data class QuadrantActions(
    val south: String = "Scale",
    val east: String,
    val west: String,
    val north: String,
)

object HudCatalog {
    fun actionsFor(id: HudOrbId): QuadrantActions = when (id) {
        HudOrbId.COUNT -> QuadrantActions(east = "Pin", west = "Overview", north = "New Cell")
        HudOrbId.BACK -> QuadrantActions(east = "Pin", west = "Forward", north = "Reload")
        HudOrbId.FORWARD -> QuadrantActions(east = "Pin", west = "Back", north = "Stop")
        HudOrbId.RELOAD -> QuadrantActions(east = "Pin", west = "Desktop", north = "Home")
        HudOrbId.ADDRESS -> QuadrantActions(east = "Pin", west = "Bookmark", north = "Find")
        HudOrbId.NEW_CELL -> QuadrantActions(east = "Pin", west = "Paused", north = "Overview")
        HudOrbId.STUDIO -> QuadrantActions(east = "Pin", west = "Finger draw", north = "Annotate")
        HudOrbId.TOOLS -> QuadrantActions(east = "Pin", west = "Engine", north = "Settings")
        HudOrbId.RADAR -> QuadrantActions(east = "Pin", west = "Fit all", north = "Focus")
        HudOrbId.FONT -> QuadrantActions(east = "Pin", west = "Nerd type", north = "Theme")
        HudOrbId.LAYERS -> QuadrantActions(east = "Pin", west = "Onion", north = "Reorder")
        HudOrbId.TIMELINE -> QuadrantActions(east = "Pin", west = "Previous", north = "Next")
        HudOrbId.RESTYLE -> QuadrantActions(east = "Pin", west = "Revert", north = "Apply")
        HudOrbId.DESKTOP -> QuadrantActions(east = "Pin", west = "Mobile", north = "Reload")
        HudOrbId.STATUS -> QuadrantActions(east = "Pin", west = "Dismiss", north = "History")
        HudOrbId.PANEL -> QuadrantActions(east = "Pin", west = "Close", north = "Expand")
        HudOrbId.LIBRARY -> QuadrantActions(east = "Pin", west = "Close", north = "Clear")
        HudOrbId.DOCK -> QuadrantActions(east = "Pin", west = "Upright", north = "Expand")
    }

    fun tabActions(pinned: Boolean): QuadrantActions = QuadrantActions(
        south = "Scale",
        east = "Focus",
        west = if (pinned) "Unpin" else "Pin",
        north = "Close",
    )
}

object HudLayout {
    fun defaults(viewportWidth: Float, viewportHeight: Float): List<HudOrbState> {
        val w = viewportWidth.coerceAtLeast(320f)
        val h = viewportHeight.coerceAtLeast(320f)
        return listOf(
            HudOrbState(HudOrbId.COUNT.key, 28f, 28f),
            HudOrbState(HudOrbId.RADAR.key, 28f, 108f),
            HudOrbState(HudOrbId.LAYERS.key, 28f, 196f),
            HudOrbState(HudOrbId.BACK.key, 28f, h - 268f),
            HudOrbState(HudOrbId.FORWARD.key, 28f, h - 196f),
            HudOrbState(HudOrbId.RELOAD.key, 28f, h - 124f),
            HudOrbState(HudOrbId.ADDRESS.key, w * 0.28f, h - 96f, scale = 1.15f),
            HudOrbState(HudOrbId.NEW_CELL.key, w - 96f, h - 268f),
            HudOrbState(HudOrbId.STUDIO.key, w - 96f, h - 196f),
            HudOrbState(HudOrbId.TOOLS.key, w - 96f, h - 124f),
            HudOrbState(HudOrbId.FONT.key, w - 96f, 28f),
            HudOrbState(HudOrbId.TIMELINE.key, w - 96f, 108f),
            HudOrbState(HudOrbId.RESTYLE.key, w - 96f, 188f),
            HudOrbState(HudOrbId.DESKTOP.key, w - 176f, 28f),
            HudOrbState(HudOrbId.STATUS.key, w * 0.32f, h - 48f),
            HudOrbState(HudOrbId.PANEL.key, w * 0.5f - 180f, 72f, scale = 1.2f),
            HudOrbState(HudOrbId.LIBRARY.key, w * 0.5f - 180f, 120f, scale = 1.2f),
            HudOrbState(HudOrbId.DOCK.key, w * 0.5f - 36f, h - 108f, scale = 1.25f),
        )
    }

    val dockCore: Set<String> = setOf(
        HudOrbId.DOCK.key,
        HudOrbId.BACK.key,
        HudOrbId.ADDRESS.key,
        HudOrbId.NEW_CELL.key,
        HudOrbId.TOOLS.key,
    )

    fun isDockVisible(orb: HudOrbState, expanded: Boolean): Boolean {
        if (!orb.visible) return false
        if (orb.pinned) return true
        if (orb.id in dockCore) return true
        return expanded
    }

    fun expandDock(orbs: List<HudOrbState>, viewportWidth: Float, viewportHeight: Float): List<HudOrbState> {
        val dock = orbs.firstOrNull { it.id == HudOrbId.DOCK.key } ?: return orbs
        val extras = orbs.filter { it.id !in dockCore && !it.pinned }
        if (extras.isEmpty()) return orbs
        val outer = minOf(184f, (viewportWidth - 108f).coerceAtLeast(100f) / 2f,
            (viewportHeight - 108f).coerceAtLeast(100f) / 2f)
        val inner = outer * 0.49f
        val centerX = dock.x.coerceIn(outer, (viewportWidth - 108f - outer).coerceAtLeast(outer))
        val centerY = (dock.y - outer * 0.55f).coerceIn(outer, (viewportHeight - 108f - outer).coerceAtLeast(outer))
        val outerCount = (extras.size * 2 / 3).coerceAtLeast(1)
        return orbs.map { orb ->
            val index = extras.indexOfFirst { it.id == orb.id }
            if (index < 0) orb else {
                val onInner = index >= outerCount
                val count = if (onInner) (extras.size - outerCount).coerceAtLeast(1) else outerCount
                val slot = if (onInner) index - outerCount else index
                val radius = if (onInner) inner else outer
                val angle = Math.toRadians(-90.0 + slot * (360.0 / count) + if (onInner) 18.0 else 0.0)
                orb.copy(
                    x = (centerX + (kotlin.math.cos(angle) * radius).toFloat()).coerceIn(4f, (viewportWidth - 108f).coerceAtLeast(4f)),
                    y = (centerY + (kotlin.math.sin(angle) * radius).toFloat()).coerceIn(4f, (viewportHeight - 108f).coerceAtLeast(4f)),
                )
            }
        }
    }

    fun mergeSaved(defaults: List<HudOrbState>, saved: List<HudOrbState>): List<HudOrbState> {
        if (saved.isEmpty()) return defaults
        val savedById = saved.associateBy { it.id }
        val merged = defaults.map { fallback ->
            val prior = savedById[fallback.id] ?: return@map fallback
            fallback.copy(
                x = prior.x.takeIf { it.isFinite() } ?: fallback.x,
                y = prior.y.takeIf { it.isFinite() } ?: fallback.y,
                scale = OrbScaleMath.clampOrbScale(prior.scale),
                pinned = prior.pinned,
                visible = prior.visible,
            )
        }
        val extras = saved.filter { orb -> defaults.none { it.id == orb.id } }
        return merged + extras
    }

    fun move(orbs: List<HudOrbState>, id: String, dx: Float, dy: Float): List<HudOrbState> {
        if (!dx.isFinite() || !dy.isFinite()) return orbs
        return orbs.map { orb ->
            if (orb.id != id || orb.pinned) orb
            else orb.copy(x = orb.x + dx, y = orb.y + dy)
        }
    }

    fun place(orbs: List<HudOrbState>, id: String, x: Float, y: Float): List<HudOrbState> {
        if (!x.isFinite() || !y.isFinite()) return orbs
        return orbs.map { orb ->
            if (orb.id != id || orb.pinned) orb else orb.copy(x = x, y = y)
        }
    }

    fun togglePin(orbs: List<HudOrbState>, id: String): List<HudOrbState> =
        orbs.map { orb -> if (orb.id == id) orb.copy(pinned = !orb.pinned) else orb }

    fun setScale(orbs: List<HudOrbState>, id: String, scale: Float): List<HudOrbState> =
        orbs.map { orb ->
            if (orb.id == id) orb.copy(scale = OrbScaleMath.clampOrbScale(scale)) else orb
        }

    fun orb(orbs: List<HudOrbState>, id: HudOrbId): HudOrbState? =
        orbs.firstOrNull { it.id == id.key }

    fun isPinned(orbs: List<HudOrbState>, id: String): Boolean =
        orbs.firstOrNull { it.id == id }?.pinned == true
}
