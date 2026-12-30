package com.plasmabrowser.app.browser

import kotlinx.serialization.Serializable

enum class CanvasLayerId(val key: String, val label: String) {
    CYTOPLASM("cytoplasm", "Cytoplasm"),
    INK("ink", "Studio ink"),
    SYNAPSES("synapses", "Synapses"),
    WEB_TABS("web", "Web Cells"),
    ANNOTATION("annotation", "Annotation"),
    ONION("onion", "Onion skin"),
    HUD("hud", "HUD orbs"),
    ;

    companion object {
        fun fromKey(key: String): CanvasLayerId? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
data class CanvasLayerState(
    val id: String,
    val label: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val order: Int = 0,
)

object CanvasLayers {
    fun defaults(): List<CanvasLayerState> = CanvasLayerId.entries.mapIndexed { index, layer ->
        CanvasLayerState(
            id = layer.key,
            label = layer.label,
            visible = layer != CanvasLayerId.ONION,
            opacity = if (layer == CanvasLayerId.ONION) 0.38f else 1f,
            order = index,
        )
    }

    fun mergeSaved(saved: List<CanvasLayerState>): List<CanvasLayerState> {
        if (saved.isEmpty()) return defaults()
        val byId = saved.associateBy { it.id }
        return defaults().map { fallback ->
            val prior = byId[fallback.id] ?: return@map fallback
            fallback.copy(
                visible = prior.visible,
                opacity = prior.opacity.coerceIn(0.08f, 1f),
                order = prior.order,
            )
        }.sortedBy { it.order }
    }

    fun toggle(layers: List<CanvasLayerState>, id: String): List<CanvasLayerState> =
        layers.map { layer -> if (layer.id == id) layer.copy(visible = !layer.visible) else layer }

    fun setOpacity(layers: List<CanvasLayerState>, id: String, opacity: Float): List<CanvasLayerState> =
        layers.map { layer ->
            if (layer.id == id) layer.copy(opacity = opacity.coerceIn(0.08f, 1f)) else layer
        }

    fun move(layers: List<CanvasLayerState>, id: String, delta: Int): List<CanvasLayerState> {
        val ordered = layers.sortedBy { it.order }.toMutableList()
        val index = ordered.indexOfFirst { it.id == id }
        if (index < 0) return layers
        val target = (index + delta).coerceIn(0, ordered.lastIndex)
        if (target == index) return layers
        val item = ordered.removeAt(index)
        ordered.add(target, item)
        return ordered.mapIndexed { order, layer -> layer.copy(order = order) }
    }

    fun isVisible(layers: List<CanvasLayerState>, id: CanvasLayerId): Boolean =
        layers.firstOrNull { it.id == id.key }?.visible ?: true

    fun opacity(layers: List<CanvasLayerState>, id: CanvasLayerId): Float =
        layers.firstOrNull { it.id == id.key }?.opacity ?: 1f
}
