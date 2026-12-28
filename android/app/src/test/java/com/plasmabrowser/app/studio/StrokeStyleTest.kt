package com.plasmabrowser.app.studio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.*
import org.junit.Test

class StrokeStyleTest {
    @Test fun colorStaysOpaqueAfterPersistence() {
        val color = Color(0xff00a3e0L)
        assertEquals(0xff00a3e0L, StrokeStyle.pack(color))
        assertEquals(color.toArgb(), StrokeStyle.color(StrokeStyle.pack(color)).toArgb())
        assertEquals(color.toArgb(), StrokeStyle.color(color.value.toLong()).toArgb())
    }
    @Test fun pressureChangesWidthAndClampsInvalidValues() {
        assertEquals(0.25f, StrokeStyle.pressureFactor(0f), 0.001f)
        assertEquals(1f, StrokeStyle.pressureFactor(1f), 0.001f)
        assertEquals(1f, StrokeStyle.pressureFactor(Float.NaN), 0.001f)
        assertTrue(StrokeStyle.pressureFactor(0.4f) < StrokeStyle.pressureFactor(0.8f))
    }
}
