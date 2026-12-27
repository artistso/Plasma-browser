package com.plasmabrowser.app.studio

import com.plasmabrowser.app.browser.WorldPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickShapeTest {
    @Test
    fun nearlyStraightStrokeSnapsToALine() {
        val points = (0..20).map { index ->
            WorldPoint(x = index.toDouble() * 4.0, y = if (index % 2 == 0) 0.2 else -0.2)
        }
        val snapped = snapQuickShape(points)
        assertEquals(2, snapped.size)
        assertEquals(points.first().x, snapped.first().x, 0.001)
        assertEquals(points.last().x, snapped.last().x, 0.001)
    }

    @Test
    fun circularStrokeSnapsToARing() {
        val points = List(40) { index ->
            val angle = index / 40.0 * Math.PI * 2.0
            WorldPoint(x = 40.0 + kotlin.math.cos(angle) * 30.0, y = 10.0 + kotlin.math.sin(angle) * 30.0)
        }
        val snapped = snapQuickShape(points)
        assertTrue(snapped.size > 8)
    }
}
