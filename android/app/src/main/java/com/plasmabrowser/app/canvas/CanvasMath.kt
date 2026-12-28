package com.plasmabrowser.app.canvas

import kotlin.math.max
import kotlin.math.min

data class WorldVec2(
    val x: Double = 0.0,
    val y: Double = 0.0,
)

data class CameraState(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val scale: Float = 1f,
) {
    fun clamped(minScale: Float = MIN_SCALE, maxScale: Float = MAX_SCALE): CameraState =
        copy(scale = scale.coerceIn(minScale, maxScale))

    fun worldToScreenX(worldX: Double): Float = ((worldX - x) * scale).toFloat()
    fun worldToScreenY(worldY: Double): Float = ((worldY - y) * scale).toFloat()
    fun screenToWorldX(screenX: Float): Double = screenX / scale + x
    fun screenToWorldY(screenY: Float): Double = screenY / scale + y

    fun panBy(screenDx: Float, screenDy: Float): CameraState =
        copy(x = x - screenDx / scale, y = y - screenDy / scale)

    fun zoomAround(screenX: Float, screenY: Float, newScale: Float): CameraState {
        val clamped = newScale.coerceIn(MIN_SCALE, MAX_SCALE)
        val worldX = screenToWorldX(screenX)
        val worldY = screenToWorldY(screenY)
        return CameraState(
            x = worldX - screenX / clamped,
            y = worldY - screenY / clamped,
            scale = clamped,
        )
    }

    companion object {
        const val MIN_SCALE = 0.12f
        const val MAX_SCALE = 2.8f
        const val LOD_SCALE = 0.35f
    }
}

data class TabFrame(
    val tabId: String,
    val x: Double,
    val y: Double,
    val width: Double = DEFAULT_WIDTH,
    val height: Double = DEFAULT_HEIGHT,
) {
    val right: Double get() = x + width
    val bottom: Double get() = y + height
    val centerX: Double get() = x + width / 2.0
    val centerY: Double get() = y + height / 2.0

    fun movedBy(dx: Double, dy: Double): TabFrame = copy(x = x + dx, y = y + dy)

    fun resizedBy(dw: Double, dh: Double): TabFrame = copy(
        width = (width + dw).coerceIn(MIN_WIDTH, MAX_WIDTH),
        height = (height + dh).coerceIn(MIN_HEIGHT, MAX_HEIGHT),
    )

    fun scaledFromSouth(dw: Double, dh: Double, circular: Boolean): TabFrame {
        val delta = if (kotlin.math.abs(dw) + kotlin.math.abs(dh) == 0.0) 0.0 else (dw + dh) / 2.0
        val nextW = (width + delta).coerceIn(MIN_WIDTH, MAX_WIDTH)
        val nextH = if (circular) nextW else (height + delta).coerceIn(MIN_HEIGHT, MAX_HEIGHT)
        return copy(
            x = centerX - nextW / 2.0,
            y = centerY - nextH / 2.0,
            width = nextW,
            height = nextH,
        )
    }

    fun containsWorld(worldX: Double, worldY: Double): Boolean =
        worldX >= x && worldX <= right && worldY >= y && worldY <= bottom

    fun titleContainsWorld(worldX: Double, worldY: Double): Boolean =
        containsWorld(worldX, worldY) && worldY <= y + TITLE_BAR

    fun intersectsViewport(camera: CameraState, viewportWidth: Float, viewportHeight: Float, pad: Float = 80f): Boolean {
        val left = camera.worldToScreenX(x)
        val top = camera.worldToScreenY(y)
        val right = camera.worldToScreenX(right)
        val bottom = camera.worldToScreenY(bottom)
        return right >= -pad && left <= viewportWidth + pad && bottom >= -pad && top <= viewportHeight + pad
    }

    companion object {
        const val DEFAULT_WIDTH = 920.0
        const val DEFAULT_HEIGHT = 920.0
        const val MIN_WIDTH = 360.0
        const val MIN_HEIGHT = 360.0
        const val MAX_WIDTH = 2400.0
        const val MAX_HEIGHT = 2400.0
        const val GAP = 88.0
        const val TITLE_BAR = 56.0
        const val ORIGIN = 80.0
        const val COLUMNS = 2
    }
}

