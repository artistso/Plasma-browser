package com.plasmabrowser.app.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NerdTypeTest {
    @Test
    fun enabledCssAnimatesHeadingsAndKeepsFontFamily() {
        val css = NerdType.css(
            accentHex = "#00F0FF",
            accentAltHex = "#FF2A85",
            inkHex = "#E8F2FF",
            cytoplasmHex = "#07060F",
            fontFamily = "system-ui, sans-serif",
            enabled = true,
        )
        assertTrue(css.contains("plasmaHeadingShift"))
        assertTrue(css.contains("plasma-nerd-overlay"))
        assertTrue(css.contains("Share Tech Mono"))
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
