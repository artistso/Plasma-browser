package com.plasmabrowser.app.ui.liquid

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.plasmabrowser.app.browser.CellCategory
import com.plasmabrowser.app.browser.SynapseEdge
import com.plasmabrowser.app.canvas.CameraState
import com.plasmabrowser.app.canvas.TabFrame
import com.plasmabrowser.app.ui.theme.LocalPlasmaPalette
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
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(palette.cytoplasm)
        val mid = Offset(size.width * 0.5f, size.height * 0.5f)
        val r = min(size.width, size.height) * 0.72f
        if (r <= 0f) return@Canvas
        // A quiet optical field: broad plasma caustics, not a grid of colored dots.
        drawCircle(Brush.radialGradient(
            0f to palette.accent.copy(alpha = 0.105f),
            0.48f to palette.navy.copy(alpha = 0.38f),
            1f to Color.Transparent,
            center = Offset(size.width * 0.34f, size.height * 0.31f), radius = r,
        ), r, Offset(size.width * 0.34f, size.height * 0.31f))
        drawCircle(Brush.radialGradient(
            0f to palette.accentAlt.copy(alpha = 0.085f),
            0.55f to palette.navy.copy(alpha = 0.20f),
            1f to Color.Transparent,
            center = Offset(size.width * 0.74f, size.height * 0.72f), radius = r * 0.95f,
        ), r * 0.95f, Offset(size.width * 0.74f, size.height * 0.72f))
        val orbit = min(size.width, size.height) * 0.45f
        listOf(0.58f, 0.81f, 1.08f).forEachIndexed { i, factor ->
            val radius = orbit * factor
            drawCircle(palette.accent.copy(alpha = 0.035f + i * 0.012f),
                radius, mid, style = Stroke(width = (0.7f * density).coerceAtLeast(0.7f)))
        }
        val phase = camera.rotationDeg * 0.0174533f
        repeat(3) { i ->
            val y = size.height * (0.32f + i * 0.17f) + sin(phase + i).toFloat() * size.height * 0.035f
            val path = Path().apply {
                moveTo(-size.width * 0.08f, y)
                cubicTo(size.width * 0.30f, y - size.height * 0.18f,
                    size.width * 0.66f, y + size.height * 0.22f, size.width * 1.08f, y - size.height * 0.06f)
            }
            drawPath(path, Brush.linearGradient(listOf(Color.Transparent, palette.accent.copy(alpha = 0.055f), Color.Transparent)),
                style = Stroke(width = (0.85f * density).coerceAtLeast(0.7f), cap = StrokeCap.Round))
        }
    }
}

@Composable
fun PlasmaCellMembrane(
    category: CellCategory,
    isStreamingOrLoading: Boolean,
    selected: Boolean,
    pinned: Boolean = false,
    progress: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalPlasmaPalette.current
    Box(modifier = modifier.clip(CircleShape)) {
        Canvas(Modifier.matchParentSize()) {
            val radius = size.minDimension / 2f
            drawGlassBody(category.color, palette.navy, center, radius, selected)
        }
        content()
        Canvas(Modifier.matchParentSize()) {
            drawOpticalRim(category.color, center, size.minDimension / 2f,
                selected = selected, pinned = pinned,
                progress = if (isStreamingOrLoading) progress else null)
        }
    }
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
            drawPath(path, brush = gradient, alpha = 0.10f, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            drawPath(
                path = path,
                brush = gradient,
                alpha = 0.56f,
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}
