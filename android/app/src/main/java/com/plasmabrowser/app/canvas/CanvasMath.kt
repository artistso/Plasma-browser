package com.plasmabrowser.app.canvas

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class WorldVec2(
    val x: Double = 0.0,
    val y: Double = 0.0,
)

data class CameraState(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
) {
    fun clamped(minScale: Float = MIN_SCALE, maxScale: Float = MAX_SCALE): CameraState =
        copy(
            scale = scale.coerceIn(minScale, maxScale),
            rotationDeg = CanvasMath.normalizeDegrees(rotationDeg),
        )

    fun withPivot(viewportWidth: Float, viewportHeight: Float): CameraState =
        copy(pivotX = viewportWidth / 2f, pivotY = viewportHeight / 2f)

    fun worldToScreenX(worldX: Double, worldY: Double = 0.0): Float = worldToScreen(worldX, worldY).x.toFloat()
    fun worldToScreenY(worldY: Double, worldX: Double = 0.0): Float = worldToScreen(worldX, worldY).y.toFloat()

    fun worldToScreen(worldX: Double, worldY: Double): WorldVec2 {
        val rawX = ((worldX - x) * scale).toFloat()
        val rawY = ((worldY - y) * scale).toFloat()
        if (rotationDeg == 0f) return WorldVec2(rawX.toDouble(), rawY.toDouble())
        val rotated = CanvasMath.rotatePoint(rawX, rawY, pivotX, pivotY, rotationDeg)
        return WorldVec2(rotated.first.toDouble(), rotated.second.toDouble())
    }

    fun screenToWorldX(screenX: Float, screenY: Float = 0f): Double = screenToWorld(screenX, screenY).x
    fun screenToWorldY(screenY: Float, screenX: Float = 0f): Double = screenToWorld(screenX, screenY).y

    fun screenToWorld(screenX: Float, screenY: Float): WorldVec2 {
        val local = if (rotationDeg == 0f) {
            screenX to screenY
        } else {
            CanvasMath.rotatePoint(screenX, screenY, pivotX, pivotY, -rotationDeg)
        }
        return WorldVec2(local.first / scale + x, local.second / scale + y)
    }

    fun panBy(screenDx: Float, screenDy: Float): CameraState {
        val local = if (rotationDeg == 0f) {
            screenDx to screenDy
        } else {
            CanvasMath.rotateDelta(screenDx, screenDy, -rotationDeg)
        }
        return copy(x = x - local.first / scale, y = y - local.second / scale)
    }

    fun zoomAround(screenX: Float, screenY: Float, newScale: Float): CameraState {
        val clamped = newScale.coerceIn(MIN_SCALE, MAX_SCALE)
        val world = screenToWorld(screenX, screenY)
        val next = copy(scale = clamped)
        val after = next.worldToScreen(world.x, world.y)
        val dx = screenX - after.x.toFloat()
        val dy = screenY - after.y.toFloat()
        return next.panBy(dx, dy)
    }

    fun rotateBy(deltaDeg: Float): CameraState =
        copy(rotationDeg = CanvasMath.normalizeDegrees(rotationDeg + deltaDeg))

    fun resetRotation(): CameraState = copy(rotationDeg = 0f)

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

    /** Preserve the centre of legacy rectangular Cells while migrating to a true circle. */
    fun asRoundCell(): TabFrame {
        val diameter = min(width.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_WIDTH,
            height.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_HEIGHT).coerceIn(MIN_WIDTH, MAX_WIDTH)
        val cx = centerX.takeIf { it.isFinite() } ?: ORIGIN + diameter / 2.0
        val cy = centerY.takeIf { it.isFinite() } ?: ORIGIN + diameter / 2.0
        return copy(x = cx - diameter / 2.0, y = cy - diameter / 2.0, width = diameter, height = diameter)
    }

    fun containsWorld(worldX: Double, worldY: Double): Boolean {
        val dx = worldX - centerX
        val dy = worldY - centerY
        val r = min(width, height) / 2.0
        return dx * dx + dy * dy <= r * r
    }

    fun titleContainsWorld(worldX: Double, worldY: Double): Boolean {
        val r = min(width, height) / 2.0
        val d = kotlin.math.hypot(worldX - centerX, worldY - centerY)
        return d in (r * RIM_INNER_FRACTION)..r
    }

    fun intersectsViewport(camera: CameraState, viewportWidth: Float, viewportHeight: Float, pad: Float = 80f): Boolean {
        val corners = listOf(
            camera.worldToScreen(x, y),
            camera.worldToScreen(right, y),
            camera.worldToScreen(x, bottom),
            camera.worldToScreen(right, bottom),
        )
        val left = corners.minOf { it.x }.toFloat()
        val top = corners.minOf { it.y }.toFloat()
        val right = corners.maxOf { it.x }.toFloat()
        val bottom = corners.maxOf { it.y }.toFloat()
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
        const val TITLE_BAR = 56.0 // legacy serialization/layout compatibility
        const val RIM_INNER_FRACTION = 0.74
        const val ORIGIN = 80.0
        const val COLUMNS = 2
    }
}

