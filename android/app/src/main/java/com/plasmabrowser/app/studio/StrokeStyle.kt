package com.plasmabrowser.app.studio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** Persistence format is unsigned, 32-bit ARGB, never Compose's packed 64-bit color value. */
object StrokeStyle {
    fun pack(color: Color): Long = color.toArgb().toLong() and 0xffffffffL

    fun normalize(raw: Long): Long =
        if (raw in Int.MIN_VALUE.toLong()..0xffffffffL) raw and 0xffffffffL else raw ushr 32

    fun color(raw: Long): Color = Color(normalize(raw))

    fun pressureFactor(pressure: Float): Float =
        0.25f + 0.75f * (if (pressure.isFinite()) pressure.coerceIn(0f, 1f) else 1f)
}