object CanvasMath {
    fun nextFrame(existing: List<TabFrame>, tabId: String, columns: Int = TabFrame.COLUMNS): TabFrame {
        if (existing.isEmpty()) {
            return TabFrame(tabId = tabId, x = TabFrame.ORIGIN, y = TabFrame.ORIGIN)
        }
        val index = existing.size
        val col = index % columns
        val row = index / columns
        return TabFrame(
            tabId = tabId,
            x = TabFrame.ORIGIN + col * (TabFrame.DEFAULT_WIDTH + TabFrame.GAP),
            y = TabFrame.ORIGIN + row * (TabFrame.DEFAULT_HEIGHT + TabFrame.GAP),
        )
    }

    fun orbitalFrame(parent: TabFrame, tabId: String): TabFrame {
        return TabFrame(
            tabId = tabId,
            x = parent.right + TabFrame.GAP,
            y = parent.y + 48.0,
        )
    }

    fun hitFrame(frames: List<TabFrame>, camera: CameraState, screenX: Float, screenY: Float): TabFrame? {
        val worldX = camera.screenToWorldX(screenX)
        val worldY = camera.screenToWorldY(screenY)
        return frames.lastOrNull { it.containsWorld(worldX, worldY) }
    }

    fun hitTitle(frames: List<TabFrame>, camera: CameraState, screenX: Float, screenY: Float): TabFrame? {
        val worldX = camera.screenToWorldX(screenX)
        val worldY = camera.screenToWorldY(screenY)
        return frames.lastOrNull { it.titleContainsWorld(worldX, worldY) }
    }

    fun fitAll(frames: List<TabFrame>, viewportWidth: Float, viewportHeight: Float, padding: Float = 96f): CameraState {
        if (frames.isEmpty() || viewportWidth <= 0f || viewportHeight <= 0f) {
            return CameraState()
        }
        val left = frames.minOf { it.x }
        val top = frames.minOf { it.y }
        val right = frames.maxOf { it.right }
        val bottom = frames.maxOf { it.bottom }
        val contentW = max(1.0, right - left)
        val contentH = max(1.0, bottom - top)
        val scale = min(
            (viewportWidth - padding * 2f) / contentW.toFloat(),
            (viewportHeight - padding * 2f) / contentH.toFloat(),
        ).coerceIn(CameraState.MIN_SCALE, 1f)
        val viewCenterX = viewportWidth / 2f
        val viewCenterY = viewportHeight / 2f
        val contentCenterX = (left + right) / 2.0
        val contentCenterY = (top + bottom) / 2.0
        return CameraState(
            x = contentCenterX - viewCenterX / scale,
            y = contentCenterY - viewCenterY / scale,
            scale = scale,
        )
    }

    fun focusFrame(frame: TabFrame, viewportWidth: Float, viewportHeight: Float, padding: Float = 28f): CameraState {
        val scale = min(
            (viewportWidth - padding * 2f) / frame.width.toFloat(),
            (viewportHeight - padding * 2f) / frame.height.toFloat(),
        ).coerceIn(CameraState.MIN_SCALE, CameraState.MAX_SCALE)
        val viewCenterX = viewportWidth / 2f
        val viewCenterY = viewportHeight / 2f
        return CameraState(
            x = frame.centerX - viewCenterX / scale,
            y = frame.centerY - viewCenterY / scale,
            scale = scale,
        )
    }

    fun teleport(worldX: Double, worldY: Double, viewportWidth: Float, viewportHeight: Float, scale: Float): CameraState {
        return CameraState(
            x = worldX - viewportWidth / 2f / scale,
            y = worldY - viewportHeight / 2f / scale,
            scale = scale,
        ).clamped()
    }
}
