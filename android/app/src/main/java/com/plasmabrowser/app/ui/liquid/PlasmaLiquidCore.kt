package com.plasmabrowser.app.ui.liquid

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.CellCategory
import com.plasmabrowser.app.browser.SynapseEdge
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val LIQUID_METABALL_AGSL = """
    uniform shader content;
    uniform float threshold;
    half4 main(float2 coord) {
        half4 c = content.eval(coord);
        float smoothAlpha = smoothstep(threshold - 0.08, threshold + 0.08, c.a);
        return half4(c.rgb * (smoothAlpha / max(c.a, 0.001)), smoothAlpha);
    }
"""

fun Modifier.liquidPuckCluster(
    blurRadiusPx: Float = 22f,
    alphaThreshold: Float = 0.48f,
): Modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    this.graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        val shader = RuntimeShader(LIQUID_METABALL_AGSL).apply {
            setFloatUniform("threshold", alphaThreshold)
        }
        val blur = RenderEffect.createBlurEffect(
            blurRadiusPx,
            blurRadiusPx,
            android.graphics.Shader.TileMode.DECAL,
        )
        val liquid = RenderEffect.createRuntimeShaderEffect(shader, "content")
        renderEffect = RenderEffect.createChainEffect(liquid, blur).asComposeRenderEffect()
    }
} else {
    this
}

@Composable
fun CytoplasmField(
    camera: CameraState,
    density: Float,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPlasmaPalette.current
    val infinite = rememberInfiniteTransition(label = "cytoplasm")
    val breathe by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cellBreathe",
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(28000, easing = LinearEasing)),
        label = "chronoSpin",
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(palette.cytoplasm)
        val fade = ((camera.scale - 0.18f) / 0.9f).coerceIn(0.12f, 1f) * breathe
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(size.width, size.height) * 0.48f
        palette.rings.forEachIndexed { index, color ->
            val radius = maxR * (0.28f + index * 0.11f)
            drawCircle(
                color = color.copy(alpha = 0.10f + 0.06f * breathe),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 10f + index * 1.4f),
            )
            val ticks = 48 + index * 6
            rotate(degrees = spin * if (index % 2 == 0) 1f else -0.6f, pivot = Offset(cx, cy)) {
                repeat(ticks) { tick ->
                    val angle = Math.toRadians((tick * 360.0) / ticks)
                    val inner = radius - 8f
                    val outer = radius + if (tick % 6 == 0) 16f else 7f
                    drawLine(
                        color = color.copy(alpha = 0.28f * fade),
                        start = Offset(cx + cos(angle).toFloat() * inner, cy + sin(angle).toFloat() * inner),
                        end = Offset(cx + cos(angle).toFloat() * outer, cy + sin(angle).toFloat() * outer),
                        strokeWidth = if (tick % 6 == 0) 2.4f else 1.1f,
                    )
                }
            }
        }
        val step = (72f * camera.scale * density).coerceAtLeast(18f)
        val originX = -(((camera.x * camera.scale * density) % step).toFloat())
        val originY = -(((camera.y * camera.scale * density) % step).toFloat())
        var row = 0
        var y = originY
        while (y < size.height + step) {
            var x = originX + if (row % 2 == 0) 0f else step / 2f
            var col = 0
            while (x < size.width + step) {
                val wobble = sin((camera.x + col) * 0.01 + (camera.y + row) * 0.013).toFloat()
                val tint = palette.rings[(row + col).mod(palette.rings.size)]
                drawCircle(
                    color = tint.copy(alpha = 0.12f * fade),
                    radius = (2.4f + wobble).coerceAtLeast(1.2f),
                    center = Offset(x, y),
                )
                x += step
                col++
            }
            y += step * 0.86f
            row++
        }
    }
}

@Composable
fun PlasmaCellMembrane(
    category: CellCategory,
    circular: Boolean,
    isStreamingOrLoading: Boolean,
    selected: Boolean,
    ringWidth: Dp = 3.5.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val cornerPercent by animateIntAsState(
        targetValue = if (circular) 50 else 18,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "cellMorph",
    )
    val infinite = rememberInfiniteTransition(label = "cellOutline")
    val duration = if (isStreamingOrLoading) 1400 else 3400
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing)),
        label = "ringAngle",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ringPulse",
    )
    val palette = LocalPlasmaPalette.current
    val shape = RoundedCornerShape(percent = cornerPercent)
    val baseColor = category.color
    Box(
        modifier = modifier
            .drawWithCache {
                val strokePx = ringWidth.toPx()
                val primarySweep = Brush.sweepGradient(
                    0.0f to baseColor.copy(alpha = 0.15f),
                    0.35f to baseColor,
                    0.5f to Color.White,
                    0.65f to baseColor,
                    1.0f to baseColor.copy(alpha = 0.15f),
                )
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        color = palette.accent.copy(alpha = (if (selected) 0.28f else 0.12f) * pulse),
                        style = Stroke(width = strokePx * 3.4f),
                    )
                    drawRoundRect(
                        color = baseColor.copy(alpha = (if (selected) 0.34f else 0.18f) * pulse),
                        style = Stroke(width = strokePx * 2.6f),
                    )
                    rotate(degrees = angle) {
                        drawRoundRect(
                            brush = primarySweep,
                            style = Stroke(width = strokePx),
                        )
                    }
                    rotate(degrees = -angle * 0.7f) {
                        drawRoundRect(
                            color = baseColor.copy(alpha = 0.45f),
                            style = Stroke(width = strokePx * 0.55f),
                        )
                    }
                }
            }
            .clip(shape),
        content = content,
    )
}

@Composable
fun AnimatedNodeConnectorsOverlay(
    frames: List<TabFrame>,
    edges: List<SynapseEdge>,
    categories: Map<String, CellCategory>,
    camera: CameraState,
    density: Float,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val palette = LocalPlasmaPalette.current
    val infinite = rememberInfiniteTransition(label = "synapseLoop")
    val phase by infinite.animateFloat(
        initialValue = 96f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "pulsePhase",
    )
    Canvas(modifier = modifier) {
        val frameMap = frames.associateBy { it.tabId }
        edges.forEach { edge ->
            val from = frameMap[edge.fromId] ?: return@forEach
            val to = frameMap[edge.toId] ?: return@forEach
            val fromScreen = camera.worldToScreen(from.centerX, from.centerY)
            val toScreen = camera.worldToScreen(to.centerX, to.centerY)
            val start = Offset(
                fromScreen.x.toFloat() * density,
                fromScreen.y.toFloat() * density,
            )
            val end = Offset(
                toScreen.x.toFloat() * density,
                toScreen.y.toFloat() * density,
            )
            val dx = kotlin.math.abs(end.x - start.x) * 0.5f + 60f
            val path = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(start.x + dx, start.y, end.x - dx, end.y, end.x, end.y)
            }
            val source = categories[edge.fromId]?.color ?: palette.accent
            val target = categories[edge.toId]?.color ?: palette.accentAlt
            val gradient = Brush.linearGradient(listOf(source, target), start, end)
            drawPath(path, brush = gradient, alpha = 0.32f, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(
                path = path,
                brush = gradient,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 26f), phase),
                ),
            )
        }
    }
}
