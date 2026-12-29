package com.plasmabrowser.app.ui.liquid

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

/** Shared optical material: restrained dark transmission, Fresnel edge and chromatic glints.
 * No rectangular path, animated rainbow outline, opaque white hotspot, or constantly animated shaders.
 */
fun DrawScope.drawGlassBody(tint: Color, base: Color, center: Offset, radius: Float, active: Boolean) {
    if (radius <= 2f) return
    drawCircle(
        Brush.radialGradient(
            0f to base.copy(alpha = 0.95f),
            0.66f to base.copy(alpha = 0.90f),
            0.88f to tint.copy(alpha = if (active) 0.25f else 0.13f),
            1f to base.copy(alpha = 0.85f),
            center = Offset(center.x + radius * 0.16f, center.y + radius * 0.22f),
            radius = radius * 1.18f,
        ), radius, center,
    )
    drawCircle(
        Brush.radialGradient(
            0f to tint.copy(alpha = if (active) 0.34f else 0.10f),
            0.48f to tint.copy(alpha = if (active) 0.12f else 0.045f),
            1f to Color.Transparent,
            center = Offset(center.x - radius * 0.18f, center.y - radius * 0.12f),
            radius = radius * 0.72f,
        ), radius, center,
    )
    if (active) {
        val mask = Path().apply { addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)) }
        val surfaceY = center.y + radius * 0.20f
        val wave = Path().apply {
            moveTo(center.x - radius, surfaceY)
            cubicTo(center.x - radius * 0.40f, surfaceY - radius * 0.22f,
                center.x + radius * 0.38f, surfaceY + radius * 0.15f, center.x + radius, surfaceY - radius * 0.14f)
            lineTo(center.x + radius, center.y + radius)
            lineTo(center.x - radius, center.y + radius)
            close()
        }
        clipPath(mask) {
            drawPath(wave, Brush.verticalGradient(
                colors = listOf(tint.copy(alpha = 0.14f), tint.copy(alpha = 0.03f)),
                startY = surfaceY - radius * 0.16f, endY = center.y + radius))
        }
    }
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.15f),
            0.36f to Color.White.copy(alpha = 0.05f),
            1f to Color.Transparent,
            center = Offset(center.x - radius * 0.40f, center.y - radius * 0.40f),
            radius = radius * 0.64f,
        ), radius, center,
    )
}

fun DrawScope.drawOpticalRim(
    tint: Color,
    center: Offset,
    radius: Float,
    selected: Boolean,
    pinned: Boolean = false,
    progress: Int? = null,
    showQuadrants: Boolean = false,
) {
    if (radius <= 7f) return
    val strength = if (selected || pinned) 1f else 0.62f
    val edge = (radius * 0.017f).coerceIn(1.1f, 3.1f)
    // Radial thickness remains sub-pixel/low-DP at overview scale; never rotate a box.
    drawCircle(
        Brush.radialGradient(
            0f to Color.Transparent, 0.85f to Color.Transparent,
            0.95f to tint.copy(alpha = 0.16f * strength),
            1f to tint.copy(alpha = 0.09f * strength),
            center = center, radius = radius,
        ), radius, center,
    )
    drawCircle(
        Brush.sweepGradient(
            0f to tint.copy(alpha = 0.72f * strength),
            0.10f to Color(0xFF86D5EC).copy(alpha = 0.76f * strength),
            0.23f to Color(0xFFF2C397).copy(alpha = 0.48f * strength),
            0.36f to tint.copy(alpha = 0.24f * strength),
            0.56f to tint.copy(alpha = 0.34f * strength),
            0.68f to Color(0xFF99CDEA).copy(alpha = 0.80f * strength),
            0.74f to Color.White.copy(alpha = 0.92f * strength),
            0.79f to Color(0xFFE8B38C).copy(alpha = 0.72f * strength),
            0.92f to tint.copy(alpha = 0.45f * strength),
            1f to tint.copy(alpha = 0.72f * strength),
            center = center,
        ),
        radius = radius - edge * 1.5f, center = center,
        style = Stroke(edge * 1.9f),
    )
    drawCircle(Color.White.copy(alpha = 0.11f * strength), radius = radius - edge * 4.1f,
        center = center, style = Stroke(edge * 0.7f))
    // Reflection is an elongated rim glint, not a flat sticker or point highlight.
    val glintRadius = radius - edge * 1.8f
    val glintTop = Offset(center.x - glintRadius, center.y - glintRadius)
    val glintSize = Size(glintRadius * 2f, glintRadius * 2f)
    drawArc(Color.White.copy(alpha = 0.64f * strength), 220f, 52f, false,
        topLeft = glintTop, size = glintSize, style = Stroke(edge * 1.1f, cap = StrokeCap.Round))
    drawArc(tint.copy(alpha = 0.34f * strength), 38f, 34f, false,
        topLeft = glintTop, size = glintSize, style = Stroke(edge * 1.15f, cap = StrokeCap.Round))
    if (pinned) {
        drawArc(Color.White.copy(alpha = 0.84f), 155f, 18f, false,
            topLeft = glintTop, size = glintSize, style = Stroke(edge * 2.2f, cap = StrokeCap.Round))
    }
    if (showQuadrants) {
        listOf(-45f, 45f, 135f, 225f).forEach { start ->
            drawArc(tint.copy(alpha = 0.50f), start + 4f, 82f, false,
                topLeft = glintTop, size = glintSize, style = Stroke(edge * 1.2f, cap = StrokeCap.Round))
        }
    }
    if (progress != null && radius > edge * 6.5f) {
        val inset = edge * 5.8f
        drawArc(tint.copy(alpha = 0.25f), -90f, 360f, false,
            topLeft = Offset(center.x - radius + inset, center.y - radius + inset),
            size = Size((radius - inset) * 2f, (radius - inset) * 2f),
            style = Stroke(edge * 1.1f))
        drawArc(tint.copy(alpha = 0.95f), -90f, progress.coerceIn(0,100) * 3.6f, false,
            topLeft = Offset(center.x - radius + inset, center.y - radius + inset),
            size = Size((radius - inset) * 2f, (radius - inset) * 2f),
            style = Stroke(edge * 2.5f, cap = StrokeCap.Round))
    }
}
