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
import androidx.ink.brush.InputToolType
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
    val stylusFilter = if (studioActive && !fingerDraw && brush != StudioBrush.Eraser) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { change ->
                        if (change.type != PointerType.Stylus && change.type != PointerType.Eraser) change.consume()
                    }
                }
            }
        }
    } else Modifier
    Box(modifier = modifier.fillMaxSize().then(stylusFilter)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            strokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                val color = StrokeStyle.color(stroke.colorHex)
                val baseWidth = stroke.width * camera.scale * density
                if (stroke.points.any { StrokeStyle.pressureFactor(it.pressure) < 0.99f }) {
                    stroke.points.zipWithNext().forEach { (a, b) ->
                        val start = camera.worldToScreen(a.x, a.y)
                        val end = camera.worldToScreen(b.x, b.y)
                        val startOffset = Offset(start.x.toFloat() * density, start.y.toFloat() * density)
                        val endOffset = Offset(end.x.toFloat() * density, end.y.toFloat() * density)
                        val width = baseWidth * (StrokeStyle.pressureFactor(a.pressure) + StrokeStyle.pressureFactor(b.pressure)) / 2f
                        if (stroke.neon) drawLine(color.copy(alpha = 0.28f), startOffset, endOffset, width * 2.4f, StrokeCap.Round)
                        drawLine(color, startOffset, endOffset, width, StrokeCap.Round)
                    }
                } else {
                    val path = Path()
                    stroke.points.forEachIndexed { index, point ->
                        val screen = camera.worldToScreen(point.x, point.y)
                        val x = screen.x.toFloat() * density
                        val y = screen.y.toFloat() * density
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    if (stroke.neon) drawPath(path, color.copy(alpha = 0.28f), style = Stroke(baseWidth * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color, style = Stroke(baseWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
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
                                val world = live.screenToWorld(offset.x / density, offset.y / density)
                                onEraseAt(world.x, world.y)
                            }
                            erase(down.position)
                            down.consume()
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                event.changes.forEach { change ->
                                    if (change.pressed && (fingerDraw || change.type == PointerType.Stylus || change.type == PointerType.Eraser)) {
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
                        if (!fingerDraw && inkStroke.inputs.getToolType() != InputToolType.STYLUS) return@forEach
                        val points = sampleStroke(inkStroke, live, density)
                        if (points.size >= 2) {
                            onWorldStroke(
                                WorldStroke(
                                    id = UUID.randomUUID().toString(),
                                    colorHex = StrokeStyle.pack(brushColor),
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
            val world = camera.screenToWorld(input.x / density, input.y / density)
            add(
                WorldPoint(
                    x = world.x,
                    y = world.y,
                    pressure = if (input.hasPressure) input.pressure else 1f,
                ),
            )
        }
    }
}

internal fun snapQuickShape(points: List<WorldPoint>): List<WorldPoint> {
    if (points.size < 8) return points
    // Shape snapping must not erase the pressure profile of a pen stroke.
    if (points.maxOf { it.pressure } - points.minOf { it.pressure } > 0.1f) return points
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
