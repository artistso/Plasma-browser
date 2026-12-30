package com.plasmabrowser.app.canvas

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * 2π radial quadrants for control orbs and tab Cells.
 *
 * Screen space: 0 rad is east, angles increase clockwise because y grows downward.
 * Each quadrant spans π/2. The south (bottom) quadrant is always scale.
 */
enum class RadialQuadrant {
    EAST,
    SOUTH,
    WEST,
    NORTH,
    ;

    val isScale: Boolean get() = this == SOUTH
}

data class QuadrantHit(
    val quadrant: RadialQuadrant,
    val angleRad: Double,
    val radius: Float,
    val onRim: Boolean,
)

object QuadrantMath {
    const val TWO_PI: Double = 2.0 * PI
    const val QUARTER_PI: Double = PI / 4.0
    const val HALF_PI: Double = PI / 2.0

    fun normalizeAngle(radians: Double): Double {
        if (!radians.isFinite()) return 0.0
        var angle = radians % TWO_PI
        if (angle < 0.0) angle += TWO_PI
        return angle
    }

    fun angleOf(dx: Float, dy: Float): Double = normalizeAngle(atan2(dy.toDouble(), dx.toDouble()))

    fun quadrantForAngle(radians: Double): RadialQuadrant {
        val angle = normalizeAngle(radians)
        return when {
            angle >= QUARTER_PI && angle < 3.0 * QUARTER_PI -> RadialQuadrant.SOUTH
            angle >= 3.0 * QUARTER_PI && angle < 5.0 * QUARTER_PI -> RadialQuadrant.WEST
            angle >= 5.0 * QUARTER_PI && angle < 7.0 * QUARTER_PI -> RadialQuadrant.NORTH
            else -> RadialQuadrant.EAST
        }
    }

    fun quadrantOf(dx: Float, dy: Float): RadialQuadrant = quadrantForAngle(angleOf(dx, dy))

    fun hit(
        dx: Float,
        dy: Float,
        orbRadius: Float,
        rimInnerFraction: Float = 0.62f,
    ): QuadrantHit {
        val radius = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val safeRadius = if (orbRadius.isFinite() && orbRadius > 0f) orbRadius else 1f
        val inner = (safeRadius * rimInnerFraction.coerceIn(0.2f, 0.95f))
        return QuadrantHit(
            quadrant = quadrantOf(dx, dy),
            angleRad = angleOf(dx, dy),
            radius = radius,
            onRim = radius >= inner,
        )
    }

    fun isBottomScale(quadrant: RadialQuadrant): Boolean = quadrant.isScale

    fun labelAnchorAngle(quadrant: RadialQuadrant): Double = when (quadrant) {
        RadialQuadrant.EAST -> 0.0
        RadialQuadrant.SOUTH -> HALF_PI
        RadialQuadrant.WEST -> PI
        RadialQuadrant.NORTH -> 3.0 * HALF_PI
    }

    fun sweepStartDegrees(quadrant: RadialQuadrant): Float = when (quadrant) {
        RadialQuadrant.EAST -> -45f
        RadialQuadrant.SOUTH -> 45f
        RadialQuadrant.WEST -> 135f
        RadialQuadrant.NORTH -> 225f
    }
}
