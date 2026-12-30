package com.plasmabrowser.app.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class QuadrantMathTest {
    @Test
    fun twoPiWrapsNegativeAndOverflowAngles() {
        assertEquals(0.0, QuadrantMath.normalizeAngle(0.0), 0.0001)
        assertEquals(QuadrantMath.TWO_PI - 0.2, QuadrantMath.normalizeAngle(-0.2), 0.0001)
        assertEquals(0.3, QuadrantMath.normalizeAngle(QuadrantMath.TWO_PI + 0.3), 0.0001)
        assertEquals(0.0, QuadrantMath.normalizeAngle(Double.NaN), 0.0001)
    }

    @Test
    fun bottomQuadrantIsSouthAndOwnsScale() {
        assertEquals(RadialQuadrant.SOUTH, QuadrantMath.quadrantOf(0f, 40f))
        assertEquals(RadialQuadrant.SOUTH, QuadrantMath.quadrantForAngle(PI / 2.0))
        assertTrue(QuadrantMath.isBottomScale(RadialQuadrant.SOUTH))
        assertFalse(QuadrantMath.isBottomScale(RadialQuadrant.EAST))
        assertFalse(QuadrantMath.isBottomScale(RadialQuadrant.WEST))
        assertFalse(QuadrantMath.isBottomScale(RadialQuadrant.NORTH))
    }

    @Test
    fun otherQuadrantsAreDistinct() {
        assertEquals(RadialQuadrant.EAST, QuadrantMath.quadrantOf(40f, 0f))
        assertEquals(RadialQuadrant.WEST, QuadrantMath.quadrantOf(-40f, 0f))
        assertEquals(RadialQuadrant.NORTH, QuadrantMath.quadrantOf(0f, -40f))
        val mapped = listOf(
            QuadrantMath.quadrantOf(40f, 0f),
            QuadrantMath.quadrantOf(0f, 40f),
            QuadrantMath.quadrantOf(-40f, 0f),
            QuadrantMath.quadrantOf(0f, -40f),
        )
        assertEquals(4, mapped.toSet().size)
    }

    @Test
    fun rimHitIgnoresCenterAndKeepsQuadrant() {
        val center = QuadrantMath.hit(2f, 2f, orbRadius = 40f)
        assertFalse(center.onRim)
        val rim = QuadrantMath.hit(0f, 36f, orbRadius = 40f)
        assertTrue(rim.onRim)
        assertEquals(RadialQuadrant.SOUTH, rim.quadrant)
    }

    @Test
    fun sweepStartsCoverFullCircleWithoutOverlap() {
        val starts = RadialQuadrant.entries.map { QuadrantMath.sweepStartDegrees(it) }
        assertEquals(listOf(-45f, 45f, 135f, 225f), starts)
    }
}
