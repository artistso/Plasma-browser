package com.plasmabrowser.app.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CircularRestyleTest {
    @Test
    fun cssRoundsControlsAndProtectsMediaSurfaces() {
        val css = CircularRestyle.css()
        assertTrue(css.contains("border-radius: 999px"))
        assertTrue(css.contains("canvas"))
        assertTrue(css.contains("video"))
        assertTrue(css.contains("iframe"))
        assertTrue(css.contains("svg"))
        assertTrue(css.contains(CircularRestyle.FLAG))
    }

    @Test
    fun guardsSkipCanvasVideoAppsAndTinyHits() {
        assertTrue(CircularRestyle.shouldSkip("canvas", null, false, 300, 150))
        assertTrue(CircularRestyle.shouldSkip("video", null, false, 640, 360))
        assertTrue(CircularRestyle.shouldSkip("div", "application", false, 200, 80))
        assertTrue(CircularRestyle.shouldSkip("div", null, true, 200, 80))
        assertTrue(CircularRestyle.shouldSkip("button", null, false, 4, 4))
        assertFalse(CircularRestyle.shouldSkip("button", null, false, 96, 36))
        assertFalse(CircularRestyle.shouldSkip("input", null, false, 180, 40))
    }

    @Test
    fun applyAndRevertScriptsAreReversibleAndFailClosed() {
        val apply = CircularRestyle.applyScript()
        val revert = CircularRestyle.revertScript()
        assertTrue(apply.contains(CircularRestyle.STYLE_ID))
        assertTrue(apply.contains("blocked"))
        assertTrue(apply.contains("data-plasma-skip"))
        assertTrue(revert.contains("reverted"))
        assertTrue(revert.contains(CircularRestyle.STYLE_ID))
        assertTrue(CircularRestyle.scriptFor(true).contains("applied"))
        assertTrue(CircularRestyle.scriptFor(false).contains("reverted"))
    }
}