object CanvasMath {
    fun nextFrame(existing: List<TabFrame>, tabId: String, columns: Int = TabFrame.COLUMNS): TabFrame {
        if (existing.isEmpty()) {
            return TabFrame(tabId = tabId, x = TabFrame.ORIGIN, y = TabFrame.ORIGIN)
        }
        // An offset packing rather than a square tiled grid. Avoid overlap even after a Cell is removed.
        val stride = TabFrame.DEFAULT_WIDTH + TabFrame.GAP
        val safeColumns = columns.coerceAtLeast(1)
        for (index in 0..(existing.size + 256)) {
            val row = index / safeColumns
            val col = index % safeColumns
            val candidate = TabFrame(tabId, TabFrame.ORIGIN + col * stride + if (row % 2 == 1) stride * 0.5 else 0.0,
                TabFrame.ORIGIN + row * stride * 0.88)
            if (existing.none { other ->
                kotlin.math.hypot(other.centerX - candidate.centerX, other.centerY - candidate.centerY) <
                    (min(other.width, other.height) + candidate.width) / 2 + TabFrame.GAP * 0.5
            }) return candidate
        }
        return TabFrame(tabId, existing.maxOf { it.right } + stride, TabFrame.ORIGIN)
    }

    fun orbitalFrame(parent: TabFrame, tabId: String): TabFrame {
        return TabFrame(
            tabId = tabId,
            x = parent.right + TabFrame.GAP,
            y = parent.y + 48.0,
        )
    }

    fun hitFrame(frames: List<TabFrame>, camera: CameraState, screenX: Float, screenY: Float): TabFrame? {
        val world = camera.screenToWorld(screenX, screenY)
        return frames.lastOrNull { it.containsWorld(world.x, world.y) }
    }

    fun hitTitle(frames: List<TabFrame>, camera: CameraState, screenX: Float, screenY: Float): TabFrame? {
        val world = camera.screenToWorld(screenX, screenY)
        return frames.lastOrNull { it.titleContainsWorld(world.x, world.y) }
    }

    fun normalizeDegrees(degrees: Float): Float {
        if (!degrees.isFinite()) return 0f
        var value = degrees % 360f
        if (value > 180f) value -= 360f
        if (value <= -180f) value += 360f
        return value
    }

    fun rotatePoint(x: Float, y: Float, pivotX: Float, pivotY: Float, degrees: Float): Pair<Float, Float> {
        val rad = Math.toRadians(degrees.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val dx = x - pivotX
        val dy = y - pivotY
        return (pivotX + dx * cosA - dy * sinA) to (pivotY + dx * sinA + dy * cosA)
    }

    fun rotateDelta(dx: Float, dy: Float, degrees: Float): Pair<Float, Float> {
        val rad = Math.toRadians(degrees.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        return (dx * cosA - dy * sinA) to (dx * sinA + dy * cosA)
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
            pivotX = viewCenterX,
            pivotY = viewCenterY,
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
            pivotX = viewCenterX,
            pivotY = viewCenterY,
        )
    }

    fun teleport(worldX: Double, worldY: Double, viewportWidth: Float, viewportHeight: Float, scale: Float): CameraState {
        return CameraState(
            x = worldX - viewportWidth / 2f / scale,
            y = worldY - viewportHeight / 2f / scale,
            scale = scale,
            pivotX = viewportWidth / 2f,
            pivotY = viewportHeight / 2f,
        ).clamped()
    }
}
