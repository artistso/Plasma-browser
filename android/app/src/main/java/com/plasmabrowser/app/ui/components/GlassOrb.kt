package com.plasmabrowser.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.plasmabrowser.app.canvas.OrbScaleMath
import com.plasmabrowser.app.canvas.QuadrantMath
import com.plasmabrowser.app.canvas.RadialQuadrant
import com.plasmabrowser.app.hud.HudOrbState
import com.plasmabrowser.app.hud.QuadrantActions
import com.plasmabrowser.app.ui.liquid.drawGlassBody
import com.plasmabrowser.app.ui.liquid.drawOpticalRim
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import com.plasmabrowser.app.ui.theme.ShareTechMonoFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GlassOrbFace(
    glyph: String,
    label: String,
    active: Boolean,
    pinned: Boolean,
    ring: Color,
    scale: Float,
    showQuadrants: Boolean,
    actions: QuadrantActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = LocalPlasmaPalette.current
    val diameter = (64f * OrbScaleMath.clampOrbScale(scale)).dp
    Box(modifier = modifier.size(diameter + if (compact) 4.dp else 36.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(diameter)) {
            val r = size.minDimension / 2f
            drawGlassBody(ring, palette.navy, center, r, active)
            drawOpticalRim(ring, center, r, active, pinned, showQuadrants = showQuadrants)

        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = glyph,
                color = if (active) Color.White else palette.ink,
                fontSize = (19f * scale).coerceIn(14f, 24f).sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (pinned) "Pinned" else label,
                color = palette.ink.copy(alpha = 0.92f),
                fontSize = (11f * scale).coerceIn(10f, 14f).sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        if (showQuadrants) {
            QuadrantLabels(actions = actions, radius = 46f * scale)
        }
    }
}

@Composable
private fun QuadrantLabels(actions: QuadrantActions, radius: Float) {
    val palette = LocalPlasmaPalette.current
    val density = LocalDensity.current.density
    listOf(
        RadialQuadrant.EAST to actions.east,
        RadialQuadrant.SOUTH to actions.south,
        RadialQuadrant.WEST to actions.west,
        RadialQuadrant.NORTH to actions.north,
    ).forEach { (quadrant, text) ->
        val angle = QuadrantMath.labelAnchorAngle(quadrant)
        Text(
            text = text,
            color = if (quadrant.isScale) palette.accentAlt else palette.ink,
            fontSize = 11.sp,
            fontFamily = ShareTechMonoFamily,
            modifier = Modifier.offset {
                IntOffset(
                    (cos(angle) * radius * density).roundToInt(),
                    (sin(angle) * radius * density).roundToInt(),
                )
            },
        )
    }
}

@Composable
fun FloatingGlassOrb(
    orb: HudOrbState,
    glyph: String,
    label: String,
    actions: QuadrantActions,
    active: Boolean,
    ring: Color,
    onPrimary: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onMoveEnd: () -> Unit,
    onScale: (Float) -> Unit,
    onScaleEnd: () -> Unit,
    onQuadrant: (RadialQuadrant) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!orb.visible) return
    val density = LocalDensity.current.density
    val orbState = rememberUpdatedState(orb)
    var showQuadrants by remember { mutableStateOf(false) }
    var liveScale by remember(orb.id, orb.scale) { mutableFloatStateOf(orb.scale) }
    Box(
        modifier = modifier
            .offset { IntOffset((orb.x * density).roundToInt(), (orb.y * density).roundToInt()) }
            .semantics {
                role = Role.Button
                contentDescription = "$label${if (orb.pinned) ", pinned" else ""}"
                onClick { onPrimary(); true }
                customActions = listOf(
                    CustomAccessibilityAction(actions.east) { onQuadrant(RadialQuadrant.EAST); true },
                    CustomAccessibilityAction(actions.west) { onQuadrant(RadialQuadrant.WEST); true },
                    CustomAccessibilityAction(actions.north) { onQuadrant(RadialQuadrant.NORTH); true },
                )
            }
            .pointerInput(orb.id, orb.pinned) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val start = down.position
                    val orbRadius = (64f * OrbScaleMath.clampOrbScale(orbState.value.scale) * density) / 2f
                    val hit = QuadrantMath.hit(start.x - center.x, start.y - center.y, orbRadius)
                    if (hit.radius > orbRadius + 10f * density) return@awaitEachGesture
                    val startRadius = hit.radius.coerceAtLeast(1f)
                    val startScale = orbState.value.scale
                    var travel = 0f
                    var mode = when {
                        hit.onRim && hit.quadrant.isScale -> "scale"
                        hit.onRim -> "quadrant"
                        else -> "drag"
                    }
                    showQuadrants = hit.onRim
                    var stillPressed: Boolean
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        val delta = change.position - change.previousPosition
                        travel += delta.getDistance()
                        if (change.pressed && travel > viewConfiguration.touchSlop) {
                            when (mode) {
                                "scale" -> {
                                    val currentRadius = QuadrantMath.hit(
                                        change.position.x - center.x,
                                        change.position.y - center.y,
                                        orbRadius,
                                    ).radius
                                    val next = OrbScaleMath.scaleFromRadialDrag(startScale, startRadius, currentRadius)
                                    liveScale = next
                                    onScale(next)
                                }
                                "drag" -> {
                                    if (!orbState.value.pinned) {
                                        onMove(delta.x / density, delta.y / density)
                                    }
                                }
                            }
                            if (change.positionChanged()) change.consume()
                        }
                        stillPressed = event.changes.any { it.pressed }
                    } while (stillPressed)
                    showQuadrants = false
                    if (travel <= viewConfiguration.touchSlop) {
                        if (hit.onRim && !hit.quadrant.isScale) onQuadrant(hit.quadrant) else onPrimary()
                    } else if (mode == "scale") {
                        onScaleEnd()
                    } else if (mode == "drag") {
                        onMoveEnd()
                    } else if (mode == "quadrant" && travel > viewConfiguration.touchSlop) {
                        onQuadrant(hit.quadrant)
                    }
                }
            },
    ) {
        GlassOrbFace(
            glyph = glyph,
            label = label,
            active = active,
            pinned = orb.pinned,
            ring = ring,
            scale = liveScale,
            showQuadrants = showQuadrants,
            actions = actions,
        )
    }
}
