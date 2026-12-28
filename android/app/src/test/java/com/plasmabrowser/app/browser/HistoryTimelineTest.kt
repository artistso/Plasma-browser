package com.plasmabrowser.app.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTimelineTest {
    @Test
    fun recordScrubAndOnionPreviewFollowHistorySeam() {
        var state = HistoryTimelineState()
        state = HistoryTimeline.record(state, "https://example.com", "Example")
        state = HistoryTimeline.record(state, "https://plasma.browser/home", "Home")
        assertEquals(1, state.index)
        assertEquals("Home", state.current?.title)

        state = HistoryTimeline.step(state, -1)
        assertEquals("Example", state.current?.title)
        assertTrue(state.comparing)

        state = HistoryTimeline.setOnion(state, true, 0.4f)
        state = HistoryTimeline.beginDrag(state, "tab-1")
        assertFalse(state.onionVisible)

        state = HistoryTimeline.record(state, "https://example.com/next", "Next")
        state = HistoryTimeline.scrub(state, 1)
        state = HistoryTimeline.beginDrag(state, "tab-1")
        assertTrue(state.onionVisible)
        assertEquals(0.4f, state.onionOpacity, 0.001f)

        state = HistoryTimeline.endDrag(state)
        assertFalse(state.onionVisible)
    }
}
