package com.plasmabrowser.app.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.brush.StockBrushes
import androidx.ink.strokes.Stroke as InkStroke
import com.plasmabrowser.app.browser.StudioBrush
import com.plasmabrowser.app.browser.WorldPoint
import com.plasmabrowser.app.browser.WorldStroke
import com.plasmabrowser.app.canvas.CameraState
import java.util.UUID
import kotlin.math.hypot

object StudioBrushes {
    fun inkBrush(kind: StudioBrush, color: Color, size: Float): Brush {
        val family = when (kind) {
            StudioBrush.PressurePen, StudioBrush.Neon, StudioBrush.Eraser -> StockBrushes.pressurePen()
            StudioBrush.Marker -> StockBrushes.marker()
            StudioBrush.Highlighter -> StockBrushes.highlighter()
        }
        return Brush.createWithColorIntArgb(
            family = family,
            colorIntArgb = color.toArgb(),
            size = size,
            epsilon = 0.1f,
        )
    }
}

@Composable
fun StudioInkLayer(
    camera: CameraState,
    density: Float,
    strokes: List<WorldStroke>,
    studioActive: Boolean,
    fingerDraw: Boolean,
    brush: StudioBrush,
    brushColor: Color,
    brushSize: Float,
    onWorldStroke: (WorldStroke) -> Unit,
    onEraseAt: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cameraState = rememberUpdatedState(camera)
    val inkBrush = StudioBrushes.inkBrush(brush, brushColor, brushSize)
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            strokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                val path = Path()
                stroke.points.forEachIndexed { index, point ->
                    val x = camera.worldToScreenX(point.x) * density
                    val y = camera.worldToScreenY(point.y) * density
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                val glow = stroke.neon
                if (glow) {
                    drawPath(
                        path = path,
                        color = Color(stroke.colorHex).copy(alpha = 0.28f),
                        style = Stroke(
                            width = stroke.width * camera.scale * density * 2.4f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                drawPath(
                    path = path,
                    color = Color(stroke.colorHex),
                    style = Stroke(
                        width = stroke.width * camera.scale * density,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
        if (studioActive && brush == StudioBrush.Eraser) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(brush, fingerDraw) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val stylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                            if (!stylus && !fingerDraw) return@awaitEachGesture
                            fun erase(offset: Offset) {
                                val live = cameraState.value
                                onEraseAt(
                                    live.screenToWorldX(offset.x / density),
                                    live.screenToWorldY(offset.y / density),
                                )
                            }
                            erase(down.position)
                            down.consume()
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                event.changes.forEach { change ->
                                    if (change.pressed) {
                                        erase(change.position)
                                        change.consume()
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
            )
        } else if (studioActive) {
            InProgressStrokes(
                defaultBrush = inkBrush,
                nextBrush = { inkBrush },
                onStrokesFinished = { finished: List<InkStroke> ->
                    val live = cameraState.value
                    finished.forEach { inkStroke ->
                        val points = sampleStroke(inkStroke, live, density)
                        if (points.size >= 2) {
                            onWorldStroke(
                                WorldStroke(
                                    id = UUID.randomUUID().toString(),
                                    colorHex = brushColor.value.toLong(),
                                    width = brushSize,
                                    points = snapQuickShape(points),
                                    neon = brush == StudioBrush.Neon,
                                ),
                            )
                        }
                    }
                },
            )
        }
    }
}

private fun sampleStroke(stroke: InkStroke, camera: CameraState, density: Float): List<WorldPoint> {
    val batch = stroke.inputs
    if (batch.size == 0) return emptyList()
    return buildList {
        for (i in 0 until batch.size) {
            val input = batch[i]
            add(
                WorldPoint(
                    x = camera.screenToWorldX(input.x / density),
                    y = camera.screenToWorldY(input.y / density),
                    pressure = if (input.hasPressure) input.pressure else 1f,
                ),
            )
        }
    }
}

internal fun snapQuickShape(points: List<WorldPoint>): List<WorldPoint> {
    if (points.size < 8) return points
    val start = points.first()
    val end = points.last()
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = hypot(dx, dy)
    if (length < 24.0) return points
    val maxDeviation = points.maxOf { point ->
        val t = ((point.x - start.x) * dx + (point.y - start.y) * dy) / (length * length)
        val projX = start.x + t * dx
        val projY = start.y + t * dy
        hypot(point.x - projX, point.y - projY)
    }
    if (maxDeviation < length * 0.08) {
        return listOf(start, end)
    }
    val cx = points.map { it.x }.average()
    val cy = points.map { it.y }.average()
    val radii = points.map { hypot(it.x - cx, it.y - cy) }
    val mean = radii.average()
    val variance = radii.map { (it - mean) * (it - mean) }.average()
    if (mean > 18.0 && variance < mean * mean * 0.04) {
        return List(33) { index ->
            val angle = (index / 32.0) * Math.PI * 2.0
            WorldPoint(cx + kotlin.math.cos(angle) * mean, cy + kotlin.math.sin(angle) * mean)
        }
    }
    return points
}
