package com.plasmabrowser.app.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasMathTest {
    @Test
    fun panMovesCameraOppositeToFinger() {
        val camera = CameraState(x = 10f, y = 20f, scale = 2f).panBy(20f, 10f)
        assertEquals(0f, camera.x, 0.001f)
        assertEquals(15f, camera.y, 0.001f)
    }

    @Test
    fun zoomKeepsWorldPointUnderFinger() {
        val camera = CameraState(x = 0f, y = 0f, scale = 1f)
        val zoomed = camera.zoomAround(100f, 50f, 2f)
        assertEquals(100f, zoomed.worldToScreenX(camera.screenToWorldX(100f)), 0.01f)
        assertEquals(50f, zoomed.worldToScreenY(camera.screenToWorldY(50f)), 0.01f)
    }

    @Test
    fun nextFramePlacesNewTabToTheRight() {
        val first = CanvasMath.nextFrame(emptyList(), "a")
        val second = CanvasMath.nextFrame(listOf(first), "b")
        assertTrue(second.x > first.right)
        assertEquals(first.y, second.y, 0.001f)
    }

    @Test
    fun fitAllShowsEveryTab() {
        val frames = listOf(
            TabFrame("a", 0f, 0f, 1000f, 700f),
            TabFrame("b", 1200f, 0f, 1000f, 700f),
        )
        val camera = CanvasMath.fitAll(frames, 1600f, 1000f)
        assertTrue(camera.scale < 1f)
        val left = camera.worldToScreenX(0f)
        val right = camera.worldToScreenX(2200f)
        assertTrue(left >= 0f)
        assertTrue(right <= 1600f)
    }
}
