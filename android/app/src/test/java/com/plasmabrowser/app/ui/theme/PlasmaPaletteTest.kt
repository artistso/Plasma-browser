package com.plasmabrowser.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlasmaPaletteTest {
    @Test
    fun everyThemeHasCopicDrawingPucks() {
        PlasmaPalettes.all.forEach { palette ->
            assertTrue(palette.copic.isNotEmpty())
            assertEquals(palette.copic.first().hex, palette.defaultBrushHex)
            assertTrue(palette.rings.isNotEmpty())
        }
    }

    @Test
    fun pumpkinAndUniverseThemesCarryDedicatedCopicBenches() {
        val pumpkin = PlasmaPalettes.byId("pumpkin")
        val universe = PlasmaPalettes.byId("universe")
        assertEquals("Pumpkin Patch", pumpkin.label)
        assertEquals("Fiona's Apples", universe.label)
        assertNotEquals(pumpkin.defaultBrushHex, universe.defaultBrushHex)
        assertTrue(pumpkin.copic.any { it.code.startsWith("YR") || it.code.startsWith("E") })
        assertTrue(universe.copic.any { it.code.startsWith("V") || it.code.startsWith("BV") })
    }

    @Test
    fun unknownThemeFallsBackToChrono() {
        assertEquals(PlasmaPalettes.CHRONO.id, PlasmaPalettes.byId("missing").id)
    }
}
