package com.plasmabrowser.app.canvas

import kotlin.math.max
import kotlin.math.min

data class CameraState(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
) {
    fun clamped(minScale: Float = MIN_SCALE, maxScale: Float = MAX_SCALE): CameraState =
        copy(scale = scale.coerceIn(minScale, maxScale))

    fun worldToScreenX(worldX: Float): Float = (worldX - x) * scale
    fun worldToScreenY(worldY: Float): Float = (worldY - y) * scale
    fun screenToWorldX(screenX: Float): Float = screenX / scale + x
    fun screenToWorldY(screenY: Float): Float = screenY / scale + y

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
        const val MIN_SCALE = 0.16f
        const val MAX_SCALE = 2.6f
    }
}

data class TabFrame(
    val tabId: String,
    val x: Float,
    val y: Float,
    val width: Float = DEFAULT_WIDTH,
    val height: Float = DEFAULT_HEIGHT,
) {
    val right: Float get() = x + width
    val bottom: Float get() = y + height
    val centerX: Float get() = x + width / 2f
    val centerY: Float get() = y + height / 2f

    fun movedBy(dx: Float, dy: Float): TabFrame = copy(x = x + dx, y = y + dy)

    fun resizedBy(dw: Float, dh: Float): TabFrame = copy(
        width = (width + dw).coerceIn(MIN_WIDTH, MAX_WIDTH),
        height = (height + dh).coerceIn(MIN_HEIGHT, MAX_HEIGHT),
    )

    fun containsWorld(worldX: Float, worldY: Float): Boolean =
        worldX >= x && worldX <= right && worldY >= y && worldY <= bottom

    fun titleContainsWorld(worldX: Float, worldY: Float): Boolean =
        containsWorld(worldX, worldY) && worldY <= y + TITLE_BAR

    companion object {
        const val DEFAULT_WIDTH = 1080f
        const val DEFAULT_HEIGHT = 740f
        const val MIN_WIDTH = 420f
        const val MIN_HEIGHT = 320f
        const val MAX_WIDTH = 2400f
        const val MAX_HEIGHT = 1800f
        const val GAP = 72f
        const val TITLE_BAR = 48f
        const val ORIGIN = 80f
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
        val contentW = max(1f, right - left)
        val contentH = max(1f, bottom - top)
        val scale = min(
            (viewportWidth - padding * 2f) / contentW,
            (viewportHeight - padding * 2f) / contentH,
        ).coerceIn(CameraState.MIN_SCALE, 1f)
        val viewCenterX = viewportWidth / 2f
        val viewCenterY = viewportHeight / 2f
        val contentCenterX = (left + right) / 2f
        val contentCenterY = (top + bottom) / 2f
        return CameraState(
            x = contentCenterX - viewCenterX / scale,
            y = contentCenterY - viewCenterY / scale,
            scale = scale,
        )
    }

    fun focusFrame(frame: TabFrame, viewportWidth: Float, viewportHeight: Float, padding: Float = 28f): CameraState {
        val scale = min(
            (viewportWidth - padding * 2f) / frame.width,
            (viewportHeight - padding * 2f) / frame.height,
        ).coerceIn(CameraState.MIN_SCALE, CameraState.MAX_SCALE)
        val viewCenterX = viewportWidth / 2f
        val viewCenterY = viewportHeight / 2f
        return CameraState(
            x = frame.centerX - viewCenterX / scale,
            y = frame.centerY - viewCenterY / scale,
            scale = scale,
        )
    }
}
