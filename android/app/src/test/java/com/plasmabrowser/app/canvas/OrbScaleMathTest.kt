package com.plasmabrowser.app.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbScaleMathTest {
    @Test
    fun radialDragScalesFromBottomQuadrantTravel() {
        val grown = OrbScaleMath.scaleFromRadialDrag(startScale = 1f, startRadius = 40f, currentRadius = 80f)
        assertEquals(2f, grown, 0.001f)
        val shrunk = OrbScaleMath.scaleFromRadialDrag(startScale = 1f, startRadius = 40f, currentRadius = 20f)
        assertEquals(0.62f, shrunk, 0.001f)
    }

    @Test
    fun invalidRadiusKeepsStartScale() {
        assertEquals(1.2f, OrbScaleMath.scaleFromRadialDrag(1.2f, 0f, 90f), 0.001f)
        assertEquals(2f, OrbScaleMath.scaleFromRadialDrag(Float.NaN, 40f, 80f), 0.001f)
    }

    @Test
    fun circularTabsStaySquareWhenScaled() {
        val (width, height) = OrbScaleMath.tabSizeFromScale(800.0, 800.0, 1.5f, circular = true)
        assertEquals(width, height, 0.001)
        assertTrue(width > 800.0)
    }

    @Test
    fun scaleAroundCenterKeepsCellCenter() {
        val frame = TabFrame("a", 100.0, 80.0, 400.0, 400.0)
        val scaled = OrbScaleMath.scaleAroundCenter(frame, 1.5f, circular = true)
        assertEquals(frame.centerX, scaled.centerX, 0.001)
        assertEquals(frame.centerY, scaled.centerY, 0.001)
        assertEquals(600.0, scaled.width, 0.001)
    }
}
