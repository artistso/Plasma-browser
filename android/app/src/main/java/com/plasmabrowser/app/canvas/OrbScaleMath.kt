package com.plasmabrowser.app.canvas

import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object OrbScaleMath {
    const val MIN_ORB_SCALE = 0.62f
    const val MAX_ORB_SCALE = 2.4f
    const val MIN_TAB_SCALE = 0.45f
    const val MAX_TAB_SCALE = 2.6f

    fun radius(dx: Float, dy: Float): Float = hypot(dx.toDouble(), dy.toDouble()).toFloat()

    fun scaleFromRadialDrag(
        startScale: Float,
        startRadius: Float,
        currentRadius: Float,
        minScale: Float = MIN_ORB_SCALE,
        maxScale: Float = MAX_ORB_SCALE,
    ): Float {
        val safeStartScale = if (startScale.isFinite() && startScale > 0f) startScale else 1f
        val safeMin = min(minScale, maxScale)
        val safeMax = max(minScale, maxScale)
        if (!startRadius.isFinite() || startRadius < 1f) {
            return safeStartScale.coerceIn(safeMin, safeMax)
        }
        if (!currentRadius.isFinite() || currentRadius < 0f) {
            return safeStartScale.coerceIn(safeMin, safeMax)
        }
        val next = safeStartScale * (currentRadius / startRadius)
        return next.coerceIn(safeMin, safeMax)
    }

    fun tabSizeFromScale(
        baseWidth: Double,
        baseHeight: Double,
        scale: Float,
        circular: Boolean,
    ): Pair<Double, Double> {
        val safeScale = if (scale.isFinite() && scale > 0f) scale.toDouble() else 1.0
        val width = (baseWidth * safeScale).coerceIn(TabFrame.MIN_WIDTH, TabFrame.MAX_WIDTH)
        val height = if (circular) {
            width
        } else {
            (baseHeight * safeScale).coerceIn(TabFrame.MIN_HEIGHT, TabFrame.MAX_HEIGHT)
        }
        return width to height
    }

    fun scaleAroundCenter(frame: TabFrame, scale: Float, circular: Boolean): TabFrame {
        val (width, height) = tabSizeFromScale(frame.width, frame.height, scale, circular)
        val cx = frame.centerX
        val cy = frame.centerY
        return frame.copy(
            x = cx - width / 2.0,
            y = cy - height / 2.0,
            width = width,
            height = height,
        )
    }

    fun clampOrbScale(scale: Float): Float {
        val safe = if (scale.isFinite() && scale > 0f) scale else 1f
        return safe.coerceIn(MIN_ORB_SCALE, MAX_ORB_SCALE)
    }
}
