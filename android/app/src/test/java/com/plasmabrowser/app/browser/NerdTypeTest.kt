package com.plasmabrowser.app.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NerdTypeTest {
    @Test
    fun enabledCssKeepsTypographyAndRemovesGameLikeEffects() {
        val css = NerdType.css(
            accentHex = "#00F0FF",
            accentAltHex = "#FF2A85",
            inkHex = "#E8F2FF",
            cytoplasmHex = "#07060F",
            fontFamily = "system-ui, sans-serif",
            enabled = true,
        )
        assertFalse(css.contains("plasmaHeadingShift"))
        assertFalse(css.contains("plasma-nerd-overlay"))
        assertFalse(css.contains("plasma-glyph-ticks"))
        assertTrue(css.contains("plasma-read-rail"))
        assertFalse(css.contains("animation:"))
        assertTrue(css.contains("system-ui, sans-serif"))
    }

    @Test
    fun disabledCssOnlySetsFontFamily() {
        val css = NerdType.css(
            accentHex = "#00F0FF",
            accentAltHex = "#FF2A85",
            inkHex = "#E8F2FF",
            cytoplasmHex = "#07060F",
            fontFamily = "Georgia, serif",
            enabled = false,
        )
        assertTrue(css.contains("Georgia, serif"))
        assertFalse(css.contains("plasma-nerd-overlay"))
    }

    @Test
    fun overlayScriptTogglesDomNodes() {
        assertTrue(NerdType.overlayScript(true).contains("plasma-read-rail"))
        assertTrue(NerdType.overlayScript(false).contains("plasma-nerd-overlay"))
    }
}
