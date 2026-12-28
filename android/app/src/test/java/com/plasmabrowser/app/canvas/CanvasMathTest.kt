package com.plasmabrowser.app.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CanvasMathTest {
    @Test
    fun panMovesCameraOppositeToFinger() {
        val camera = CameraState(x = 10.0, y = 20.0, scale = 2f).panBy(20f, 10f)
        assertEquals(0.0, camera.x, 0.001)
        assertEquals(15.0, camera.y, 0.001)
    }

    @Test
    fun zoomKeepsWorldPointUnderFinger() {
        val camera = CameraState(x = 0.0, y = 0.0, scale = 1f)
        val zoomed = camera.zoomAround(100f, 50f, 2f)
        assertEquals(100f, zoomed.worldToScreenX(camera.screenToWorldX(100f)), 0.01f)
        assertEquals(50f, zoomed.worldToScreenY(camera.screenToWorldY(50f)), 0.01f)
    }

    @Test
    fun nextFramePacksRoundCellsInOffsetRows() {
        val first = CanvasMath.nextFrame(emptyList(), "a")
        val second = CanvasMath.nextFrame(listOf(first), "b")
        val third = CanvasMath.nextFrame(listOf(first, second), "c")
        assertTrue(second.x > first.right)
        assertEquals(first.y, second.y, 0.001)
        assertTrue(third.x > first.x)
        assertTrue(third.x < second.x)
        assertTrue(third.y > first.y)
        assertTrue(kotlin.math.hypot(third.centerX - first.centerX, third.centerY - first.centerY) > first.width)
    }

    @Test
    fun legacyRectangularCellMigratesToTrueCircleWithoutMovingCenter() {
        val old = TabFrame("legacy", 30.0, 90.0, 800.0, 600.0)
        val round = old.asRoundCell()
        assertEquals(round.width, round.height, 0.001)
        assertEquals(old.centerX, round.centerX, 0.001)
        assertEquals(old.centerY, round.centerY, 0.001)
        assertNull(CanvasMath.hitFrame(listOf(round), CameraState(), round.x.toFloat() + 2f, round.y.toFloat() + 2f))
        val scaled = round.scaledFromSouth(100.0, 100.0, true)
        assertEquals(scaled.width, scaled.height, 0.001)
        assertEquals(round.centerX, scaled.centerX, 0.001)
        assertEquals(round.centerY, scaled.centerY, 0.001)
    }

    @Test
    fun fitAllShowsEveryCell() {
        val frames = listOf(
            TabFrame("a", 0.0, 0.0, 1000.0, 700.0),
            TabFrame("b", 1200.0, 0.0, 1000.0, 700.0),
        )
        val camera = CanvasMath.fitAll(frames, 1600f, 1000f)
        assertTrue(camera.scale < 1f)
        val left = camera.worldToScreenX(0.0)
        val right = camera.worldToScreenX(2200.0)
        assertTrue(left >= 0f)
        assertTrue(right <= 1600f)
    }

    @Test
    fun resizeHonorsMinimumCellSize() {
        val frame = TabFrame("a", 0.0, 0.0, 800.0, 600.0).resizedBy(-800.0, -800.0)
        assertEquals(TabFrame.MIN_WIDTH, frame.width, 0.001)
        assertEquals(TabFrame.MIN_HEIGHT, frame.height, 0.001)
    }

    @Test
    fun hitTestingFindsCellsAndTitleRims() {
        val frames = listOf(TabFrame("a", 80.0, 80.0, 400.0, 400.0))
        val camera = CameraState()
        assertNotNull(CanvasMath.hitFrame(frames, camera, 280f, 280f))
        assertNotNull(CanvasMath.hitTitle(frames, camera, 280f, 90f))
        assertNotNull(CanvasMath.hitTitle(frames, camera, 280f, 470f))
        assertNull(CanvasMath.hitTitle(frames, camera, 280f, 280f))
        assertNull(CanvasMath.hitFrame(frames, camera, 85f, 85f))
        assertNull(CanvasMath.hitFrame(frames, camera, 10f, 10f))
    }

    @Test
    fun frustumCullsOffscreenCells() {
        val frame = TabFrame("a", 8000.0, 8000.0, 400.0, 400.0)
        val camera = CameraState()
        assertTrue(!frame.intersectsViewport(camera, 1280f, 800f))
        assertTrue(TabFrame("b", 80.0, 80.0).intersectsViewport(camera, 1280f, 800f))
    }

    @Test
    fun doubleCoordinatesStayStableFarFromOrigin() {
        val camera = CameraState(x = 100_000.0, y = 100_000.0, scale = 1f)
        assertEquals(40f, camera.worldToScreenX(100_040.0), 0.001f)
        assertEquals(100_040.0, camera.screenToWorldX(40f), 0.001)
    }

    @Test
    fun rotationRoundTripsScreenAndWorldPoints() {
        val camera = CameraState(scale = 1f, rotationDeg = 90f, pivotX = 200f, pivotY = 100f)
        val screen = camera.worldToScreen(40.0, 20.0)
        val world = camera.screenToWorld(screen.x.toFloat(), screen.y.toFloat())
        assertEquals(40.0, world.x, 0.05)
        assertEquals(20.0, world.y, 0.05)
        assertEquals(0f, camera.rotateBy(270f).rotationDeg, 0.01f)
    }
}
