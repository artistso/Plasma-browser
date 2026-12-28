package com.plasmabrowser.app.hud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HudLayoutTest {
    @Test
    fun defaultsAreUnpinnedSoEverythingCanDrag() {
        val orbs = HudLayout.defaults(1280f, 800f)
        assertTrue(orbs.isNotEmpty())
        assertTrue(orbs.all { !it.pinned })
        assertTrue(orbs.any { it.id == HudOrbId.ADDRESS.key })
        assertTrue(orbs.any { it.id == HudOrbId.TIMELINE.key })
        assertTrue(orbs.any { it.id == HudOrbId.LAYERS.key })
    }

    @Test
    fun dragMovesUnpinnedOrbsAndLeavesPinnedOrbs() {
        val start = HudLayout.defaults(1280f, 800f)
        val moved = HudLayout.move(start, HudOrbId.BACK.key, 40f, -12f)
        val back = moved.first { it.id == HudOrbId.BACK.key }
        val original = start.first { it.id == HudOrbId.BACK.key }
        assertEquals(original.x + 40f, back.x, 0.01f)
        assertEquals(original.y - 12f, back.y, 0.01f)

        val pinned = HudLayout.togglePin(moved, HudOrbId.BACK.key)
        val blocked = HudLayout.move(pinned, HudOrbId.BACK.key, 90f, 90f)
        val locked = blocked.first { it.id == HudOrbId.BACK.key }
        assertEquals(back.x, locked.x, 0.01f)
        assertEquals(back.y, locked.y, 0.01f)
        assertTrue(locked.pinned)
    }

    @Test
    fun mergeSavedRestoresPinScaleAndPosition() {
        val defaults = HudLayout.defaults(1280f, 800f)
        val saved = listOf(
            HudOrbState(HudOrbId.TOOLS.key, x = 400f, y = 220f, scale = 1.6f, pinned = true),
        )
        val merged = HudLayout.mergeSaved(defaults, saved)
        val tools = merged.first { it.id == HudOrbId.TOOLS.key }
        assertEquals(400f, tools.x, 0.01f)
        assertEquals(220f, tools.y, 0.01f)
        assertEquals(1.6f, tools.scale, 0.01f)
        assertTrue(tools.pinned)
        assertFalse(merged.first { it.id == HudOrbId.BACK.key }.pinned)
    }

    @Test
    fun quadrantLabelsStayDistinctAndBottomIsScale() {
        HudOrbId.entries.forEach { id ->
            val actions = HudCatalog.actionsFor(id)
            assertEquals("Scale", actions.south)
            val labels = listOf(actions.south, actions.east, actions.west, actions.north)
            assertEquals(4, labels.toSet().size)
        }
        val tab = HudCatalog.tabActions(pinned = false)
        assertEquals("Scale", tab.south)
        assertEquals("Focus", tab.east)
        assertEquals("Pin", tab.west)
        assertEquals("Close", tab.north)
        assertEquals("Unpin", HudCatalog.tabActions(pinned = true).west)
    }

    @Test
    fun collapsedDockHidesSecondaryOrbsUnlessPinned() {
        val orbs = HudLayout.defaults(1280f, 800f)
        val studio = orbs.first { it.id == HudOrbId.STUDIO.key }
        val back = orbs.first { it.id == HudOrbId.BACK.key }
        assertTrue(HudLayout.isDockVisible(back, expanded = false))
        assertTrue(!HudLayout.isDockVisible(studio, expanded = false))
        assertTrue(HudLayout.isDockVisible(studio, expanded = true))
        val pinned = studio.copy(pinned = true)
        assertTrue(HudLayout.isDockVisible(pinned, expanded = false))
        val expanded = HudLayout.expandDock(orbs, 1280f, 800f)
        val moved = expanded.first { it.id == HudOrbId.STUDIO.key }
        assertTrue(moved.x != studio.x || moved.y != studio.y)
    }
}
