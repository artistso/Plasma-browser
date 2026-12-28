package com.plasmabrowser.app.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasLayersTest {
    @Test
    fun defaultsIncludeWebHudAnnotationAndOnionSeams() {
        val layers = CanvasLayers.defaults()
        assertTrue(layers.any { it.id == CanvasLayerId.WEB_TABS.key })
        assertTrue(layers.any { it.id == CanvasLayerId.HUD.key })
        assertTrue(layers.any { it.id == CanvasLayerId.ANNOTATION.key })
        assertTrue(layers.any { it.id == CanvasLayerId.ONION.key })
        assertFalse(CanvasLayers.isVisible(layers, CanvasLayerId.ONION))
        assertTrue(CanvasLayers.isVisible(layers, CanvasLayerId.WEB_TABS))
    }

    @Test
    fun toggleAndReorderPersistLayerIntent() {
        val hidden = CanvasLayers.toggle(CanvasLayers.defaults(), CanvasLayerId.ANNOTATION.key)
        assertFalse(CanvasLayers.isVisible(hidden, CanvasLayerId.ANNOTATION))
        val moved = CanvasLayers.move(hidden, CanvasLayerId.HUD.key, -2)
        val hud = moved.first { it.id == CanvasLayerId.HUD.key }
        val original = hidden.first { it.id == CanvasLayerId.HUD.key }
        assertTrue(hud.order < original.order)
        val restored = CanvasLayers.mergeSaved(moved)
        assertFalse(CanvasLayers.isVisible(restored, CanvasLayerId.ANNOTATION))
        assertEquals(hud.order, restored.first { it.id == CanvasLayerId.HUD.key }.order)
    }
}
